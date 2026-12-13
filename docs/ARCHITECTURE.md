# Architecture

[Project guide](PROJECT_DOCUMENTATION.md) · [Interfaces](API_REFERENCE.md) · [Persistence](DATABASE_DESIGN.md)

## Execution boundaries

```mermaid
flowchart LR
  SPA[React and React Router] -->|Axios JSON| SEC[Spring Security]
  SPA -->|SockJS and STOMP| WS[WebSocketConfig]
  SPA -->|Address queries and tiles| MAP[OpenStreetMap services]
  SEC --> MVC[HTTP controllers]
  MVC --> SVC[Services]
  MVC --> JPA[Spring Data JPA]
  MVC -->|LocationController| MAP
  WS -->|Chat and location| SVC
  SVC --> JPA
  JPA --> DB[(PostgreSQL or H2)]
  SVC --> BROKER[In-process topic broker]
  BROKER -->|Events| SPA
```

Spring Boot starts one application context. The profile selects the datasource and schema strategy. DataInitializer optionally provisions an administrator. CityDataInitializer triggers seeding when the application is ready and the city table is empty. Wait for seeding before relying on city results.

The React entry mounts BrowserRouter in StrictMode. App combines providers with route definitions. ProtectedRoute waits for session loading and checks role names. The server enforces access independently. Local component state owns forms, loading flags and lists. Axios holds the current access token in memory. Theme and the remembered-session flag use local storage.

## Booking and delivery

```mermaid
sequenceDiagram
  participant R as Rider
  participant A as Spring API
  participant D as Database
  participant B as STOMP broker
  participant V as Driver
  V->>A: Set ONLINE
  R->>A: Estimate coordinates
  A-->>R: Distance and INR estimate
  R->>A: POST trips
  A->>D: Save REQUESTED
  R->>A: Request driver by ID
  A->>D: Attach driver
  A->>B: Driver request
  B-->>V: Refresh pending list
  alt Accept
    V->>A: Accept assigned request
    A->>D: ACCEPTED and BUSY
    A->>B: Trip status
    B-->>R: Open confirmation
    V->>A: Start, then complete with fare
    A->>D: COMPLETED and ONLINE
    R->>A: Pay with a method and retry key
    A->>D: Simulated payment and paid flag
  else Decline
    V->>A: Reject request
    A->>D: Clear driver
    A->>B: REJECTED event
    B-->>R: Choose again
  end
```

`BookRide.jsx` uses the estimate endpoint and submits the same points for booking. `FareService` applies the Haversine formula with a 6,371 km radius, multiplies kilometers by INR 11, adds optional tolls and rounds half up to two decimal places. It does not compute a road route. The driver UI submits the saved fare on completion. The API also accepts another positive final fare.

`SelectDriver.jsx` filters online profiles by requested vehicle type. `TripService` checks the selection, state and availability again. Stored notifications are distinct from temporary broker messages. Chat history loads over HTTP. Messages sent to the application destination are authorized and saved before broadcast. Location updates are transient.

## State and consistency

```mermaid
stateDiagram-v2
  [*] --> REQUESTED
  REQUESTED --> REQUESTED: Select or decline
  REQUESTED --> ACCEPTED: Assigned online driver
  ACCEPTED --> STARTED
  STARTED --> COMPLETED: Positive fare
  REQUESTED --> CANCELLED
  ACCEPTED --> CANCELLED
  STARTED --> CANCELLED
  COMPLETED --> [*]
  CANCELLED --> [*]
```

Payment and rating are attributes of completed trips. They are independent of each other. A driver becomes busy at acceptance and returns online after completion or cancellation of an active trip. Multiple pending requests may exist for the same driver.

`TripRepository.findByIdForUpdate` uses optimistic locking. Version mismatches can surface at flush or commit. Service methods publish some events inside transactions, so a client may receive an event before a refresh can read the change. HTTP reads recover durable state. A transactional outbox and a shared broker would improve reliability across instances. Neither is part of this build.

## Design trade-offs

A single deployable keeps database transactions local. Controllers also access repositories directly, so policy checks span more than one layer. The in-process broker and rate counters simplify local setup but do not coordinate replicas. Hibernate entity graphs and unpaginated list endpoints can make large histories expensive. Profile those queries and payloads before introducing caches or splitting services.
