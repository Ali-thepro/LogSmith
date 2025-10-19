# School of Computing &mdash; Year 4 Project Proposal Form

## SECTION A

|                     |                   |
|---------------------|-------------------|
|Project Title:       | LogSmith          |
|Student 1 Name:      | Ali Ahmad         |
|Student 1 ID:        | 22312403          |
|Student 2 Name:      | Kaushal Sambhe    |
|Student 2 ID:        | 22388443          |
|Project Supervisor:  | Dr Graham Healy   |


## SECTION B

### Introduction
LogSmith is a client and server log intelligence platform for developers, SREs, and small teams. It ingests streaming logs from multiple applications, normalises and redacts them, indexes them for fast search, provides a live view during incidents, and raises dependable alerts on patterns and on silence. Optional anomaly detection can flag unusual events using a simple, explainable model trained on public datasets. The goal is to turn raw logs into quick answers in a single interface so engineers can see what changed, who is affected, and whether action is needed now.


The system is multi-tenant so different teams can share one deployment without mixing data. It is designed for everyday practicality: predictable hot storage for fast queries, compressed newline-delimited JSON files for cold storage, parser profiles with a preview to avoid guesswork, and alert rules that are easy to tune. Everything runs locally with containerised components so the full demo works on student hardware without paid services.

---

### Outline

The project aims to build a distributed, web-based log intelligence platform that provides real-time log ingestion, search, alerting and retention.

Logs are sent as newline-delimited JSON (NDJSON) over HTTPS using API keys for tenant authentication [1]. The normaliser uses parser profiles to handle both structured JSON and plain text, mapping timestamps and fields consistently while applying redaction to remove sensitive data like emails and IPs.

Search is designed for speed and clarity: users filter by time and fields before applying text or regex search. A live tail stream shows new events in real time with sampling to reduce noise without hiding errors. Alerts support thresholds, rates, patterns and silence detection with cooldowns to prevent the same alert from being constantly spammed. Notifications can be delivered to webhooks or email for integration with team tools.

Older data is moved from hot indices to compressed NDJSON files with a manifest for easy retrieval. Selective retrieval temporarily restores cold data for analysis, automatically cleaning up after expiry.

As a stretch, LogSmith can add a supervised anomaly detector trained on labeled public datasets, offering a simple per-event probability score as an additional signal alongside normal rules.

---

### Background

The idea for LogSmith came from using established stacks like ELK and Datadog during internships. We noticed that, while these tools are powerful, they often feel heavy and complex for smaller teams or educational projects that just need clear, fast answers from their logs. Developers still spend time reconciling mixed log formats, tuning alerts, digging through dashboards to see what changed or issues with  trying to validate an old slice of logs without bloating hot storage.

We wanted to explore whether a lighter, multi-tenant system could bring the essential parts of log intelligence (ingestion, parsing, redaction, search, live tail and alerting) into a simpler, unified workflow. Instead of building another monolithic tool, LogSmith focuses on the core engineering problems behind those features.

Beyond the practical implementation, the project also serves as a way to deepen our understanding of microservice architecture and distributed systems designing and testing.

---

### Achievements

**Target users**
- Developers and SREs who need to search and tail logs during incidents and tests
- Assessors who want to evaluate a coherent system with measurable behaviour

**Planned functions**
- Multi-tenant support for individual users and organisations.
- Role-based access control (admins, SREs, developers).
- Log ingestion through shippers using defined endpoints.
- Parser profiles with preview for defining and adjusting parsing rules.
- Normalisation of logs from various sources and formats.
- Indexed search with time and field filters, then text or regex
- Live tail with server-side sampling
- Alerts for thresholds, rates, patterns, and absence with cooldowns and delivery
- Hot retention policies and compressed newline-delimited JSON files for cold storage
- Selective retrieval of archived (cold) logs for temporary rehydration and analysis.
- Data visualisation dashboards for trends and alert summaries.
- Testing/CI: unit + integration tests per microservice; Compose-based end-to-end job

**Stretch**
- Event-level supervised anomaly scoring trained on labelled public logs [2].

---

### Justification

**Why**\
Modern applications generate large volumes of logs, which makes it difficult and time-consuming to analyse manually. Teams need predictable ingestion, consistent fields, and alerts that is accurate and actionable. A small number of well chosen capabilities is more useful than a long feature list that is hard to validate and test.

**When**\
During development, testing, incident response, new releases, and load testing.

**Where**\
Any service that emits logs in student projects and small teams. Or environments with multiple applications are generating logs, such as enterprise software or SaaS platforms.

**How**\
By continuously ingesting logs, normalizing and indexing them, providing search and live tail functionality, and raising alerts for errors, patterns, or anomalies, enabling faster and more efficient incident response.

**Ethics and data**\
Redaction at ingest by default, short hot retention by policy, per-tenant isolation, and public datasets for any training or demo content.

---

### Programming language(s)

- Java for backend services using Spring Boot
- TypeScript for the web frontend using React
- Python for the stretch anomaly model
- SQL for PostgreSQL

---

### Programming tools / Tech stack

**Streaming and storage**
- Apache Kafka for ingest pipelines [3]
- OpenSearch for indexing and search with lifecycle management for retention [3] [4]
- Compressed newline-delimited JSON files for cold storage, see streaming JSON background [1]

**Backend**
- Spring Boot with WebFlux for the ingest endpoint, Spring Security for auth, and Spring Data JPA / Hibernate for database access [5]
- OpenSearch Java client and parser libraries including JSONPath and grok-style patterns [6] [7] [8]
- JUnit and Mockito for unit and integration testing across microservices [9] [10]

**Control plane**
- PostgreSQL for tenants, users, memberships, API keys, parser profiles, alerts, and manifests [11]
- MinIO or Amazon S3 for cold storage of archived log files [12] [13].

**Frontend**
- React, Vite, and Tailwind for a clean search console, live tail, alerts, and settings
- Jest and React Testing Library for component and UI integration testing [14] [15]
- Playwright for end-to-end testing [16]

**Dev and ops**
- Docker and Docker Compose to run Kafka, Postgres, OpenSearch, and the app locally
- GitLab CI/CD, for unit, integration tests and linters
- Pre-commit hooks for code and commit formatting and lint enforcement

**Datasets and Python libraries for the anomaly classifier**
- LogHub labelled public log datasets such as HDFS and BGL [2]
- Machine learning libraries including scikit-learn, TensorFlow, Keras, and PyTorch
---
### Hardware

- No special hardware is required for development or demo.
- Student laptops will be sufficient for development and demo.

---
### Learning Challenges

- **Spring Boot & Java microservices:**\
Build small, independent APIs, implement backpressure and batching so WebFlux -> Kafka ingestion stays lossless under bursts.

- **Kafka Streams for real-time ingestion:**\
Build a pipeline in Kafka Streams: which topics you read from, which steps you run, and which topics you write to.

- **OpenSearch indexing & query design:**\
Define index mappings and analyzers for mixed JSON/text logs; use bulk APIs for throughput and ILM rules for automatic data retention.

- **Parsing & redaction:**\
Handle both JSON and plain-text logs with parser profiles and ordered redaction to remove sensitive data without losing context.

- **Multi-tenant auth & isolation:**\
Implement JWT and RBAC; enforce tenant scope on every query and verify isolation through automated tests.

- **Live tail over SSE/WebSocket:**\
Stream logs in real time with backpressure and sampling to keep the UI responsive while preserving critical events.

- **Selective retrieval from cold storage:**\
Rehydrate only the requested time range using manifest tracking, stable IDs, and automatic TTL cleanup.

- **Alerts:**\
Design alerts for patterns and silence; measure latency and control noise using cooldowns and threshold tuning.

- **Stretch: event-level anomaly detection:**\
Train and integrate a simple, explainable ML model to flag unusual log events based on public datasets.


---
### Breakdown of work


**Student 1 - Ali Ahmad**
- Develop tenant management and related access control and authentication logic
- Implement log ingestion pipeline using Spring WebFlux and Kafka
- Normalise and redact logs and implement cold writer, writing per-tenant compressed NDJSON files to cold storage
- Search and live tailing API service in Spring boot for searching and real time log streaming
- Develop corresponding frontend components for tenant management, searching and live tail interface

**Student 2 - Kaushal Sambhe**
- Implement parser profile system for log normalisation and rule definitions
- Integrate OpenSearch for log indexing and search queries
- Develop the Alert engine for threshold, pattern and silence-based alerts
- Build corresponding frontend components for parser profile management, search interface, and alert configuration




**Both**
- Overall system architecture and API design
- Selective retrieval service  development
- Docker compose and CI/CD setup
- Event-level anomaly detection stretch if time allows
- Peer reviews and end-to-end tests


---


### Risk Register


| Description | Likelihood | Severity | Mitigation |
|-------------|------------|----------|------------|
| Backpressure or batching errors cause dropped ingested logs | Medium | High | Bounded queues, request size and rate limits, retries with backoff, and integration tests with burst traffic. |
| Search node slow or out of memory during demo | Medium | High | Tune heap, limit fields indexed by default, prefer field filters before regex, use ILM to keep hot small, test datasets sized for demo. |
| Parser profile breaks after a log format change | Medium | Medium | Preview with coverage before activation, versioned profiles, quick rollback, and per-source overrides. |
| Alerts become too noisy or inaccurate | Medium | Medium | Cooldowns (wait before sending the same alert again), min-count thresholds (require a minimum number of events before triggering) , per-service thresholds, and an alert load per hour dashboard ( helps detect if the system is too noisy). |
| Cold files grow without control | Low | Medium | The risk is that archived log files could grow forever if not managed, filling up disk or object storage. To prevent that, each tenant’s files are tracked in a manifest, rotated and compressed regularly, and automatically cleaned up according to retention limits. |
| Multi-tenant access bug | Low | High | There’s a risk that one customer could accidentally access another customer’s logs. To prevent that, all database and search queries automatically include the tenant ID, some data is stored in separate per-tenant indexes and automated tests confirm no cross-tenant data leaks. |
| TTL for rehydrated logs from selective retriever not enforced properly | Low | Medium | If temporary rehydrated log data isn’t deleted after its time limit, storage could slowly fill up. To prevent that, each job has an expiry time, a cleanup process deletes old data automatically, and tests verify it works. An ILM policy can provide an extra safety layer.  |
| Lack of labeled data for anomaly detection     |  Low  |  High | Synthesise artificial training data, keep ML event-level.   |
| CI resource limits (college GitLab runners)| Low  | High | The university’s CI servers might not have enough resources to run all tests at once. To handle that, the setup uses lighter configs in CI, schedules heavier tests to run nightly. |
| PII (Personally Identifiable Information)  handling concerns | Low |  High | Logs might contain personal or sensitive data. The system removes that data automatically during ingestion, and keeps logs only for a limited time. |


---


#### Student 1 - Ali Ahmad
I will take responsibility for developing the tenant management system and implementing access control and authentication logic. I will also build the log ingestion pipeline using Spring WebFlux and Kafka. In addition, I will handle log normalisation and redaction, as well as develop the cold writer to store per-tenant compressed NDJSON files in cold storage. I will create the search and live tailing API service using Spring Boot for log search and real-time streaming. I will also develop the frontend components for tenant management, search, and live tailing interfaces.




#### Student 2 - Kaushal Sambhe
I will take responsibility for implementing the parser profile system for log normalisation and rule definitions. I will integrate OpenSearch for indexing and executing search queries. I will also develop the alert engine that supports threshold, pattern, and silence-based alerts. Alongside this, I will create the frontend components for parser profile management, the search interface, and alert configuration.


---


### References


[1] JSON streaming and line-delimited formats
https://en.wikipedia.org/wiki/JSON_streaming


[2] LogHub datasets
https://github.com/logpai/loghub


[3] Apache Kafka
https://kafka.apache.org/


[3] OpenSearch
https://opensearch.org/


[4] OpenSearch Index Lifecycle Management
https://docs.opensearch.org/latest/im-plugin/ism/policies/


[5] Spring Boot
https://spring.io/projects/spring-boot


[6] OpenSearch Java client\
https://docs.opensearch.org/latest/clients/java/


[7] JSONPath
https://goessner.net/articles/JsonPath/


[8] Grok patterns overview
https://www.elastic.co/guide/en/logstash/current/plugins-filters-grok.html


[9] JUnit \
https://junit.org/


[10] Mockito\
https://site.mockito.org/


[11] PostgreSQL
https://www.postgresql.org/


[12] MinIO\
https://www.min.io/


[13] Amazon S3\
https://aws.amazon.com/s3/


[14] Jest\
https://jestjs.io/


[15] React Testing Library\
https://testing-library.com/docs/react-testing-library/intro/


[16] Playwright\
https://playwright.dev/

