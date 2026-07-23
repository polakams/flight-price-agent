# Flight Price Agent

An AI-powered microservice that monitors flight prices and notifies you when fares drop or hit your target price. Built for the **Polakams LLC** portal.

> **Design principle:** The agent *searches and reports only*. It never books, reserves, or purchases anything. Every purchase is a deliberate human decision.

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        Polakams LLC Portal                              │
│                    (REST API consumer)                                  │
└───────────────────────────┬─────────────────────────────────────────────┘
                            │ HTTP  /api/watches
                            ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                     Flight Price Agent  :8080                           │
│                     Spring Boot 3.4.1 · Java 21                        │
│                                                                         │
│  ┌──────────────────┐   ┌──────────────────┐   ┌────────────────────┐  │
│  │  REST Controller │   │ Price Check      │   │  Notification      │  │
│  │  /api/watches    │   │ Scheduler        │   │  Service           │  │
│  │                  │   │ (every 6 hours)  │   │  (Gmail SMTP)      │  │
│  └────────┬─────────┘   └────────┬─────────┘   └────────┬───────────┘  │
│           │                      │                       │              │
│           └──────────────────────▼───────────────────────┘              │
│                         FlightPriceAgentService                         │
│                                                                         │
│  ┌──────────────────────────────────────────────────────────────────┐   │
│  │                    Spring AI ChatClient                          │   │
│  │           (ChatModel: Gemini 2.5 Flash via Google AI Studio)    │   │
│  └──────────────────────────┬───────────────────────────────────────┘   │
│                             │ MCP STDIO                                 │
│  ┌──────────────────────────▼───────────────────────────────────────┐   │
│  │           google-flights-mcp  (Node.js subprocess)               │   │
│  │                    12 flight search tools                        │   │
│  │                  No API key · No booking                         │   │
│  └──────────────────────────────────────────────────────────────────┘   │
│                                                                         │
│  ┌─────────────────────────────┐                                        │
│  │   MongoDB Atlas             │                                        │
│  │   • flight_watches          │                                        │
│  │   • price_observations      │                                        │
│  └─────────────────────────────┘                                        │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## System Flow Diagram (Figma / FigJam)

Copy the blocks below into a **FigJam** board (figma.com → New FigJam). Each block is a sticky note or frame. Connect them with arrows left-to-right / top-to-bottom.

```
╔══════════════════╗       POST /api/watches      ╔═══════════════════╗
║  Polakams Portal ║ ──────────────────────────►  ║  REST Controller  ║
║  (HTTP client)   ║                              ║  FlightWatch-     ║
╚══════════════════╝                              ║  Controller.java  ║
                                                  ╚═════════┬═════════╝
                                                            │ save
                                                            ▼
                                                  ╔═══════════════════╗
                                                  ║  MongoDB Atlas    ║
                                                  ║  flight_watches   ║
                                                  ╚═════════╤═════════╝
                                                            │ findByActiveTrue()
                                              every 6h      │
                          ╔═══════════════════╗             │
                          ║ PriceCheck        ◄─────────────┘
                          ║ Scheduler         ║
                          ╚═════════╤═════════╝
                                    │ findCheapestFor(watch)
                                    ▼
                          ╔═══════════════════╗
                          ║ FlightPrice       ║
                          ║ AgentService      ║
                          ╚═════════╤═════════╝
                                    │ prompt()
                                    ▼
                          ╔═══════════════════╗
                          ║  Spring AI        ║
                          ║  ChatClient       ║
                          ║  Gemini 2.5 Flash ║
                          ╚═════════╤═════════╝
                                    │ MCP tool calls (STDIO)
                                    ▼
                          ╔═══════════════════╗
                          ║ google-flights-   ║
                          ║ mcp (Node.js)     ║
                          ║ 12 search tools   ║
                          ╚═════════╤═════════╝
                                    │ scrapes
                                    ▼
                          ╔═══════════════════╗
                          ║  Google Flights   ║
                          ╚═════════╤═════════╝
                                    │ FlightQuote { price, airline,
                                    │              stops, bookingUrl }
                          ┌─────────┴──────────┐
                          ▼                    ▼
               ╔══════════════════╗  ╔══════════════════╗
               ║  MongoDB Atlas   ║  ║ Notification     ║
               ║  price_          ║  ║ Service          ║
               ║  observations    ║  ║ Gmail SMTP       ║
               ╚══════════════════╝  ╚════════╤═════════╝
                                              │
                                              ▼
                                    ╔══════════════════╗
                                    ║  User Email      ║
                                    ║  "New low found" ║
                                    ╚══════════════════╝
```

### Figma Color Guide

| Component | Background | Border |
|---|---|---|
| Polakams Portal | `#E3F2FD` | `#1565C0` |
| REST Controller | `#E8F5E9` | `#2E7D32` |
| Scheduler | `#FFF3E0` | `#E65100` |
| FlightPriceAgentService | `#F3E5F5` | `#6A1B9A` |
| Spring AI / Gemini | `#EDE7F6` | `#4527A0` |
| google-flights-mcp | `#FCE4EC` | `#AD1457` |
| Google Flights | `#E8EAF6` | `#283593` |
| MongoDB Atlas | `#E8F5E9` | `#1B5E20` |
| Notification / Email | `#FFF8E1` | `#F57F17` |

---

## API Reference

### Base URL
```
http://localhost:8080                      (local dev)
https://flight-agent.polakams.com          (GKE production)
http://flight-price-agent.flight-agent.svc.cluster.local   (internal cluster)
```

---

### `GET /api/watches`
List all flight watches.

**Response:**
```json
[
  {
    "id": "6a6251ebf15d857b9df24951",
    "originAirport": "PHL",
    "destinationAirport": "HYD",
    "departDate": "2026-11-10",
    "returnDate": "2026-12-01",
    "targetPrice": 900.00,
    "bestPriceSeen": 742.50,
    "bestPriceAirline": "Air India",
    "lastCheckedAt": "2026-07-23T17:30:00Z",
    "notifyEmail": "sarab@polakams.com",
    "active": true,
    "checkCron": null
  }
]
```

---

### `POST /api/watches`
Create a new flight watch.

**Request:**
```json
{
  "originAirport": "PHL",
  "destinationAirport": "HYD",
  "departDate": "2026-11-10",
  "returnDate": "2026-12-01",
  "targetPrice": 900,
  "notifyEmail": "sarab@polakams.com"
}
```

| Field | Type | Required | Description |
|---|---|---|---|
| `originAirport` | string | yes | IATA code (e.g. `PHL`, `JFK`) |
| `destinationAirport` | string | yes | IATA code (e.g. `HYD`, `BOM`) |
| `departDate` | date | yes | `YYYY-MM-DD` |
| `returnDate` | date | no | `YYYY-MM-DD` — omit for one-way |
| `targetPrice` | number | no | Notify when price ≤ this. Null = notify on any new low |
| `notifyEmail` | string | yes | Email to send alerts to |
| `checkCron` | string | no | Per-watch cron override (e.g. `0 0 */2 * * *`) |

**Response:** Created `FlightWatch` with assigned `id`.

---

### `POST /api/watches/{id}/check-now`
Trigger an immediate live price check. Exercises the full AI → MCP → Google Flights chain.

**Response:**
```json
{
  "found": true,
  "price": 742.50,
  "currency": "USD",
  "airline": "Air India",
  "stops": 1,
  "departTime": "2026-11-10T22:15:00",
  "arrivalTime": "2026-11-12T06:30:00",
  "bookingUrl": "https://www.google.com/flights/...",
  "summary": "PHL → HYD via DEL, 1 stop, ~18h total. Air India AI-119."
}
```

---

### `GET /api/watches/{id}/history`
All recorded price observations for a watch, newest first.

**Response:**
```json
[
  {
    "id": "...",
    "watchId": "6a6251ebf15d857b9df24951",
    "price": 742.50,
    "airline": "Air India",
    "rawSummary": "PHL → HYD via DEL, 1 stop, ~18h",
    "observedAt": "2026-07-23T17:30:00Z"
  }
]
```

---

### `DELETE /api/watches/{id}`
Delete a watch and stop monitoring it.

---

### `GET /actuator/health`
Returns `{"status":"UP"}` when the service, MongoDB, and MCP subprocess are all healthy.

---

## Data Model

### `flight_watches`

| Field | Type | Description |
|---|---|---|
| `_id` | ObjectId | MongoDB document ID |
| `originAirport` | String | IATA origin code |
| `destinationAirport` | String | IATA destination code |
| `departDate` | LocalDate | Departure date |
| `returnDate` | LocalDate | Return date (null = one-way) |
| `targetPrice` | Decimal128 | Alert threshold |
| `bestPriceSeen` | Decimal128 | Lowest fare recorded to date |
| `bestPriceAirline` | String | Airline for best price |
| `lastCheckedAt` | Date | Last check timestamp (UTC) |
| `notifyEmail` | String | Notification recipient |
| `active` | Boolean | Whether this watch is being checked |
| `checkCron` | String | Per-watch cron override (optional) |

### `price_observations`

| Field | Type | Description |
|---|---|---|
| `_id` | ObjectId | MongoDB document ID |
| `watchId` | String | FK → `flight_watches._id` |
| `price` | Decimal128 | Price observed |
| `airline` | String | Airline name |
| `rawSummary` | String | AI-generated itinerary description |
| `observedAt` | Date | Observation timestamp (UTC) |

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.4.1 |
| AI Model | Gemini 2.5 Flash (Google AI Studio API) |
| AI Framework | Spring AI 1.0.0 |
| Flight Data | google-flights-mcp (MCP STDIO, Node.js) |
| Database | MongoDB Atlas 5.x (Spring Data MongoDB) |
| Email | Spring Mail (Gmail SMTP / Google Workspace) |
| Container | Docker — Eclipse Temurin 21 JRE + Node.js 22 LTS |
| Orchestration | GKE Autopilot (Google Kubernetes Engine) |
| CI/CD | Google Cloud Build (`cloudbuild.yaml`) |
| Registry | Google Artifact Registry |

---

## Configuration

### Environment Variables

| Variable | Required | Description |
|---|---|---|
| `GOOGLE_AI_API_KEY` | yes | Free API key from [aistudio.google.com/apikey](https://aistudio.google.com/apikey) |
| `MONGODB_URI` | yes | Atlas SRV connection string |
| `MONGODB_DATABASE` | no | Database name (default: `flightagent`) |
| `SMTP_USERNAME` | yes | Gmail / Workspace sender address |
| `SMTP_APP_PASSWORD` | yes | Gmail App Password (not account password) |
| `FLIGHTAGENT_CHECK_CRON` | no | Global schedule (default: `0 0 */6 * * *`) |

### Cron Schedule Reference

| Cron | Frequency |
|---|---|
| `0 0 */6 * * *` | Every 6 hours (default) |
| `0 0 */2 * * *` | Every 2 hours |
| `0 0 8,20 * * *` | 8am and 8pm daily |
| `0 0 0 * * *` | Once daily at midnight |

---

## Local Development

### Prerequisites

- Java 21 (`java -version`)
- Maven 3.9+ (`mvn -version`)
- Node.js system install (`node -version`)
- `google-flights-mcp` installed via system npm
- Google AI Studio API key (free)

### Run

```bash
GOOGLE_AI_API_KEY=your_key_here \
MONGODB_URI="mongodb+srv://user:pass@cluster.mongodb.net/?retryWrites=true&w=majority" \
mvn spring-boot:run
```

### Smoke Test

```bash
# Health
curl http://localhost:8080/actuator/health

# Create watch
curl -s -X POST http://localhost:8080/api/watches \
  -H "Content-Type: application/json" \
  -d '{"originAirport":"PHL","destinationAirport":"HYD","departDate":"2026-11-10","returnDate":"2026-12-01","targetPrice":900,"notifyEmail":"sarab@polakams.com"}' \
  | python3 -m json.tool

# Immediate check (use id from above response)
curl -s -X POST http://localhost:8080/api/watches/WATCH_ID/check-now | python3 -m json.tool

# Price history
curl -s http://localhost:8080/api/watches/WATCH_ID/history | python3 -m json.tool
```

---

## GKE Deployment

### Quick Start

```bash
# 1. Build and push image
gcloud auth configure-docker us-central1-docker.pkg.dev
docker build -t us-central1-docker.pkg.dev/polakamsllc/flight-agent/flight-price-agent:v1 .
docker push us-central1-docker.pkg.dev/polakamsllc/flight-agent/flight-price-agent:v1

# 2. Apply manifests
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/serviceaccount.yaml
kubectl apply -f k8s/configmap.yaml      # update GCP_PROJECT_ID first

# 3. Create secrets
kubectl create secret generic flight-agent-secrets \
  --namespace flight-agent \
  --from-literal=GOOGLE_AI_API_KEY="your_key" \
  --from-literal=MONGODB_URI="mongodb+srv://..." \
  --from-literal=SMTP_APP_PASSWORD="your_app_password" \
  --from-literal=SMTP_USERNAME="sarab@polakams.com"

# 4. Deploy
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml
kubectl rollout status deployment/flight-price-agent -n flight-agent
```

### Portal Integration

**Same cluster (internal):**
```
http://flight-price-agent.flight-agent.svc.cluster.local/api/watches
```

**External HTTPS** — deploy `k8s/ingress.yaml` after reserving a static IP and creating a DNS A record for `flight-agent.polakams.com`.

---

## Notification Email

```
Subject: Cheaper fare found: PHL -> HYD at USD 742.50

Found a cheaper fare for your watched route.

Route: PHL -> HYD
Depart: 2026-11-10 / Return: 2026-12-01
Price: USD 742.50 (Air India, 1 stop(s))
Summary: PHL → HYD via DEL, ~18h total. Air India AI-119.

Booking link: https://www.google.com/flights/...

This is informational only - nothing has been booked or reserved.
```

---

## Key Design Decisions

| Decision | Rationale |
|---|---|
| **No auto-booking** | Purchasing flights is high-stakes and irreversible. The agent surfaces options; humans buy. |
| **replicas: 1** | `@Scheduled` cron runs in-process. Two replicas = double notifications. Add ShedLock before scaling. |
| **MongoDB over PostgreSQL** | Reuses the existing Atlas cluster from the Polakams order-service. Zero new DB infrastructure. |
| **Google AI Studio over Vertex AI** | API-key based, no GCP billing dependency, free tier sufficient for search queries. |
| **MCP STDIO** | `google-flights-mcp` subprocess has zero network latency, requires no external API key, and scrapes Google Flights directly with 12 specialized tools. |
| **Spring AI ChatClient** | Handles Gemini ↔ MCP tool-call round-trips automatically. `FlightQuote` is extracted via JSON schema — no custom parsing needed. |
