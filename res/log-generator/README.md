# log-gen

# The following tool is generated with AI to help with log generation for demo purposes. It is not indended for production use, but rather to create realistic log data for testing.

Purpose-built demo log generator for LogSmith. Replaces `flog` — can emit Spring
Boot, Python (`logging`/Django/Flask/FastAPI), Rails, Node (Express/Winston),
Go (slog/gin/logrus), syslog (RFC3164/5424), nginx/apache access logs, ECS JSON,
and more, with realistic multiline stack traces.

> **For a step-by-step demo walkthrough** (prerequisites, each demo scenario,
> troubleshooting, and production caveats) see [DEMO.md](./DEMO.md).

Two modes:

1. **live** — append to a file (`./logs/<svc>/app.log`), fluent-bit tails it.
2. **backfill** — POST historical date ranges directly to the gateway, skipping
   fluent-bit. The pipeline preserves `@timestamp` from the log line, so lines
   show up in search with the historical date.

## Quick start

```bash
# List available formats
python -m log_gen list-formats

# Live mode: emit Spring Boot lines to logs/app.log
python -m log_gen live --format springboot --out logs/app.log --overwrite

# Backfill 6 weeks of nginx access logs for 'nginx-frontend':
python -m log_gen backfill \
  --format nginx-access \
  --service nginx-frontend \
  --from 2026-03-01 --to 2026-04-15 \
  --gateway http://localhost:8080 \
  --key "$NGINX_KEY"
```

## Docker compose demo

The main `docker-compose.yml` has the old `flog` service removed. A separate
override file `docker-compose.demo.yml` (at repo root) defines 20+ log-gen services.

```bash
# Single-service smoke test (Spring Boot into logs/app.log):
docker compose -f docker-compose.yml -f docker-compose.demo.yml up -d log-gen-default

# Multi-service demo (order, payment, nginx — each with its own tenant/service):
docker compose -f docker-compose.yml -f docker-compose.demo.yml up -d

# Stop demo only, keep core stack:
docker compose -f docker-compose.demo.yml down
```

Optional alias:
```bash
alias lsd='docker compose -f docker-compose.yml -f docker-compose.demo.yml'
```

### Required env vars

Before running the multi-service demo, create ingestion keys in the LogSmith UI
(one per service) and export them:

```bash
export ORDER_KEY=lsk_...
export PAYMENT_KEY=lsk_...
export NGINX_KEY=lsk_...
```

Add these to `.env` or pass them through.

## CLI reference

```
log-gen live     --format FMT --out PATH [--rate bursty|steady]
                 [--delay DUR] [--sleep DUR] [--split-by N{lines,bytes}]
                 [--overwrite] [--loop/--no-loop]

log-gen backfill --format FMT --from DATE --to DATE
                 --service NAME --gateway URL --key KEY
                 [--bursts-per-day N or MIN-MAX] [--burst-size MIN-MAX]
                 [--batch-size N]

log-gen list-formats
log-gen validate --format FMT
```

- `--sleep` sets the synthetic timestamp interval (doesn't actually sleep).
- `--delay` sets the real wall-clock gap between lines.
- `--split-by 1000lines` or `--split-by 5000000bytes` rotates `app.log` → `app.log.1`.
- `--overwrite` truncates the target file on startup.
- `--loop` (default) keeps live mode running until killed; `--no-loop` emits
  one burst and exits.

## Available formats

`springboot`, `java-log4j2`, `python-django`, `python-flask`, `python-fastapi`,
`python-stdlib`, `go-slog`, `go-gin`, `go-logrus`, `nodejs-express`,
`nodejs-winston`, `ruby-rails`, `ruby-sidekiq`, `cpp-glog`, `c-stderr`,
`nginx-access`, `apache-combined`, `syslog-rfc3164`, `syslog-rfc5424`,
`kubernetes-pod`, `json-ecs`, `flog-json`.

## Prerequisites

- **Parser profiles.** LogSmith ships built-in templates for apache-combined,
  nginx-access, syslog-rfc3164, syslog-rfc5424, json-structured, kubernetes-pod.
  For the other 16 formats, create a matching ParserProfile via the UI if you
  want grok extraction; otherwise raw lines are still ingested and full-text
  searchable.
- **Ingestion keys.** Create one per service in the UI. Keys are shown only
  once on creation.

## Notes

- Bursty distribution by default (50–500 lines/burst, 10s–10min quiet periods).
  Use `--rate steady --delay 200ms` for a flat emission rate.
- Graceful shutdown on SIGINT/SIGTERM emits shutdown-phase lines before exit.
- Multiline stack traces fire on ERROR lines for Java, Python, Node, Go, Ruby,
  and C++ flavoured formats. Fluent-bit's `multiline-timestamp` parser groups
  them into one event on the LogSmith side.
