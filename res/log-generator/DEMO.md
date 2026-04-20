# LogSmith Demo Walkthrough — Deep Dive

This document walks you through the LogSmith demo generator (`log-gen`) end to
end. It assumes you know the basics of Docker, but not LogSmith internals.
Read it once top-to-bottom before running anything; the ordering matters
because most demo failures are actually prerequisite failures (no ingestion
key, no parser profile, wrong network).

---

## 1. What you're about to demo

LogSmith is a multi-tenant log pipeline. The one-line summary:

> Apps ship logs → fluent-bit tails a file → gateway authenticates → ingest
> publishes to Kafka → normaliser applies a parser profile → OpenSearch indexes
> the parsed event + MinIO archives the raw copy → search UI queries
> OpenSearch.

**`log-gen` replaces the old `flog` container.** The old demo could only
produce Apache-style access logs, so a spectator watching the dashboard would
only ever see one shape of log. `log-gen` produces 22 different formats
(Spring Boot, Django, Rails, slog, syslog, nginx, ECS JSON, and more) with
realistic startup/steady/shutdown phases and multiline stack traces on errors.

It also has a **backfill mode** that skips fluent-bit and POSTs historical
timestamps directly to the gateway — so you can, in a few seconds, seed six
weeks of history for a service that didn't exist before. That's the demo that
actually sells the product: "this new microservice looks like it's been
running since March."

### 1.1 Why the design is what it is

Three decisions drove the shape of this tool. Each is worth understanding
before you change anything:

1. **Format templates live in `log-gen`, not in LogSmith's parser templates.**
   LogSmith's `src/core/src/main/resources/templates/` directory is for
   *reading* logs (grok extraction). `log-gen/formats/` is for *writing*
   logs. They share names (e.g. `nginx-access`) but have different
   responsibilities. This separation means you can demo a format LogSmith
   can't yet parse — the line is still ingested and full-text searchable,
   it's just not structured.

2. **Backfill bypasses fluent-bit entirely.** Fluent-bit is a tail shipper:
   it remembers inode + offset, it rotates logs, it wants to see new lines
   arrive. Driving it with historical data means rewriting its state, which
   is fragile. Posting straight to `{gateway}/ingest` is a one-liner and
   the pipeline preserves whatever `@timestamp` it finds in the log text.

3. **Bursty by default.** Real production traffic is clumpy — quiet for a
   minute, then a storm of 200 requests in 3 seconds, then quiet again.
   Flat emission rates look fake on the dashboard histogram. The `bursty`
   rate draws burst size (50–500 lines), duration (5–60s), and gap
   (10s–10min) from random distributions. `--rate steady` restores flat
   emission if you want a calmer demo.

---

## 2. Prerequisites (do this before anything else)

### 2.1 Start the core stack

```bash
cd /home/aliahmad/2026-csc1097-ahmada5-sambhek2
docker compose up -d
```

Wait for these to go healthy:

- postgres, keycloak, opensearch, kafka, kafka-connect, minio

Check with `docker compose ps`. If keycloak takes >60s, that's normal on a
fresh DB init.

### 2.2 Create a tenant, service, parser profile, and ingestion key

This is the part people forget. The pipeline will reject log lines without a
valid key even if everything else is perfect.

1. Open the frontend at `http://localhost:5173`.
2. Log in via Keycloak (`http://localhost:8180`, realm `logsmith`, admin/admin).
3. Create a **tenant** (e.g. `demo`).
4. Create a **service** per format you plan to demo — one service per
   docker-compose stanza. Name them after the format: `springboot`,
   `python-django`, `nginx-access`, etc. This makes them easy to find in
   the dashboard.
5. **Parser profiles** (optional but makes the demo look better):
   - Built-in templates exist for: `apache-combined`, `nginx-access`,
     `syslog-rfc3164`, `syslog-rfc5424`, `json-structured`, `kubernetes-pod`.
     Assign these via the UI to the matching service.
   - For the other 16 formats (Spring Boot, the Python variants, Go, Node,
     Ruby, C/C++, ECS JSON, flog-json), you either
       (a) accept that lines are raw-text indexed (full-text searchable,
           but `level`/`method`/`status` fields won't be extracted), or
       (b) create a custom ParserProfile via the UI with a matching grok.
   - For the demo's **wow factor**, seed at least `springboot` with a
     grok like `%{TIMESTAMP_ISO8601:@timestamp} %{LOGLEVEL:level} %{NUMBER:pid}...` so
     the level filter and histogram bucketing become visible.
6. Create an **ingestion key** per service. Each key is shown **once** on
   creation — copy it immediately.

### 2.3 Wire up `.env`

```bash
cp .env.demo.example .env
# paste each key next to its INGESTION_KEY_<FORMAT>= variable
```

The compose file has a fallback chain: if `INGESTION_KEY_SPRINGBOOT` is
unset, it falls back to the generic `INGESTION_KEY`. That means:

- Setting **only** `INGESTION_KEY` → all demo services post to the same
  bucket. Useful for a smoke test, useless for a multi-service demo.
- Setting **individual** keys → each service appears as its own bucket in
  the dashboard. This is what you want.

### 2.4 Verify the gateway accepts the key

```bash
curl -i -X POST http://localhost:8080/ingest \
  -H "Content-Type: application/json" \
  -H "X-INGESTION-KEY: $INGESTION_KEY_SPRINGBOOT" \
  -d '[{"log":"test line from curl"}]'
```

Expected: `HTTP/1.1 202 Accepted`. If you get `401 Invalid or inactive
ingestion key`, the key is wrong or inactive. Do not proceed until this
works — everything downstream of this point assumes it does.

---

## 3. Demo 1 — Single-service smoke test (replaces old flog)

This is the simplest demo. It proves the pipeline works end-to-end with one
Spring Boot generator.

```bash
# Start core stack if not already running
docker compose up -d

# Start the default generator + reuse the main fluent-bit
docker compose -f docker-compose.yml -f docker-compose.demo.yml up -d log-gen-default
```

**What's happening under the hood:**

1. `log-gen-default` writes Spring Boot lines to `/logs/app.log` (mounted
   from `./logs/app.log` on the host).
2. The main `fluent-bit` container (from `docker-compose.yml`, unchanged)
   tails that file. It uses the `INGESTION_KEY` env var from `.env`.
3. Fluent-bit POSTs batched JSON (`[{"log": "..."}]`) to
   `http://host.docker.internal:8080/ingest` with the `X-INGESTION-KEY`
   header.
4. Gateway (`IngestionKeyValidationFilter`) calls core's
   `/internal/ingestion-keys/validate` to turn the key into tenant + service
   UUIDs, which it injects as `X-TENANT-ID` / `X-SERVICE-ID` headers.
5. Ingest (`LogIngestController`) wraps each line in a `LogWrapper` and
   publishes to Kafka topic `logs.raw.{tenantId}.{serviceId}`.
6. Normaliser consumes from that topic, applies the parser profile (if any),
   extracts `@timestamp`, and produces a normalised event to `logs.normalised.*`.
7. The OpenSearch connector sink indexes normalised events into
   `logs-YYYY-MM-DD`.
8. Coldwriter archives raw events to MinIO at
   `logsmith-archives/tenantId=.../serviceId=.../YYYY/MM/DD/...`.
9. The React UI at `http://localhost:5173/search` queries OpenSearch.

**What to show:**

- Open `http://localhost:5173/search`.
- Search for `*`. Lines should appear within ~5 seconds of generator startup.
- Check a single line — you'll see a Spring Boot startup banner first, then
  steady-state lines.
- Wait ~30 seconds. An `ERROR` line should appear, followed by a multiline
  Java stack trace **grouped as one event** (fluent-bit's
  `multiline-timestamp` parser in `shipper-configuration/parsers.conf`
  merges continuation lines until the next ISO-timestamp-prefixed line).
- Tail the container to confirm what's being generated vs. what's being
  indexed:
  ```bash
  docker logs -f log-gen-default
  tail -f logs/app.log
  ```

**Stop it:**
```bash
docker compose -f docker-compose.demo.yml stop log-gen-default
# You'll see shutdown-phase lines appear in the last ~5 log lines:
#   "Commencing graceful shutdown..."
#   "HikariPool-1 - Shutdown initiated..."
# etc. Those are emitted because the container traps SIGTERM and runs the
# shutdown phase before exiting (stop_grace_period: 10s gives it room).
```

---

## 4. Demo 2 — Multi-service concurrency

The selling point: show that LogSmith handles multiple tenants/services
concurrently without interfering with each other, and that each service
looks natively like its framework.

### 4.1 Pick a profile

| Profile   | Services started              | Containers |
|-----------|-------------------------------|------------|
| `java`    | springboot, java-log4j2       | 4          |
| `python`  | django, flask, fastapi, stdlib| 8          |
| `go`      | slog, gin, logrus             | 6          |
| `node`    | express, winston              | 4          |
| `ruby`    | rails, sidekiq                | 4          |
| `native`  | cpp-glog, c-stderr            | 4          |
| `web`     | nginx-access, apache-combined | 4          |
| `syslog`  | rfc3164, rfc5424              | 4          |
| `k8s`     | kubernetes-pod, json-ecs, flog-json | 6    |
| `all`     | everything                    | 44         |

Each container pair = 1 `log-gen-<format>` + 1 `fluent-bit-<format>`.

### 4.2 Run one family

Good first demo: Java (shows stack traces beautifully).

```bash
docker compose -f docker-compose.yml -f docker-compose.demo.yml \
  --profile java up -d
```

That starts:
- `log-gen-springboot` + `fluent-bit-springboot` (logs to `./logs/springboot/`)
- `log-gen-java-log4j2` + `fluent-bit-java-log4j2` (logs to `./logs/java-log4j2/`)

**What to show:**
- In the dashboard, filter by service. Two distinct services appear, each
  with its own log volume and format shape.
- Compare shapes: Spring Boot lines are prefixed with `--- [service] [thread]`,
  Log4j2 lines are prefixed with `INFO  [thread] logger - msg`. This proves
  LogSmith is framework-agnostic.
- Both families throw Java stack traces but with different wrappers.

### 4.3 Run the whole zoo

```bash
docker compose -f docker-compose.yml -f docker-compose.demo.yml \
  --profile all up -d
```

**44 containers** (22 generator + 22 fluent-bit). Run `docker stats` to
monitor — each generator is ~30MB RSS, each fluent-bit ~25MB, so expect
~1.5GB total for the demo layer on top of the core stack.

The dashboard will now show 22 distinct services, each with:
- its own log volume pattern (some bursty, some steady)
- its own format shape
- its own level mix (some formats weight ERROR higher than others)

This is the demo that communicates *scale* — "we can onboard 22 heterogenous
services and LogSmith treats each as a first-class citizen."

### 4.4 Mix profiles

```bash
docker compose -f docker-compose.yml -f docker-compose.demo.yml \
  --profile java --profile python up -d
```

Start any combination.

### 4.5 Inspect one generator's output without the pipeline

While the stack is running, you can still `tail -f` the file on the host
side to see exactly what the generator produced:

```bash
tail -f logs/springboot/app.log
tail -f logs/python-django/app.log
```

If lines appear here but not in the dashboard, the problem is between
fluent-bit and OpenSearch (key, network, parser). If lines don't appear
here, the problem is the generator itself.

---

## 5. Demo 3 — Historical backfill

This is the most interesting demo. It tells a story that's hard to tell any
other way.

**Scenario:** "We just added `payment-service` to our platform. We want to
look at its history to understand baseline behaviour."

```bash
# From the host (does not run in docker):
cd tools/log-generator
pip install -r requirements.txt   # one-time

python -m log_gen backfill \
  --format springboot \
  --service payment-service \
  --from 2026-03-01 --to 2026-04-15 \
  --gateway http://localhost:8080 \
  --key "$INGESTION_KEY_SPRINGBOOT" \
  --bursts-per-day 3-9 \
  --burst-size 100-400 \
  --batch-size 1000
```

**Under the hood:**

1. `plan_backfill_range()` walks each day in the range, generates 3–9
   random bursts per day, each containing 100–400 lines. Plus 1–3
   simulated restart events per week (shutdown lines → 10-180s gap →
   startup lines with a new PID).
2. Each planned timestamp is passed to the emitter's clock (so
   `{ts}` renders as the synthetic historical time, not wall-clock).
3. Lines are batched 1000 at a time and POSTed to `{gateway}/ingest`
   with the `X-INGESTION-KEY` header.
4. Retries on 5xx with backoff 1s / 4s / 16s; fails fast on 4xx (a 4xx
   usually means bad key, so retrying is pointless).
5. Progress indicator: `day X of Y — Nk lines posted`.

**Crucially**, because the pipeline extracts `@timestamp` from inside the
log line (see `NormalisationService.java` lines 53–99), OpenSearch indexes
these events into the historical date buckets, not "now". No special
permissions needed; no max-age rejection.

**What to show:**

- Open the search UI, set the date range to March 1 → April 15 2026.
- The histogram shows bursty clumps with quiet gaps — *not* a flat line.
  That's the distribution planner earning its keep.
- Zoom in on one restart event. You should see a `shutdown` burst, ~30-60
  seconds of silence, then a `startup` burst with a different PID.
- Check volume: `--bursts-per-day 3-9 --burst-size 100-400` with a 45-day
  range → roughly 900–18,000 lines per day × 45 days ≈ 40k–800k lines.
  Tunable via flags.

### 5.1 Verifying timestamps landed where you asked

A common confusion: "the backfill 'worked' but lines show up at *now*." That
means the normaliser fell back to wall-clock because it couldn't parse
`@timestamp` from the line. Fix:

- Check the format's `{ts}` token renders a recognisable timestamp.
- Check the service has a parser profile assigned that extracts `@timestamp`.
- Raw-text fallback lines use the ingest time, not the line timestamp.

This is why parser profiles matter for the backfill demo specifically.

---

## 6. Demo 4 — Graceful shutdown semantics

Worth showing separately because most log generators do not do this. It's a
5-second demo that makes the tool feel considered.

```bash
# Stop a single service
docker compose -f docker-compose.demo.yml stop log-gen-order
docker logs --tail 20 log-gen-order
```

Expected output: the last 5 lines are shutdown-phase messages
(`Commencing graceful shutdown`, `HikariPool-1 - Shutdown initiated`, etc.)
and then the container exits.

**How it works:**
- The Python process installs SIGINT + SIGTERM handlers (`cli.py`).
- Docker sends SIGTERM on `stop`; the handler sets a flag and the steady
  loop drops out.
- The `finally` block runs the `shutdown` phase, emitting N shutdown lines
  from the format's `messages.shutdown` bank before closing the writer.
- `stop_grace_period: 10s` in the compose file gives Python time to finish
  this before Docker escalates to SIGKILL.

This matters in production logging too: a stream of logs that ends with
"shutdown complete" is vastly more debuggable than one that just... stops.

---

## 7. Demo 5 — Log rotation

Fluent-bit tracks log files by inode, so a rotation is transparent. The
generator supports two rotation triggers:

```bash
# From host, not docker
python -m log_gen live --format springboot \
  --out /tmp/demo.log \
  --split-by 1000lines \
  --overwrite
```

After 1000 lines, `/tmp/demo.log` becomes `/tmp/demo.log.1` (existing `.1`
shifts to `.2`, etc.) and a fresh `/tmp/demo.log` is opened. Fluent-bit
keeps reading the new inode. Useful for simulating the rotation behaviour
of a real app (e.g. logback's rolling file appender).

```bash
# or by bytes
--split-by 5000000bytes   # rotate every 5MB
```

---

## 8. The CLI in depth

### 8.1 `live`

```
log-gen live --format FMT --out PATH
             [--rate bursty|steady]
             [--delay DUR]
             [--sleep DUR]
             [--split-by N{lines,bytes}]
             [--overwrite]
             [--loop/--no-loop]
```

- `--format` must match a `formats/*.yaml` filename (no extension).
- `--out` can be any writable path. Parent dir is created if missing.
- `--rate bursty` (default) uses the burst-based distribution. `--rate steady`
  with `--delay` gives a flat emission.
- `--delay` (e.g. `200ms`, `1s`) is *real wall-clock* time between lines.
- `--sleep` (e.g. `500ms`) is the *synthetic timestamp* step — the next line's
  `{ts}` is `previous + sleep`. Lets you fast-replay data. Not an actual sleep.
- `--split-by 1000lines` or `--split-by 5000000bytes`.
- `--overwrite` truncates the file on startup. Safe because fluent-bit isn't
  attached yet at that moment; do not use when a shipper is already tailing.
- `--loop` (default): stay alive, emit until killed. `--no-loop`: emit one
  burst and exit.

### 8.2 `backfill`

```
log-gen backfill --format FMT --from DATE --to DATE
                 --service NAME --gateway URL --key KEY
                 [--bursts-per-day N or MIN-MAX]
                 [--burst-size MIN-MAX]
                 [--batch-size N]
```

- `--from` / `--to`: `YYYY-MM-DD` or ISO8601. Inclusive both ends.
- `--service`: purely informational (goes into logs). Actual tenant/service
  routing comes from the ingestion key.
- `--gateway`: e.g. `http://localhost:8080`.
- `--key`: the ingestion key (from your `.env` or clipboard).
- `--bursts-per-day` accepts `5` (exact) or `3-9` (random per day).
- `--burst-size` always `MIN-MAX`, e.g. `100-400`.
- `--batch-size`: lines per POST. 1000 is usually fine; larger burns more
  gateway per request, smaller burns more round-trips.

### 8.3 `list-formats`, `validate`

```
log-gen list-formats           # one format name per line
log-gen validate --format FMT  # prints OK or INVALID with line number
```

Validation is a YAML parse + schema check. Token types, required fields,
no invalid token types. Handy in CI.

---

## 9. Adding a new format

Three steps.

1. Drop a new file in `tools/log-generator/formats/mything.yaml`:

   ```yaml
   name: mything
   template: "{ts} [{level}] {component}: {msg}"
   tokens:
     ts:        { type: timestamp, format: iso8601 }
     level:     { type: weighted, values: { INFO: 80, ERROR: 20 } }
     component: { type: choice, values: [worker, api, scheduler] }
     msg:       { type: message_ref }
   messages:
     startup:  [ "booting", "ready" ]
     steady:   [ "request served", "job completed", "cache hit" ]
     shutdown: [ "draining", "bye" ]
   multiline:
     when_level: ERROR
     probability: 0.3
     emit: stacktrace
     stacktrace:
       flavor: java     # or python, ruby, go, node, cpp
       exceptions: [MyError]
       frames: { min: 4, max: 12 }
   ```

2. Validate:
   ```bash
   python -m log_gen validate --format mything
   ```

3. (Optional) add a stanza to `docker-compose.demo.yml` so it's in the demo.
   Copy any existing pair and rename.

**Token types available** (implemented in `log_gen/tokens.py`):

- `timestamp` — formats: `iso8601`, `epoch_ms`, `rfc3339`, `rfc3164`,
  `strftime:<pattern>`.
- `weighted` — random pick with weights (don't need to sum to 100).
- `choice` — uniform or weighted pick from a list.
- `int` — range, optional `stable_per_run: true` to freeze at startup
  (use for PIDs).
- `fixed` — constant.
- `uuid` — new v4 per emit.
- `ip` — `version: 4|6`, `private: true` for RFC1918/ULA.
- `http_method` — weighted GET/POST/PUT/... with sane defaults.
- `http_status` — weighted 200/201/.../500 with sane defaults.
- `message_ref` — picks a message from the current phase's bank, then
  re-runs template substitution on the message body (so `{svc}` inside a
  message expands too).
- `faker` — tiny built-in pool. `kind` ∈ `user_agent|email|path|user_id|url`.

**Designing the message banks** is where the realism lives. Target roughly:

- ~8 startup lines (boot banners, config load, port bind, ready).
- ~25 steady-state lines (typical request handling, DB queries, cache
  behaviour, background work, WARN occasionally).
- ~5 shutdown lines (SIGTERM handling, drain, close, goodbye).

Lines are allowed to include `{placeholder}` references back into the
tokens — e.g. `"Starting {svc} with PID {pid}"` works because the message
is re-rendered with the current context.

---

## 10. Troubleshooting

### "Nothing appears in the search UI."
1. Is `docker compose ps` green? Every core service healthy?
2. `docker logs fluent-bit-<format>` — any `connection refused`? Gateway
   might not be up.
3. `docker logs fluent-bit-<format>` — any `401`? Key is wrong.
4. `curl -sf http://localhost:9200/_cat/indices` — does `logs-*` exist?
5. `docker logs logsmith-search` — any exceptions?
6. Is your date filter on the UI set to `Last 15 minutes`? A fresh demo
   has no data yet; try `Last 1 hour`.

### "Lines appear but no `level` or `method` field."
The service has no parser profile, or the profile's grok doesn't match the
format. Lines are ingested as raw text only. Either assign a matching
built-in template (apache-combined, nginx-access, syslog, kubernetes-pod)
or create a custom ParserProfile with a grok matching the format's
`template:` in the YAML.

### "Backfill lines show up at 'now', not the historical date."
The normaliser couldn't parse `@timestamp` from the line. Without a parser
profile that extracts `@timestamp`, it falls back to ingest-time.
- Check the service has a profile.
- Check the profile extracts `@timestamp` in an OpenSearch-compatible
  format.
- Look at the line itself: does it start with a parseable timestamp?

### "Containers restart in a loop."
```bash
docker logs log-gen-<format> --tail 50
```
99% of the time it's a YAML typo in the format file (e.g. mixing flow and
block list syntax). `python -m log_gen validate --format <name>` catches
this pre-flight.

### "Gateway returns 503 Service Unavailable."
The ingest service's circuit breaker is open. Kafka is probably down or
unreachable. `docker compose logs kafka` should tell you why.

### "Multiline stack traces arrive as separate events."
Fluent-bit's multiline parser (`shipper-configuration/parsers.conf`)
groups lines by ISO-timestamp prefix — so continuations must *not* start
with an ISO timestamp. All our built-in stack traces use `\tat ...`,
`File "..."`, `at func (...)` — none start with a timestamp, so they
group correctly. If you emit a custom format, keep this rule.

### "Only one service ever shows up, no matter how many I start."
All your `INGESTION_KEY_*` variables are unset, so they all fall back to
`INGESTION_KEY` and resolve to the same tenant/service pair at the gateway.
Set each one individually in `.env`.


## 12. Quick reference card

```bash
# Smoke test (single service, default Spring Boot)
docker compose -f docker-compose.yml -f docker-compose.demo.yml up -d log-gen-default

# One family
docker compose -f docker-compose.yml -f docker-compose.demo.yml --profile java up -d

# Everything
docker compose -f docker-compose.yml -f docker-compose.demo.yml --profile all up -d

# Historical backfill
python -m log_gen backfill --format springboot --service payment-service \
  --from 2026-03-01 --to 2026-04-15 \
  --gateway http://localhost:8080 --key "$INGESTION_KEY_SPRINGBOOT"

# List + validate
python -m log_gen list-formats
python -m log_gen validate --format springboot

# Stop demo only (keep core stack)
docker compose -f docker-compose.demo.yml down

# Stop everything
docker compose -f docker-compose.yml -f docker-compose.demo.yml down

```
