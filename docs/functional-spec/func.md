# Functional Specification
## LogSmith
**Date:** 28 November 2025

| Student Name  | Student Number |
| ------------- | -------------- |
| Ali Ahmad     | 22312403       |
| Kaushal Sambhe| 22388443       |



# 0. Table of Contents

- [1. Introduction](#1-introduction)
  - [1.1 Overview](#11-overview)
  - [1.2 Business Context](#12-business-context)
  - [1.3 Glossary](#13-glossary)
- [2. General Description](#2-general-description)
  - [2.1 Product / System Functions](#21-product--system-functions)
  - [2.2 User Characteristics and Objectives](#22-user-characteristics-and-objectives)
  - [2.3 Operational Scenarios](#23-operational-scenarios)
  - [2.4 Constraints](#24-constraints)
- [3. Functional Requirements](#3-functional-requirements)
  - [3.1 Tenant Management](#31-tenant-management)
  - [3.2 Log Ingestion](#32-log-ingestion)
  - [3.3 Parser Profiles](#33-parser-profiles)
  - [3.4 Normalisation Service](#34-normalisation-service)
  - [3.5 Search and Retrieval](#35-search-and-retrieval)
  - [3.6 Alerts](#36-alerts)
  - [3.7 Live Tail](#37-live-tail)
  - [3.8 Selective Retrieval](#38-selective-retrieval)
  - [3.9 Anomaly Detection (Stretch)](#39-anomaly-detection-stretch)
- [4. System Architecture](#4-system-architecture)
- [5. High-Level Design](#5-high-level-design)
  - [5.1 User/Tenant Login](#51-usertenant-login)
  - [5.2 Log Ingestion](#52-log-ingestion)
  - [5.3 Parser Profile](#53-parser-profile)
    - [5.3.1 Updating Parser Profile Rules](#531-updating-parser-profile-rules)
  - [5.4 Live Tail](#54-live-tail)
  - [5.5 Selective Retrieval](#55-selective-retrieval)
    - [5.5.1 Hot Retrieval](#551-hot-retrieval)
    - [5.5.2 Cold Retrieval](#552-cold-retrieval)
  - [5.6 Anonomly Detection](#56-anonomly-detection)
  - [5.7 Use Case Diagram of System](#57-use-case-diagram-of-system)
- [6. Preliminary Schedule](#6-preliminary-schedule)
- [7. Appendices](#7-appendices)



# 1. Introduction

## 1.1 Overview
LogSmith is a lightweight, multi-tenant log intelligence platform designed for developers, Site Reliability Engineers (SREs) and small teams to monitor, search and analyze application logs in real time. While existing tools such as the ELK Stack or enterprise observability suites are powerful, they are often complex and heavy for smaller teams. LogSmith provides an alternative that focuses on the essentials of log aggregation, search, alerting and long-term storage without excessive overhead.

### High Level Function Overview
1. **Mutli-Tenant Log Ingestion:** Receives logs from multiple applications and isolates data per tenant with role-based access control to manage permissions. Allowing secure and organized log management.
2. **Parser Profiles & Redaction:** Converts raw logs into consistent structured fields using tenant-defined parsing rules, while also masking sensitive data.
3. **Search and Live Tail:** Supports real-time log streaming and full-text and regex-based search as well as time and field filtering, helping users to quickly find relevant log entries.
4. **Alerts:** Configurable alerting based on thresholds, rate, patterns and silence detection that can notify users via webhooks or email.
5. **Hot & Cold Storage:** Keeps recent logs in a searchable index for fast queries while archiving older logs as compressed NDJSON files for long-term storage and retrieval.
6. **Selective Retrieval:** Allows users to fetch archived logs from cold storage on demand for historical analysis.
7. **Interactive Web Dashboard:** A unified web interface for searching logs, managing tenants, configuring parser profiles and monitoring alerts in real time.
8. **(Stretch) Anomaly Detection:** Uses a supervised machine learning model trained on labeled public datasets to highlight unusual log events.

The system follows a multi-tier microservices architecture, with components for ingestion, normalization, alerting and storage. Logs flow through independent services ensuring scalability and fault tolerance. A central PostgreSQL database manages tenant metadata, user roles, parser profiles and alert configurations.

## 1.2 Business Context
LogSmith targets software teams, SREs and individual developers who need straightforward log monitoring and analysis without managing heavyweight infrastructure. It can be deployed as a multi-tenant SaaS  or as a self-hosted solution. The containerized setup enables demos and development on standard student or developer hardware.

## 1.3 Glossary

| Term | Definition |
|------|-------------|
| **Multi-Tenancy** | A single system serving multiple independent organisations (tenants) with isolated data. |
| **Tenant Isolation** | Ensuring that one tenant’s data cannot be accessed by another tenant within a shared system. |
| **RBAC (Role-Based Access Control)** | Security model restricting system access based on assigned roles and permissions. |
| **Kafka** | Distributed event streaming platform used to transport logs between system components. |
| **Kafka Topic** | A named channel in Kafka used to organize and distribute messages (logs). |
| **OpenSearch** | Open-source search and analytics engine used to index and query logs. |
| **Indexing** | Structuring and storing log data for fast search by timestamp, tenant, severity and fields. |
| **ILM (Index Lifecycle Management)** | OpenSearch feature that automates the rollover, retention and deletion of old indices. |
| **Normalization / Parsing** | Converting raw log text into structured JSON to make it searchable. |
| **Parser Profile** | Tenant-defined rules (JSON keys, regex, timestamp formats) for parsing and redacting logs. |
| **Redaction** | Removing or masking sensitive information (emails, IPs, tokens) from logs before storage. |
| **NDJSON** | Newline-delimited JSON; format used for storing archived logs efficiently. |
| **Hot Storage** | Fast, searchable storage in OpenSearch for recent logs. |
| **Cold Storage** | Archived, compressed NDJSON files stored for long-term retention. |
| **Cold Writer** | Background service that periodically exports logs from hot indices to cold storage. |
| **Selective Retrieval** | Process of temporarily restoring archived logs from cold storage for querying. |
| **Live Tailing** | Real-time streaming of incoming logs to the user interface. |
| **Alert Engine** | Service that evaluates alert rules and sends notifications when conditions are met. |
| **Alert Rule** | User-defined configuration specifying thresholds, rates, or patterns that trigger alerts. |
| **Cooldown** | Time period after an alert triggers during which duplicate alerts are suppressed. |
| **Normaliser** | Service that processes raw logs, applies parser profiles and outputs structured data. |
| **Indexer** | Component responsible for writing normalized logs into OpenSearch. |
| **SSE (Server-Sent Events)** | Protocol for pushing real-time updates from server to client over HTTP. |
| **Anomaly Detection** | Machine learning feature that identifies unusual log patterns or events. |
| **Supervised Learning** | ML technique that uses labeled datasets to train models for prediction. |
| **LogHub** | Collection of publicly available, labeled log datasets used for training anomaly detection models. |


---

# 2. General Description

## 2.1 Product / System Functions


1. **Multi-Tenant Log Ingestion**\
The system will accept logs from multiple applications through a secure API. Each log batch is authenticated using ingestion keys, ensuring that incoming data is automatically linked to the correct tenant. This enables multiple teams to share one instance of LogSmith while keeping all data fully isolated through role-based access control.

2. **Parser Profiles & Normalisation**\
The system will allow each tenant to define parser profiles that describe how their raw logs should be interpreted. These profiles specify the formats such as JSON  or grok-style patterns, as well as how to extract timstamps and map fields. Incoming logs are transformed into structured JSON to support consistent analysis.

3. **Redaction of Sensitive Information**\
To protect privacy and prevent data leakage, the system will automatically remove or mask sensitive information such as email addresses, IPs, tokens, or user identifiers. Redaction rules are applied during ingestion based on each tenant’s parser profile.

4. **Indexing & Fast Search**\
The system will index normalised logs into tenant-specific OpenSearch indices. Users can perform fast full-text, field-based, regex and time-range searches. Queries operate only on the tenant’s index, ensuring strict data isolation.

5. **Live Tailing (Real-Time Streaming)**\
The system will provide a real-time stream of incoming logs to the client using Server-Sent Events. This allows users to observe logs as they occur without requiring page refreshes or polling.

6. **Alert Engine**\
The system will evaluate user-defined alert rules based on thresholds, error patterns, rate changes, or silence conditions. Alerts can be configured with cooldowns to prevent duplication and spaming and can bed elivered via webhooks or email to notify users when issues arise.

7. **Cold Storage & Archival**\
The system will automatically archive older logs into compressed NDJSON files stored in object storage. This reduces storage cost while enabling long-term retention without keeping everything in OpenSearch.

8. **Selective Retrieval (Rehydration)**\
The system will allow users to request archived logs for specific time ranges. Only the required segments are restored into a temporary index. Rehydrated data automatically expires after a defined TTL.

9. **Interactive Web Dashboard**\
The system will provide a unified dashboard where users can search logs, view real-time tailing, configure parser profiles, set up alerts and manage ingestion keys. Visual components such as graphs and trend charts will help users understand log volumes, error spikes and alert patterns over time.

10. **Tenant Management**\
The system will support creating tenants, managing users, assigning roles, generating or revoking ingestion keys and configuring per-tenant retention policies. This allows different teams or organisations to use the platform securely within a shared environment.

11. **(Stretch) Event-Level Anomaly Detection**\
The system will include an optional machine learning module that scores incoming log events using supervised models trained on labelled datasets. This helps highlight unusual activity and detect potential issues.


## 2.2 User Characteristics and Objectives

> Describes the features of the user community, including their expected expertise with software systems and the application domain. Explain the objectives and requirements for the system from the user's perspective. It may include a "wish list" of desirable characteristics, along with more feasible solutions that are in line with the business objectives.

The primary users of LogSmith are developers and Site Reliability Engineers (SREs) who work with application logs as part of debugging, monitoring, and incident response. 

These users are familiar with log formats, basic observability concepts, and general backend workflows. They are expected to have experience using web dashboards, filtering tools and search interfaces. They should be able to interpret structured log data and apply filters to narrow down issues quickly. They benefit from tools that reduce manual effort during high-pressure situations such as outages or deployments.


**User Objectives**

- The user will be able to send logs from their applications with minimal setup and without learning complex tooling.  
- The user will be able to view their logs in a clean, structured format that is easy to read and explore.  
- The user will be able to quickly find the cause of issues through filtering, time-range selection, and keyword search.  
- The user will be able to watch logs live during deployments, debugging, or suspected outages.  
- The user will be able to receive alerts when error rates increase, certain patterns appear, or their service stops producing logs.  
- The user will be able to organise their own log formats using simple parsing rules without needing deep technical expertise.  
- The user will be able to access older logs when needed, even if those logs are archived.  
- The user will be able to manage team access and ensure that only authorised users can view or modify their logs.

**User Wish List**

- Automatic recognition or suggestions for parsing new log formats.  
- Intelligent detection of anomalies without needing ML.  
- Very fast search even during incidents where time is critical.  
- A frictionless setup process for onboarding new services.  
- Logs that are already cleaned of sensitive data without manual intervention.

---


## 2.3 Operational Scenarios

### **Scenario 1: User/Tenant Login**

| Objective | To authenticate users (individuals or tenant members) and grant them access to the platform. |
|-----------|------------------------------------------------------------------------------------------------|
| **Description** | Users can login via Google OAuth, GitHub OAuth, or Email/Password to access their tenant dashboard. |
| **Steps** |
| 1 | User navigates to the web application’s login page. |
| 2 | System prompts for verification (OAuth or Email/Password). |
| 3 | If authentication succeeds, tenant profile is loaded. |
| 4 | User is directed to their dashboard. |
| 5 | If login fails, the user is prompted to retry. |

![Login Use Case](diagrams/loginUseCase.png)
---

### **Scenario 2: Log Ingestion**

| Objective | Allow tenants to send application logs into the system. |
|-----------|----------------------------------------------------------|
| **Description** | Tenants create ingestion keys so their applications can send logs via HTTP. |
| **Steps** |
| 1 | Tenant admin creates ingestion key. |
| 2 | Applications use this key to send logs to `/ingest` endpoint. |
| 3 | API Gateway validates key and identifies tenant. |
| 4 | Logs are published to the Kafka topic associated with the tenant. |
| 5 | System passes logs to the normalization process. |
![Ingestion Use Case](diagrams/ingestionUseCase.png)
---

### **Scenario 3: Log Search and Retrieval**

| Objective | Allow users to search, filter and retrieve both hot and cold logs. |
|-----------|----------------------------------------------------------------------|
| **Description** | Users query OpenSearch for recent logs or fetch older logs from cold storage. |
| **Steps** |
| 1 | User selects a time window or keyword in the search bar. |
| 2 | Query is sent to the backend search service. |
| 3 | Service queries OpenSearch for recent logs (hot retrieval). |
| 4 | If older logs are needed, Selective Retrieval Service is triggered. |
| 5 | NDJSON files are fetched from cold storage and temporarily rehydrated. |
| 6 | Logs are displayed in a structured table or JSON view. |
![Hot Use Case](diagrams/hot.png)
![Cold Use Case](diagrams/cold.png)


---
---

### **Scenario 4: Parser Profile Setup**


| Objective | Define how logs from different applications are parsed and normalized. |
|-----------|----------------------------------------------------------------------|
| **Description** | Allow tenant admins to modify existing parser profiles. |
| **Steps** |
| 1 | Admin opens Parser Profiles section. |
| 2 | Creates new profile and defines parsing rules (JSON keys, regex, timestamps). |
| 3 | Profile is saved and applied to tenant’s logs. |
| 4 | Normalization service uses profile to transform logs before indexing. |
| 5 | Admin can update or version profiles if needed. |
![Parser Profile Use Case](diagrams/prof.png)
---

### **Scenario 5: Updating Parser Profile**

| Objective | Allow tenant admins to modify existing parser profiles |
|-----------|----------------------------------------------------------------------|
| **Description** | Admins can update parsing rules when log formats change or new fields are added in their applications. |
| **Steps** |
| 1 | Admin opens Parser Profiles section. |
| 2 | Selects an existing profile from the list. |
| 3 | Edits parsing rules, such as JSON keys, regex patterns or timestamp formats |
| 4 | Admin saves changes |
| 5 | The system creates a new version of the parser profile and applies it to all new incoming logs |
![Parser Profile Updated Use Case](diagrams/updated.png)
---
### **Scenario 5: Live Tail**

| Objective | View incoming log events in real-time. |
|-----------|----------------------------------------|
| **Description** | Users can watch live logs to identify active issues immediately. |
| **Steps** |
| 1 | User opens live tail dashboard. |
| 2 | WebSocket connection is established with backend. |
| 3 | Backend subscribes to tenant Kafka topics. |
| 4 | New logs are streamed directly to the UI. |
| 5 | User can pause, filter, or clear live feed. |
![Live Tail Updated Use Case](diagrams/tail.png)
---

### **Scenario 6: Alert Configuration**

| Objective | Notify users when logs match patterns, thresholds, or go silent. |
|-----------|------------------------------------------------------------------|
| **Description** | Users define alert rules like “error rate > 5%” or “service down for 10 minutes.” |
| **Steps** |
| 1 | User navigates to Alerts section. |
| 2 | Defines rules (threshold, pattern, silence). |
| 3 | Rule is saved to Postgres. |
| 4 | Alert engine continuously evaluates logs and triggers alerts when conditions are met. |
![Alert Updated Use Case](diagrams/alert.png)
---

### **Scenario 7: Anomaly Detection**

| Objective | Detect unusual patterns or behaviors in log data using machine learning. |
|-----------|--------------------------------------------------------------------------|
| **Description** | The system uses a trained anomaly detection model to analyze normalized logs and identify deviations from normal activity. |
| **Steps** |
| 1 | Admin enables anomaly detection in the Alerts section. |
| 2 | Normalized logs are streamed from Kafka to the ML service. |
| 3 | The ML model scores logs in real time for anomalies. |
| 4 | If an anomaly is detected, an alert is triggered and saved in Postgres. |
| 5 | The alert appears in the Alerts Dashboard with details about the anomaly. |
![Anomaly Detection Use Case](diagrams/detect.png)

## 2.4 Constraints

- **Resource:** Constraints Amazon S3 does not provide unlimited storage for free tiers. We must observe our usage to ensure we stay within free tier limits.

- **Compliance / Security:** Sensitive log data may require redaction and encryption; data isolation between tenants must be maintained.

-	**Multi-Tenancy:** The design must ensure strict tenant isolation for both logs and configuration, including parser profiles and alerts.

---

# 3. Functional Requirements

> Requirements are grouped and ranked by criticality. Each item includes description, criticality, technical issues and dependencies.

## 3.1 Tenant Management
- **Description:** Create, manage and delete tenants. Tenant admins invite users, assign roles and generate ingestion keys. Non-admins have role-limited access based off admin configurations
- **Criticality:** High - Essential for maintaining tenant isolation, user roles and control access between users, Without it core features such ingestion and alerts cannot function securely 
- **Technical issues:** Strict data isolation, concurrent updates to tenant config.
- **Dependencies:**
  - Foundational for all other requirements that require tenant management.

## 3.2 Log Ingestion
- **Description:** Accept logs via HTTPS to `/ingest`, authenticated by ingestion keys. Support JSON and raw text payloads and publish to Kafka topics partitioned by tenant or source.
- **Criticality:** High - This feature is essential as it is the entry point for logs into the system. Without this feature, logs can be lost, impacting monitoring, compliance and operational guidelines 
- **Technical issues:** High-volume handling, retries, backpressure, partial acceptance of malformed payloads.
- **Dependencies:**
  - Tenant Management (3.1) – Ensures only authorized tenants can send logs and maintain proper isolation.
  - Parser Profiles (3.3) – Needed to parse incoming logs according to tenant's specific log formats.
  - Kafka – Used to publish ingested logs for downstream processing.

## 3.3 Parser Profiles
- **Description:** Tenants define parser profiles (JSON mappings, regex, timestamp formats, redaction rules). Profiles are versioned and stored in Postgres.
- **Criticality:** High - Tenant can have different log formats, the system needs to correctly parse and adapt to each tenant’s specific format
- **Technical issues:** Balancing expressive rules with safety, providing preview/validation and versioning
- **Dependencies:** 
  - Normalisation Service (3.4) – Requires parser profiles to correctly normalize and redact logs.
  - Log Ingestion (3.2) – Receives logs that need to be parsed according to profiles.
  - Postgres – Stores versioned parser profiles and metadata.

## 3.4 Normalisation Service
- **Description:** Consume raw events from Kafka, apply parser profiles and redaction, emit normalized JSON events to downstream topics for indexing and alert evaluation.
- **Criticality:** High - Ensures all logs are correctly normalized and redacted before being used by other features
- **Technical issues:** Throughput, correct timestamp parsing (timezones), handling mixed JSON/text, idempotency, retries.
- **Dependencies:**
  - Parser Profiles (3.3) – Uses profiles to parse and redact logs correctly.
  - Log Ingestion (3.2) – Source of raw logs to normalize.
  - Kafka – Consumes raw logs for normalization.
  - Postgres - Stores metadata for parser profiles and normalization.

## 3.5 Indexing & Search
- **Description:** Index normalized events into OpenSearch with optimized mappings for common fields (timestamp, tenant_id, service, severity). Support queries by time range, field filters, text and regex.
- **Criticality:** High - Ensures fast search and retrieval of logs. Failures or slow indexing directly impact monitoring, alerting and analysis."
- **Technical issues:** Mapping design, bulk ingest throughput, ILM policies, query performance (regex), limited experience with using OpenSearch
- **Dependencies:** 
  - Normalisation Service (3.4) – Requires normalized logs to index.
  - Alerts Service (3.7) – Uses indexed logs for alert evaluation.
  - Parser Profiles (3.3) – Ensures logs are parsed consistently before indexing.

## 3.6 Live Tail
- **Description:** Real-time streaming of incoming events to front-end clients (WebSocket/SSE). Allow pause, filters and client-side sampling.
- **Criticality:** Medium-High - Ensures real-time monitoring and debugging of logs 
- **Technical issues:** handling high volumes of logs
- **Dependencies:** 
  - Kafka consumer for live topics – Streams incoming logs in real time.
  - WebSocket/SSE gateway – Delivers real-time logs to users.
  - Log Ingestion (3.2) – Source of logs for real-time streaming.

## 3.7 Alerts
- **Description:** Users define alert rules (thresholds, patterns, silence). The alert engine evaluates rules continuously, applies cooldowns and notifies via webhooks or email.
- **Criticality:** Midium - Ensures timely notification of important events
- **Technical issues:** Querying OpenSearch effectively, rule persistence and versioning
- **Dependencies:** 
  - Normalized events – Alerts require processed logs to evaluate rules.
  - Postgres for rule storage – Stores alert rules, versions and cooldowns.
  - Log Ingestion (3.2) – Source of logs for triggering alerts.

## 3.8 Cold Storage & Selective Retrieval
- **Description:** Move older data from OpenSearch to compressed NDJSON in object storage. Restore selected files temporarily for queries using the Selective Retrieval service.
- **Criticality:** Medium - Searching for logs is essential for historical analysis; without this feature, it becomes difficult to investigate past incidents, perform audits, or track long-term events.
- **Technical issues:** Efficient retrieval, cleanup of old files, TTL enforcement.
- **Dependencies:** 
  - Postgres (metadata) – Tracks location and TTL of archived files.
  - Object storage – Stores compressed historical log files.
  - OpenSearch – Source of logs to be archived and for selective restoration.

## 3.9 Anomaly Detection (Stretch)
- **Description:** Optionally apply supervised ML models to detect unusual log patterns and flag anomalies.
- **Criticality:** Low-Medium - This feature is useful for identifying unusual log patterns; without this feature, anomalies may go unnoticed
- **Technical issues:** Labeled dataset availability, model performance.
- **Dependencies:** 
  - Log Ingestion (3.2) – Provides logs to feed into ML models.
  - ML libraries – Needed to train and run anomaly detection models.
  - Optional storage for training data – Stores labeled datasets for supervised learning.

# 4. System Architechture
### 4.1 Web Client
The web client provides the main interface for users to interact with Log Smith. The web client is built using React, Vite and Tailwind CSS, it allows users to:
- Manage tenants, users and ingestion keys.
- Configure and preview parser profiles.
- Define and edit alert rules.
- Perform live and historical log searches.
- Visualise alert  trends and anomalies.

### 4.1.2 Ingestion Service
The Ingestion Service, implemented with Spring Boot WebFlux, exposes the /ingest endpoint which applications send logs as JSON (NDJSON) over HTTPS.
Each request includes an ingestion key to authenticate the tenant.
The service:
- Performs lightweight schema validation.
- Appends tenant metadata.
- Publishes the raw events to a Kafka topic (logs.raw) for asynchronous processing.

### 4.1.3 Normalisation & Redaction Service

The Normalisation Service consumes messages from the Kafka logs.raw topic.
It applies the appropriate parser profile for the tenant to handle both structured logs and unstructured logs.

Processing includes:
- Extracting timestamps and key fields.
- Applying rules from the parser profile.
- Redacting sensitive data (emails, IPs, etc.) based on configurable patterns from the parser profile

### 4.1.4 Indexing & Search (OpenSearch Integration)

The Indexing Service consumes normalised logs from Kafka and writes them to OpenSearch using the Bulk API for efficiency. (CHANGE)
Each tenant is assigned its own index pattern to ensure data isolation and controlled retention.

OpenSearch provides:
- Full-text and field-based search.
- Time-range filtering.
- Index Lifecycle Management (ILM) for hot data retention

The Search API, built with Spring Boot, exposes endpoints for users to query OpenSearch, filter results and stream new entries via WebSocket for the live tail feature.

### 4.1.5 Selective Retrieval & Cold Storage Service

To manage storage efficiently, LogSmith implements hot and cold data retention:
- Hot data: recent logs in OpenSearch for fast search and alerting.
- Cold data: compressed NDJSON files updated regularly by the Cold Writer Service to MinIO/S3 per tenant.

### 4.1.6 Tenant Management System
Authentication and tenant isolation are handled centrally via Spring Security and JWT.
Each tenant (organisation or individual) has:

- Namespace.
- Configurable roles (admin, SRE, developer etc).
- Ingestion keys for log shippers.

This information is persisted in PostreSQL

### 4.1.7 Anomaly Detection Service(Stretch)

As a stretch feature, LogSmith includes a supervised Anomaly Detection Service written in Python.
It is trained on labeled public datasets using TensorFlow.

The model runs as a side process, producing a per-event probability score that is indexed into OpenSearch.
This allows users to view anomalies alongside normal alerts in the dashboard for added insight.

### 4.1.8 Database

A single PostgreSQL instance underpins control-plane functionality, storing:
- Tenant and user metadata.
- Parser profiles and alert configurations.
- Ingestion keys, user role bindings and data rehydration policies.
It interacts with backend services via Spring Data JPA and Hibernate for convenience and type safety.
# 5. High Level Design

## 5.1 User/Tenant Login 
![UserTenantLogin](diagrams/UserTenantLogin.png)

## 5.2 Log Ingestion
![LogIngestion](diagrams/LogIngestion.png)

## 5.3 Parser Profile 
![Parser Profile Flow](diagrams/parserProfile.png)
### 5.3.1 Updating Parser Profile Rules
![Updating Parser Profile Flow](diagrams/updatingparserProfile.png)

## 5.4 Live Tail
![Live Tail](diagrams/liveTail.png)

## 5.5 Selective Retrieval
### 5.5.1 Hot Retrieval
![Hot Retrieval](diagrams/hotRetrieval.png)

### 5.5.2 Cold Retrieval
![Cold Retrieval](diagrams/coldRetrieval.png)

### 5.6 Anonomly Detection
![Anonomly Detection](diagrams/detection.png)





# 6. Preliminary Schedule

# 7. Appendices

