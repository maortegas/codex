# High-Value Cargo Order Taker — MVP Blueprint

## Backlog Overview

### Epic A — Access & Authentication (Web + WhatsApp)
- **US-01 — Web login with MFA and access control**  
  Value: Protect client accounts and orders by enforcing MFA and RBAC.  
  ```gherkin
  Scenario: Valid sign-in with MFA
    Given I have an active "client" user
    And I enter valid username/password
    When I confirm the second factor (OTP or app)
    Then I access the dashboard with my role and permissions

  Scenario: Failed attempts lockout
    Given I perform 5 failed attempts within 10 minutes
    When I try again
    Then my account is locked for 15 minutes
    And an email notification is sent
  ```

- **US-02 — WhatsApp number verification (secure session link)**  
  Value: Secure onboarding for WhatsApp channel via OTP verification and anti-replay controls.  
  ```gherkin
  Scenario: Verification with OTP
    Given I provide my +56XXXXXXXX number
    When I receive a 6-digit code via WhatsApp/SMS
    And I confirm it within ≤ 5 minutes
    Then my number is verified and linked to my account

  Scenario: Anti-replay and signatures
    Given the webhook receives a POST from Meta
    When X-Hub-Signature-256 is validated against the App Secret
    Then the event is processed
    And if validation fails, respond 403 and log the incident
  ```
  Notes: verify_token during webhook registration; HMAC SHA-256 for each webhook.

### Epic B — Order Capture (High Value)
- **US-03 — Create order (WhatsApp)**  
  Value: Allow verified clients to request secure transport through conversational flow.  
  ```gherkin
  Scenario: Guided minimal capture
    Given my number is verified
    When I send "NEW ORDER"
    Then the bot asks for origin, destination, datetime window, cargo type, declared value, weight/volume, security requirements
    And it validates required fields and formats
    And it creates a draft order with ID and status "Pending quotation"
  ```

- **US-04 — Create order (Responsive Web)**  
  Value: Enable clients to submit structured orders with attachments via responsive UI.  
  ```gherkin
  Scenario: Validated form with attachments
    Given I am authenticated
    When I complete the form and attach supporting documents (PDF/JPG)
    Then the system validates size/extension
    And saves the order as "Pending quotation"
  ```

- **US-05 — Risk validations by declared value**  
  Value: Enforce high-value mitigation rules to trigger security measures.  
  ```gherkin
  Scenario: High-value threshold
    Given an order with declared value > threshold (configurable)
    When I save the order
    Then escort/extra insurance is required
    And the order is set to "Security review"
  ```

### Epic C — Quotation
- **US-06 — Quote order**  
  Value: Provide accurate tariff calculations with surcharges and thresholds.  
  ```gherkin
  Scenario: Standard calculation
    Given an order "Pending quotation"
    When I run the calculation with tables and surcharges (tolls, nighttime, insurance)
    Then a quotation is generated with currency, tax and validity
    And the client receives a summary via web/WhatsApp with a CTA "Accept"

  Scenario: Rounding rules and minimum
    Given the total < minimum fare
    When I save the quotation
    Then the minimum fare is applied and shown in the details
  ```

- **US-07 — Client acceptance/rejection of quotation**  
  Value: Allow clients to accept or reject quotations via preferred channel.  
  ```gherkin
  Scenario: Acceptance within validity
    Given a valid quotation
    When I send "ACCEPT" or click the web button
    Then the order changes to "Confirmed"
    And a service order is created

  Scenario: Expired quotation
    Given an expired quotation
    When I try to accept it
    Then the system informs expiration
    And offers to requote
  ```

### Epic D — Route Generation & Scheduling
- **US-08 — Generate optimal route with constraints**  
  Value: Create compliant routes respecting time windows and risk zones.  
  ```gherkin
  Scenario: Route with windows
    Given a confirmed order with a date/time
    When I generate the route
    Then distance and ETA are calculated
    And time windows and blocked risk zones are respected
    And the route is linked to the service order
  ```

- **US-09 — Assign vehicle and driver**  
  Value: Ensure certified driver/vehicle allocation with proactive client notification.  
  ```gherkin
  Scenario: Valid assignment
    Given the route is generated
    And a driver has valid certifications
    When I assign vehicle and driver
    Then status becomes "Scheduled"
    And the client is notified with initial ETA
  ```

### Epic E — Execution, Tracking & Proof of Delivery
- **US-10 — Tracking and milestones**  
  Value: Offer real-time visibility across channels for key logistics events.  
  ```gherkin
  Scenario: Timeline
    Given the order is "In transit"
    When events are received (departure, checkpoint arrival, delivery)
    Then the timeline updates with timestamp and location
    And I can query via web/WhatsApp "STATUS <ID>"
  ```

- **US-11 — Proof of Delivery (POD)**  
  Value: Capture POD evidence to close orders and support billing.  
  ```gherkin
  Scenario: Complete POD
    Given status is "Out for delivery"
    When the driver attaches signature/photo and location
    Then the order becomes "Delivered"
    And a downloadable receipt is generated for the client
  ```

### Epic F — Collections & Closeout
- **US-12 — Issue charge document**  
  Value: Generate invoices/receipts and deliver them promptly to clients.  
  ```gherkin
  Scenario: Generation and sending
    Given the order is "Delivered"
    When I generate the document
    Then it is sent to the client via the chosen channel
    And is available in the portal
  ```

- **US-13 — Payment confirmation and reconciliation**  
  Value: Track payments and close orders once settled.  
  ```gherkin
  Scenario: Confirmed payment
    Given the charge document is "Pending payment"
    When I register the payment with evidence/PSP callback
    Then status moves to "Paid"
    And the order is archived with all attachments
  ```

### Epic G — Operations Panel & Audit
- **US-14 — Order taker board**  
  Value: Provide operational visibility by state and priority.  
  ```gherkin
  Scenario: State pipeline board
    Given there are orders in multiple states
    When I open the board
    Then I see counts and filters by client, date, risk, value
  ```

- **US-15 — Audit & traceability**  
  Value: Maintain immutable logs for compliance and investigations.  
  ```gherkin
  Scenario: Minimum audit record
    Given a critical event occurs
    When it is persisted in the log
    Then it stores actor, role, IP/UA, timestamp, affected entity and payload hash
    And the log is immutable (WORM) and queryable by date/range
  ```

## Integration & Automation Design (n8n + APIs)

### High-Level Flow Diagram
```
Client/Operator ---> Web App -----> Backend REST API -----> PostgreSQL
        |                             |  ^                      |
        |                             |  |                      v
        |                             |  +--> n8n Orchestrator -> External APIs (Routing, PSP)
        v
WhatsApp Business Cloud API --> Webhook Gateway --> Signature Validation --> n8n Flows
```

### Core Automations (Node Lists)

1. **WhatsApp Inbound Verification & Message Handling**
   - Webhook (HTTP Trigger)
   - Code (Validate verify_token & HMAC X-Hub-Signature-256)
   - IF (validation failure → Respond 403 & Emit Alert)
   - Set (extract sender, message, timestamp, wa_message_id)
   - Function (derive idempotency key channel+sender+timestampWindow)
   - PostgreSQL (upsert verified contact / message log)
   - Switch (message type: NEW ORDER, STATUS, ACCEPT, etc.)
   - HTTP Request (invoke backend API for action)
   - WhatsApp Cloud API (send template response)
   - Audit Log (custom function to append WORM store)

2. **Order Creation (WhatsApp to Backend)**
   - Webhook Trigger (from inbound flow)
   - Code (normalize payload, validate required fields)
   - HTTP Request (POST `/api/v1/orders` with idempotency key header)
   - IF (response.status >=400 → Notify operator queue)
   - WhatsApp Template Send (order draft confirmation)
   - Audit Log Append

3. **Quotation Flow**
   - Scheduler (poll orders `PENDING_QUOTATION`)
   - HTTP Request (GET pricing inputs / distance API)
   - Function (tariff calculation, rounding rules)
   - PostgreSQL (insert quotation record)
  - HTTP Request (PATCH order status)
   - WhatsApp Template (send quotation summary)
   - Email Send (web notification with CTA)
   - Audit Log Append

4. **Route Generation & Assignment**
   - Webhook (triggered by order status `CONFIRMED`)
   - HTTP Request (Route optimization API with constraints)
   - Function (validate windows, blocked zones)
   - PostgreSQL (store route)
   - HTTP Request (assign driver/vehicle via internal API)
   - WhatsApp Template (initial ETA)
   - Audit Log Append

5. **Tracking & POD**
   - Event Webhook (telematics provider)
   - Code (validate signature/idempotency)
   - IF (duplicate → discard)
   - PostgreSQL (insert milestone)
   - HTTP Request (update order status)
   - WhatsApp Template (status update)
   - Audit Log Append
   - For POD: Mobile App Upload → Backend API → n8n file store → Notify collector

6. **Billing & Reconciliation**
   - Trigger (order status `DELIVERED`)
   - Function (compose invoice payload)
   - HTTP Request (ERP/PSP integration)
   - PostgreSQL (record invoice)
   - WhatsApp/Email Template (send document)
   - Webhook (PSP confirmation)
   - Code (verify signature, reconcile amount)
   - HTTP Request (update order to `PAID`)
   - Audit Log Append

### Error Handling & Observability
- Use structured error objects `{ code, message, retryable, correlationId }`.
- Emit metrics (`flow_success_total`, `flow_failure_total`, latency histograms).
- Alert thresholds: >3 consecutive failures per flow or signature validation failures.
- Dead-letter queue for unprocessable events (stored with payload hash and remediation notes).

## Security Implementation Notes (OWASP Top 10 Mapping)

| OWASP Top 10 | Mitigation | Applied Flows |
| --- | --- | --- |
| A01 Broken Access Control | Spring Security RBAC/ABAC, row-level policies in PostgreSQL, resource-level checks per order | Web login (US-01), Web order creation (US-04), Tracking (US-10) |
| A02 Cryptographic Failures | Enforce TLS 1.2+, HSTS, AES-256 at rest via PostgreSQL TDE/KMS, secrets in HashiCorp Vault with rotation | All HTTP(S) channels, WhatsApp webhook secrets, document storage |
| A03 Injection | Use Spring Data parameter binding, validation with Hibernate Validator, frontend sanitization, WAF blocking patterns | Order creation, quotation inputs, route constraints |
| A04 Insecure Design | STRIDE threat modeling per epic, security acceptance criteria in DoD, abuse-case tests | All epics during grooming and sprint reviews |
| A05 Security Misconfiguration | Infrastructure as Code with hardened baselines, CSP/CSRF headers, disable directory listing, container non-root user | Web app deployment, API gateway |
| A07 Identification & Authentication Failures | MFA, short-lived JWTs, refresh token rotation, password policy (length, complexity), account lockout | US-01 login, WhatsApp verification US-02 |
| A08 Software & Data Integrity Failures | Signed container images, checksum verification, SCA tools (OWASP Dependency-Check, Dependabot) | CI/CD pipeline, dependencies for backend/frontend |
| A10 SSRF | HTTP client egress allow-lists, metadata service firewall, route generation service uses proxy with restricted hosts | Route optimization API integration |

Additional controls: rate limiting (per IP/channel), anti-replay using idempotency keys, CSRF tokens for web forms, audit log with payload hash and immutability (WORM storage).

## Non-Functional Requirements (NFRs)
- **Availability:** 99.5% during business hours (07:00–22:00 CLT); deploy blue/green with automatic failover; queued retries for transient WhatsApp/API failures.
- **Performance:** P95 REST API latency ≤ 2s; quoting/route automation end-to-end ≤ 5s P95; WhatsApp response ≤ 3s.
- **Scalability:** Horizontal scale via Kubernetes HPA (CPU 60%, latency triggers) for backend and n8n workers.
- **Observability:** OpenTelemetry traces, Prometheus metrics, structured logs with correlation IDs, centralized dashboards (Grafana/ELK).
- **Auditability:** Immutable WORM log store with 1-year retention, searchable by actor and order ID; alerts on unauthorized access attempts.
- **Data Retention:** Operational data (orders, quotations, routes) retained 5 years; POD evidence and logs retained ≥ 1 year; WhatsApp messages stored 6 months then anonymized.

## Definition of Ready (DoR)
- Story includes actor, value, scope boundaries.
- Gherkin scenarios reviewed by business & tech stakeholders.
- Field/data lists and edge cases documented (duplicates, out-of-range, PSP errors).
- WhatsApp templates drafted and mapped; n8n routing skeleton defined.

## Definition of Done (DoD)
- All Gherkin scenarios automated and passing in QA (unit/integration/e2e).
- Security validations executed: webhook signature tests, rate-limit checks, secure headers, CSRF coverage, IDOR tests.
- Telemetry (metrics, logs, traces) verified in staging dashboard.
- Demo recorded covering web + WhatsApp sandbox flows; documentation updated.

## MVP Roadmap

| Sprint | Focus | Milestones |
| --- | --- | --- |
| 1 | Access/MFA + WhatsApp verification + order capture | MFA login, WhatsApp OTP flow, basic order API + web form, audit logging skeleton |
| 2 | Quotation + acceptance + high-value rules | Tariff engine MVP, acceptance endpoints, notification templates, risk threshold automation |
| 3 | Routing + assignment + tracking + POD | Route optimization integration, driver assignment UI, tracking events pipeline, POD capture & receipt |
| 4 | Collections + audit + OWASP hardening | Billing integration, payment reconciliation, operations board, security hardening + pen-test fixes |
| 5 (buffer) | Stabilization & launch readiness | Performance tuning, failover drills, training, go-live checklist |

## Test Plan Outline

| Story | Test Types | Scenario Coverage |
| --- | --- | --- |
| US-01 | Unit (auth service), Integration (MFA provider), E2E (login flow) | Happy path, lockout, invalid OTP |
| US-02 | Unit (signature validation), Integration (Meta webhook), E2E (number verification) | Happy path, expired OTP, invalid signature |
| US-03/US-04 | Unit (validators), Integration (order API), E2E (WhatsApp + web form) | Happy path, missing required fields, invalid formats |
| US-05 | Unit (rule engine), Integration (order save), E2E (high value order) | Threshold boundary, configuration change |
| US-06/US-07 | Unit (pricing calc), Integration (notification), E2E (quote accept/reject) | Minimum fare, expired quotation, duplicate acceptance |
| US-08/US-09 | Integration (routing API), E2E (schedule flow) | Time window conflicts, driver cert expired, blocked zone |
| US-10 | Integration (telematics events), E2E (status query) | Event order mismatch, delayed event |
| US-11 | Integration (POD upload), E2E (receipt download) | Missing signature, GPS mismatch |
| US-12/US-13 | Unit (invoice generator), Integration (PSP callback), E2E (payment) | Partial payment, duplicate callback |
| US-14/US-15 | Unit (board filters), Integration (audit store), E2E (audit query) | Large dataset pagination, tamper attempt |

Test environments: Dev (mock integrations), QA (sandbox APIs), Pre-prod (production-like). Regression suite triggered nightly.

## Data Contracts (JSON Schemas)

### Order
```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "Order",
  "type": "object",
  "required": ["id", "clientId", "origin", "destination", "pickupWindow", "cargo", "declaredValue", "status"],
  "properties": {
    "id": { "type": "string", "format": "uuid" },
    "clientId": { "type": "string", "format": "uuid" },
    "origin": { "type": "string", "minLength": 1 },
    "destination": { "type": "string", "minLength": 1 },
    "pickupWindow": {
      "type": "object",
      "required": ["start", "end"],
      "properties": {
        "start": { "type": "string", "format": "date-time" },
        "end": { "type": "string", "format": "date-time" }
      }
    },
    "cargo": {
      "type": "object",
      "required": ["type", "weight", "volume"],
      "properties": {
        "type": { "type": "string" },
        "weight": { "type": "number", "minimum": 0 },
        "volume": { "type": "number", "minimum": 0 }
      }
    },
    "declaredValue": { "type": "number", "minimum": 0.01 },
    "securityRequirements": { "type": "string" },
    "attachments": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["id", "name", "url"],
        "properties": {
          "id": { "type": "string", "format": "uuid" },
          "name": { "type": "string" },
          "url": { "type": "string", "format": "uri" }
        }
      }
    },
    "status": {
      "type": "string",
      "enum": [
        "PENDING_QUOTATION",
        "SECURITY_REVIEW",
        "CONFIRMED",
        "SCHEDULED",
        "IN_TRANSIT",
        "OUT_FOR_DELIVERY",
        "DELIVERED",
        "ARCHIVED"
      ]
    }
  }
}
```
Sample payload:
```json
{
  "id": "5e43d8ab-4c6d-4be3-9b6d-9cc997a19c0b",
  "clientId": "ad9d0de4-7dd7-4a26-bb96-8e1f759f7e6a",
  "origin": "Santiago, CL",
  "destination": "Valparaíso, CL",
  "pickupWindow": {
    "start": "2024-05-25T09:00:00Z",
    "end": "2024-05-25T11:00:00Z"
  },
  "cargo": {
    "type": "Electronics",
    "weight": 1200,
    "volume": 8
  },
  "declaredValue": 250000,
  "securityRequirements": "Armed escort required",
  "attachments": [],
  "status": "PENDING_QUOTATION"
}
```

### Quote
```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "Quote",
  "type": "object",
  "required": ["id", "orderId", "currency", "amount", "validUntil", "breakdown", "status"],
  "properties": {
    "id": { "type": "string", "format": "uuid" },
    "orderId": { "type": "string", "format": "uuid" },
    "currency": { "type": "string", "pattern": "^[A-Z]{3}$" },
    "amount": { "type": "number", "minimum": 0 },
    "tax": { "type": "number", "minimum": 0 },
    "minimumFareApplied": { "type": "boolean" },
    "validUntil": { "type": "string", "format": "date-time" },
    "breakdown": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["concept", "value"],
        "properties": {
          "concept": { "type": "string" },
          "value": { "type": "number" }
        }
      }
    },
    "status": { "type": "string", "enum": ["PENDING", "ACCEPTED", "REJECTED", "EXPIRED"] }
  }
}
```
Sample payload:
```json
{
  "id": "57c7ff5d-91cd-4efc-a072-4d118276a4c5",
  "orderId": "5e43d8ab-4c6d-4be3-9b6d-9cc997a19c0b",
  "currency": "USD",
  "amount": 1850,
  "tax": 351.5,
  "minimumFareApplied": false,
  "validUntil": "2024-05-27T23:59:00Z",
  "breakdown": [
    { "concept": "Base distance", "value": 1200 },
    { "concept": "Nighttime surcharge", "value": 300 },
    { "concept": "Insurance", "value": 350 }
  ],
  "status": "PENDING"
}
```

### Route & Assignment
```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "RouteAssignment",
  "type": "object",
  "required": ["id", "orderId", "eta", "distanceKm", "driver", "vehicle", "checkpoints"],
  "properties": {
    "id": { "type": "string", "format": "uuid" },
    "orderId": { "type": "string", "format": "uuid" },
    "eta": { "type": "string", "format": "date-time" },
    "distanceKm": { "type": "number", "minimum": 0 },
    "riskZonesBypassed": { "type": "boolean" },
    "driver": {
      "type": "object",
      "required": ["id", "name", "certificationsValidUntil"],
      "properties": {
        "id": { "type": "string", "format": "uuid" },
        "name": { "type": "string" },
        "certificationsValidUntil": { "type": "string", "format": "date" }
      }
    },
    "vehicle": {
      "type": "object",
      "required": ["id", "plate", "capacity"],
      "properties": {
        "id": { "type": "string", "format": "uuid" },
        "plate": { "type": "string" },
        "capacity": { "type": "number", "minimum": 0 }
      }
    },
    "checkpoints": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["sequence", "location", "window"],
        "properties": {
          "sequence": { "type": "integer", "minimum": 1 },
          "location": { "type": "string" },
          "window": {
            "type": "object",
            "required": ["start", "end"],
            "properties": {
              "start": { "type": "string", "format": "date-time" },
              "end": { "type": "string", "format": "date-time" }
            }
          }
        }
      }
    }
  }
}
```
Sample payload:
```json
{
  "id": "4e2d66a5-a19c-4f17-8f6a-72abf97b0c9e",
  "orderId": "5e43d8ab-4c6d-4be3-9b6d-9cc997a19c0b",
  "eta": "2024-05-25T17:30:00Z",
  "distanceKm": 120,
  "riskZonesBypassed": true,
  "driver": {
    "id": "fe8b9db6-4441-4af3-b301-0f3b70d7a9cf",
    "name": "Carlos Ruiz",
    "certificationsValidUntil": "2025-02-10"
  },
  "vehicle": {
    "id": "c0e982aa-3b0e-4a16-b75c-3eb884bb1cec",
    "plate": "CL-AB12",
    "capacity": 2000
  },
  "checkpoints": [
    {
      "sequence": 1,
      "location": "Santiago Warehouse",
      "window": {
        "start": "2024-05-25T09:00:00Z",
        "end": "2024-05-25T09:30:00Z"
      }
    },
    {
      "sequence": 2,
      "location": "Route 68 Toll",
      "window": {
        "start": "2024-05-25T12:00:00Z",
        "end": "2024-05-25T12:30:00Z"
      }
    }
  ]
}
```

### Proof of Delivery (POD)
```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "ProofOfDelivery",
  "type": "object",
  "required": ["id", "orderId", "capturedAt", "capturedBy", "geo", "evidence"],
  "properties": {
    "id": { "type": "string", "format": "uuid" },
    "orderId": { "type": "string", "format": "uuid" },
    "capturedAt": { "type": "string", "format": "date-time" },
    "capturedBy": { "type": "string" },
    "geo": {
      "type": "object",
      "required": ["lat", "lng"],
      "properties": {
        "lat": { "type": "number", "minimum": -90, "maximum": 90 },
        "lng": { "type": "number", "minimum": -180, "maximum": 180 }
      }
    },
    "signature": { "type": "string", "contentEncoding": "base64" },
    "evidence": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["type", "url"],
        "properties": {
          "type": { "type": "string", "enum": ["PHOTO", "DOCUMENT"] },
          "url": { "type": "string", "format": "uri" }
        }
      }
    }
  }
}
```
Sample payload:
```json
{
  "id": "f1da7f17-1ad9-4abf-9d6a-020e9b30af8b",
  "orderId": "5e43d8ab-4c6d-4be3-9b6d-9cc997a19c0b",
  "capturedAt": "2024-05-25T17:15:00Z",
  "capturedBy": "driver:fe8b9db6-4441-4af3-b301-0f3b70d7a9cf",
  "geo": { "lat": -33.0472, "lng": -71.6127 },
  "signature": "base64-signature-data",
  "evidence": [
    { "type": "PHOTO", "url": "https://cdn.example.com/pod/5e43d8ab/photo1.jpg" }
  ]
}
```

### Invoice / Charge
```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "Invoice",
  "type": "object",
  "required": ["id", "orderId", "issuedAt", "currency", "total", "status"],
  "properties": {
    "id": { "type": "string", "format": "uuid" },
    "orderId": { "type": "string", "format": "uuid" },
    "issuedAt": { "type": "string", "format": "date-time" },
    "currency": { "type": "string", "pattern": "^[A-Z]{3}$" },
    "total": { "type": "number", "minimum": 0 },
    "dueDate": { "type": "string", "format": "date" },
    "status": { "type": "string", "enum": ["PENDING_PAYMENT", "PAID", "OVERDUE"] },
    "deliveryChannel": { "type": "string", "enum": ["WEB", "WHATSAPP", "EMAIL"] },
    "documents": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["type", "url"],
        "properties": {
          "type": { "type": "string", "enum": ["PDF", "XML"] },
          "url": { "type": "string", "format": "uri" }
        }
      }
    }
  }
}
```
Sample payload:
```json
{
  "id": "2fbb77b0-83c5-4dc5-8d54-cc6116449d3a",
  "orderId": "5e43d8ab-4c6d-4be3-9b6d-9cc997a19c0b",
  "issuedAt": "2024-05-26T10:00:00Z",
  "currency": "USD",
  "total": 2201.5,
  "dueDate": "2024-06-10",
  "status": "PENDING_PAYMENT",
  "deliveryChannel": "EMAIL",
  "documents": [
    { "type": "PDF", "url": "https://cdn.example.com/invoices/2fbb77b0.pdf" }
  ]
}
```

## API Contracts

### POST `/api/v1/auth/login`
- **Auth:** Basic credentials + OTP (TOTP or SMS). Returns JWT + refresh token.
- **Request:**
  ```json
  {
    "username": "client@example.com",
    "password": "string",
    "otp": "123456",
    "rememberDevice": false
  }
  ```
- **Response (200):**
  ```json
  {
    "accessToken": "jwt-token",
    "expiresIn": 900,
    "refreshToken": "refresh-token",
    "roles": ["CLIENT"]
  }
  ```
- **Errors:** `401` invalid credentials/OTP, `423` account locked.

### POST `/api/v1/whatsapp/verify`
- **Auth:** Signed webhook; backend validates signature.
- **Request:**
  ```json
  {
    "phoneNumber": "+56912345678"
  }
  ```
- **Response (202):**
  ```json
  {
    "status": "OTP_SENT"
  }
  ```

### POST `/api/v1/orders`
- **Auth:** OAuth2 JWT (scope `orders:create`) or WhatsApp session token.
- **Headers:** `Idempotency-Key`, `X-Request-ID`.
- **Request:** matches Order creation payload (subset of schema).
- **Response (201):**
  ```json
  {
    "id": "uuid",
    "status": "PENDING_QUOTATION"
  }
  ```
- **Errors:** `400` validation, `409` duplicate idempotency key, `403` unauthorized client.

### POST `/api/v1/quotes/{orderId}`
- **Auth:** Role `QUOTER`.
- **Request:**
  ```json
  {
    "distanceKm": 120,
    "baseRate": 10,
    "surcharges": [
      { "concept": "Night", "value": 300 }
    ],
    "currency": "USD",
    "validForHours": 48
  }
  ```
- **Response (201):** quote schema subset.

### POST `/api/v1/quotes/{quoteId}/accept`
- Accept or reject quotes (body `{ "action": "ACCEPT" | "REJECT" }`).
- Responses: `200` with updated order status; `410` expired.

### POST `/api/v1/routes`
- **Auth:** Role `PLANNER`.
- **Request:** route generation parameters.
- **Response:** route assignment schema.

### POST `/api/v1/pod`
- **Auth:** Driver mobile token + mutual TLS.
- **Request:** POD schema.
- **Response:** `201` with receipt URL.

### POST `/api/v1/billing/{orderId}`
- **Auth:** Role `COLLECTOR`.
- **Response:** invoice schema subset.

Error shape (standard):
```json
{
  "error": {
    "code": "ORDER_VALIDATION_FAILED",
    "message": "Declared value must be positive",
    "correlationId": "uuid",
    "details": {}
  }
}
```

## WhatsApp Template Catalog (Transactional)

| Template Name | Variables | Purpose |
| --- | --- | --- |
| `otp_verification` | `{{1}}` = OTP code, `{{2}}` = expiration minutes | Send OTP for number verification (US-02). |
| `order_draft_created` | `{{1}}` = Order ID, `{{2}}` = status | Confirm order draft creation (US-03). |
| `quote_ready` | `{{1}}` = Order ID, `{{2}}` = amount, `{{3}}` = currency, `{{4}}` = validity datetime | Notify quotation availability with CTA (US-06). |
| `quote_expired` | `{{1}}` = Order ID | Inform expiration and prompt re-quote (US-07). |
| `assignment_notice` | `{{1}}` = Order ID, `{{2}}` = ETA, `{{3}}` = driver name | Share initial ETA after scheduling (US-09). |
| `status_update` | `{{1}}` = Order ID, `{{2}}` = status label, `{{3}}` = timestamp | Provide milestone updates (US-10). |
| `pod_confirmation` | `{{1}}` = Order ID, `{{2}}` = delivery timestamp | Confirm delivery and share receipt link (US-11). |
| `invoice_ready` | `{{1}}` = Order ID, `{{2}}` = amount, `{{3}}` = due date | Send billing details (US-12). |
| `payment_received` | `{{1}}` = Order ID, `{{2}}` = payment date | Acknowledge payment and closure (US-13). |

## Assumptions
- External routing API (e.g., Here Maps) supports risk zone constraints via custom avoid polygons.
- PSP provides signed callbacks (HMAC SHA-256) and reconciliation identifiers.
- Document storage leverages S3-compatible bucket with server-side encryption and WORM policies.
