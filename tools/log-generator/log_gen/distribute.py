"""Bursty distribution planner.

Both live and backfill modes use random on/off windows: heavy chunk -> quiet -> chunk.
"""
import random
from datetime import datetime, timedelta, timezone


def sample_live_burst():
    """Return (burst_size, burst_duration_seconds, gap_after_seconds)."""
    size = random.randint(50, 500)
    duration = random.uniform(5.0, 60.0)
    gap = random.uniform(10.0, 600.0)
    return size, duration, gap


def plan_backfill_day(day_start, bursts_per_day, burst_size_range):
    """Return a sorted list of datetimes within the day, clumped into bursts.

    day_start: datetime (UTC) at 00:00 of the day.
    bursts_per_day: e.g. (3, 9) tuple or single int.
    burst_size_range: (min, max) lines per burst.
    """
    if isinstance(bursts_per_day, tuple):
        n_bursts = random.randint(*bursts_per_day)
    else:
        n_bursts = int(bursts_per_day)
    timestamps = []
    # carve out non-overlapping windows inside 24h
    day_seconds = 24 * 3600
    for _ in range(n_bursts):
        burst_start_offset = random.uniform(0, day_seconds - 300)
        duration = random.uniform(10.0, 300.0)
        size = random.randint(*burst_size_range)
        for _ in range(size):
            offset = burst_start_offset + random.uniform(0, duration)
            timestamps.append(day_start + timedelta(seconds=offset))
    timestamps.sort()
    return timestamps


def plan_backfill_range(from_dt, to_dt, bursts_per_day, burst_size_range, restart_events_per_week=(1, 3)):
    """Generator: yields (datetime, event_kind) where event_kind in {"line", "restart_shutdown", "restart_startup"}."""
    cur = from_dt.replace(hour=0, minute=0, second=0, microsecond=0)
    end = to_dt
    # pre-decide restart times (roughly 1-3 per week, anywhere in the range)
    total_days = max(1, (end - cur).days + 1)
    weeks = max(1, total_days // 7 + 1)
    n_restarts = sum(random.randint(*restart_events_per_week) for _ in range(weeks))
    restart_points = []
    for _ in range(n_restarts):
        day_offset = random.randint(0, total_days - 1)
        sec_offset = random.randint(0, 24 * 3600 - 1)
        restart_points.append(cur + timedelta(days=day_offset, seconds=sec_offset))
    restart_points.sort()

    while cur <= end:
        day_events = plan_backfill_day(cur, bursts_per_day, burst_size_range)
        # merge with any restart events falling in this day
        day_end = cur + timedelta(days=1)
        todays_restarts = [r for r in restart_points if cur <= r < day_end]
        merged = [(t, "line") for t in day_events]
        for r in todays_restarts:
            merged.append((r, "restart_shutdown"))
            merged.append((r + timedelta(seconds=random.uniform(10, 180)), "restart_startup"))
        merged.sort(key=lambda x: x[0])
        for ts, kind in merged:
            if ts < from_dt or ts > end:
                continue
            yield ts, kind
        cur = day_end
