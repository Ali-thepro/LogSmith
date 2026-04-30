# Observability demo runbook

Two Grafana tabs during the demo:

- **Tab A** — http://localhost:3000/d/logsmith-overview (LogSmith Overview dashboard).
- **Tab B** — http://localhost:3000/explore (Tempo datasource — trace waterfall for gateway -> ingest -> Kafka -> normaliser).

## Pre-flight (before supervisors arrive)

1. From repo root: `docker-compose up -d` (wait ~60s for services to come healthy).
2. Open Grafana Overview: http://localhost:3000/d/logsmith-overview.
3. Open Tempo Explore in a second tab: http://localhost:3000/explore (select Tempo datasource).
4. Open the LogSmith frontend: http://localhost:5173.
5. Confirm Prometheus is scraping: http://localhost:9090/targets — all seven targets `up`.

## Scene 1 — Baseline (~30s)

- Show the empty Overview dashboard.
- "This is LogSmith's observability dashboard — every panel is driven by Prometheus scraping each service's `/actuator/prometheus` endpoint."
- Start a single log-generator: `docker compose -f docker-compose.yml -f docker-compose.demo.yml up -d log-gen-default`.
- Wait ~15s; watch **Ingest rate** tick up, **Normaliser processed rate** follow.

## Scene 2 — Traffic spike (~60s)

- `docker compose -f docker-compose.demo.yml --profile all up -d`.
- Narrate: "Now 20+ simulated services are all shipping logs in parallel. Watch ingest rate climb, Kafka consumer lag briefly spike then drain as the normaliser catches up."
- Point at: **Ingest rate**, **Ingest throughput**, **Kafka consumer lag**, **Normaliser processed rate**, **Parser success %**, **Parse p95 duration**.

## Scene 3 — Trace drill-in (~60s)

- Switch to the Tempo Explore tab.
- Enter TraceQL in the query editor: `{ duration > 200ms }`.
- Pick a result, expand the waterfall.
- Narrate: "Here's a single log event's full journey — gateway received the request, ingest parsed the tenant key, produced to Kafka, the normaliser consumed from the topic, ran Grok parsing, applied redaction, and produced to the normalised topic. Every span is visible, and I can see exactly where time was spent."

## Scene 4 — Closeout (~15s)

- Jump back to Overview. Point at **HTTP 5xx rate per service** (should be near zero).
- "Error rate stayed flat throughout — the system stayed healthy under load."

## Cleanup

- `docker compose -f docker-compose.demo.yml down` (keeps the core stack running).

## Smoke-test commands (verification)

```bash
# Prometheus custom metrics visible on ingest:
curl -s localhost:8082/actuator/prometheus | grep '^logsmith_'

# All scrape targets healthy:
curl -s localhost:9090/api/v1/targets | jq '.data.activeTargets[] | {job: .labels.job, health}'

# Tempo has traces:
curl -s 'localhost:3200/api/search?tags=service.name%3Dgateway' | jq '.traces | length'
```
