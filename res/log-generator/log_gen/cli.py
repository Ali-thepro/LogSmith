"""Argparse + subcommand dispatch."""

import argparse
import random
import re
import signal
import sys
import time
from datetime import datetime, timedelta, timezone

from log_gen.config import list_formats, load_format
from log_gen.distribute import plan_backfill_range, sample_live_burst
from log_gen.emit import Emitter
from log_gen.gateway_client import GatewayClient
from log_gen.lifecycle import Lifecycle
from log_gen.tail_writer import TailWriter, parse_split_by

_DUR_RE = re.compile(r"^(\d+(?:\.\d+)?)\s*(ms|s|m|h)?$")


def parse_duration(s):
    if s is None:
        return 0.0
    m = _DUR_RE.match(s.strip())
    if not m:
        raise ValueError(f"invalid duration: {s}")
    val = float(m.group(1))
    unit = m.group(2) or "s"
    mult = {"ms": 0.001, "s": 1.0, "m": 60.0, "h": 3600.0}[unit]
    return val * mult


def parse_date(s):
    """YYYY-MM-DD or YYYY-MM-DDTHH:MM:SSZ."""
    s = s.strip()
    if re.match(r"^\d{4}-\d{2}-\d{2}$", s):
        return datetime.strptime(s, "%Y-%m-%d").replace(tzinfo=timezone.utc)
    try:
        return datetime.fromisoformat(s.replace("Z", "+00:00"))
    except ValueError:
        raise argparse.ArgumentTypeError(f"invalid date: {s}")


def cmd_list_formats(_args):
    for n in list_formats():
        print(n)
    return 0


def cmd_validate(args):
    try:
        load_format(args.format)
    except Exception as e:
        print(f"INVALID: {e}", file=sys.stderr)
        return 2
    print(f"OK: {args.format}")
    return 0


def cmd_live(args):
    fmt = load_format(args.format)
    emitter = Emitter(fmt)
    split_by = parse_split_by(args.split_by)
    writer = TailWriter(args.out, overwrite=args.overwrite, split_by=split_by)
    lifecycle = Lifecycle()

    delay_sec = parse_duration(args.delay) if args.delay else None
    sleep_interval_sec = parse_duration(args.sleep) if args.sleep else None

    stop_flag = {"stop": False}

    def on_sigint(_signum, _frame):
        stop_flag["stop"] = True

    signal.signal(signal.SIGINT, on_sigint)
    signal.signal(signal.SIGTERM, on_sigint)

    # synthetic clock: advances by --sleep per line if set; else real wall clock
    synth_now = datetime.now(timezone.utc)

    def now():
        if sleep_interval_sec is not None:
            return synth_now
        return datetime.now(timezone.utc)

    try:
        # startup phase
        while not stop_flag["stop"] and lifecycle.phase == "startup":
            line = emitter.emit("startup", now())
            writer.write_line(line)
            if sleep_interval_sec is not None:
                synth_now = synth_now + timedelta(seconds=sleep_interval_sec)
            lifecycle.next_phase()
            if delay_sec:
                time.sleep(delay_sec)

        # steady phase
        while not stop_flag["stop"]:
            if args.rate == "steady":
                line = emitter.emit("steady", now())
                writer.write_line(line)
                if sleep_interval_sec is not None:
                    synth_now = synth_now + timedelta(seconds=sleep_interval_sec)
                if delay_sec:
                    time.sleep(delay_sec)
                elif args.rate == "steady":
                    time.sleep(0.2)
                if not args.loop:
                    break
            else:
                # bursty
                size, duration, gap = sample_live_burst()
                per_line_delay = duration / max(1, size)
                for _ in range(size):
                    if stop_flag["stop"]:
                        break
                    line = emitter.emit("steady", now())
                    writer.write_line(line)
                    if sleep_interval_sec is not None:
                        synth_now = synth_now + timedelta(seconds=sleep_interval_sec)
                    time.sleep(delay_sec if delay_sec else per_line_delay)
                if stop_flag["stop"]:
                    break
                if not args.loop:
                    break
                # quiet period — but wake on signal
                quiet_start = time.time()
                while time.time() - quiet_start < gap:
                    if stop_flag["stop"]:
                        break
                    time.sleep(0.5)

        # shutdown phase (best effort)
        lifecycle.enter_shutdown()
        shutdown_msgs = fmt.get("messages", {}).get("shutdown") or []
        n_shutdown = min(len(shutdown_msgs) or 3, 5)
        for _ in range(n_shutdown):
            try:
                line = emitter.emit("shutdown", now())
                writer.write_line(line)
            except Exception:
                break
    finally:
        writer.close()
    return 0


def cmd_backfill(args):
    fmt = load_format(args.format)
    emitter = Emitter(fmt)
    client = GatewayClient(args.gateway, args.key, batch_size=args.batch_size)

    bursts_per_day = (
        tuple(args.bursts_per_day)
        if isinstance(args.bursts_per_day, (list, tuple))
        else (args.bursts_per_day, args.bursts_per_day)
    )
    burst_size_range = args.burst_size

    total_days = max(1, (args.to - args.from_).days + 1)
    start = time.time()
    last_progress = 0
    cur_day_idx = 0
    last_day = None
    try:
        for ts, kind in plan_backfill_range(
            args.from_, args.to, bursts_per_day, burst_size_range
        ):
            day = ts.date()
            if last_day != day:
                cur_day_idx += 1
                last_day = day
            phase = "steady"
            if kind == "restart_shutdown":
                phase = "shutdown"
            elif kind == "restart_startup":
                phase = "startup"
            line = emitter.emit(phase, ts)
            # Send each log event as one message (preserves multiline entries
            # like stack traces as a single Kafka record instead of N broken ones).
            stripped = line.strip()
            if stripped:
                client.add(stripped)
            now_t = time.time()
            if now_t - last_progress > 1.0:
                sys.stdout.write(
                    f"\rday {cur_day_idx} of {total_days} — {client.total_posted / 1000:.1f}k lines posted"
                )
                sys.stdout.flush()
                last_progress = now_t
        client.flush()
        elapsed = time.time() - start
        sys.stdout.write(
            f"\rdone: {client.total_posted} lines posted in {elapsed:.1f}s across {total_days} days\n"
        )
    finally:
        client.close()
    return 0


def _parse_burst_size(s):
    parts = s.split("-")
    if len(parts) != 2:
        raise argparse.ArgumentTypeError("burst size must be MIN-MAX, e.g. 50-500")
    return (int(parts[0]), int(parts[1]))


def _parse_bursts_per_day(s):
    if "-" in s:
        a, b = s.split("-")
        return (int(a), int(b))
    return (int(s), int(s))


def build_parser():
    p = argparse.ArgumentParser(prog="log-gen")
    sub = p.add_subparsers(dest="cmd", required=True)

    sp = sub.add_parser("live", help="emit logs to a file for fluent-bit to tail")
    sp.add_argument("--format", required=True)
    sp.add_argument("--out", required=True)
    sp.add_argument("--rate", choices=("bursty", "steady"), default="bursty")
    sp.add_argument("--delay", help="real wall-clock delay between lines (e.g. 200ms)")
    sp.add_argument("--sleep", help="synthetic timestamp gap between emitted lines")
    sp.add_argument(
        "--split-by", help="rotate at threshold, e.g. 1000lines or 5000000bytes"
    )
    sp.add_argument("--overwrite", action="store_true")
    sp.add_argument("--loop", action=argparse.BooleanOptionalAction, default=True)
    sp.set_defaults(func=cmd_live)

    sp = sub.add_parser(
        "backfill", help="POST historical lines directly to the gateway"
    )
    sp.add_argument("--format", required=True)
    sp.add_argument("--from", dest="from_", required=True, type=parse_date)
    sp.add_argument("--to", required=True, type=parse_date)
    sp.add_argument("--service", required=True)
    sp.add_argument("--gateway", required=True)
    sp.add_argument("--key", required=True)
    sp.add_argument("--bursts-per-day", default=(3, 9), type=_parse_bursts_per_day)
    sp.add_argument("--burst-size", default=(100, 400), type=_parse_burst_size)
    sp.add_argument("--batch-size", default=1000, type=int)
    sp.set_defaults(func=cmd_backfill)

    sp = sub.add_parser("list-formats", help="show all available format names")
    sp.set_defaults(func=cmd_list_formats)

    sp = sub.add_parser("validate", help="lint a format yaml file")
    sp.add_argument("--format", required=True)
    sp.set_defaults(func=cmd_validate)

    return p


def main(argv=None):
    random.seed()
    parser = build_parser()
    args = parser.parse_args(argv)
    return args.func(args)


if __name__ == "__main__":
    sys.exit(main())
