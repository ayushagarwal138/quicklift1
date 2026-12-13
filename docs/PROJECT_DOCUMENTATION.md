# Project guide

[Overview](../README.md) · [Setup](SETUP_GUIDE.md) · [Architecture](ARCHITECTURE.md) · [API](API_REFERENCE.md) · [Schema](DATABASE_DESIGN.md) · [Deployment](DEPLOYMENT.md)

## Purpose and scope

Booking a ride requires two people to agree on one trip while looking at different screens. QuickLift demonstrates how the server records that agreement, controls who can change it and sends status changes back to the browser. It is suitable for a local demonstration with fictional users.

## Functional requirements and boundaries

| Area | Implemented behavior | Boundary |
| --- | --- | --- |
| Accounts | Register as USER or DRIVER, sign in by username or email, edit name and phone, rotate refresh cookies | Google sign-in requires a configured provider. Admin accounts require provisioning. |
| Booking | Search addresses or click the map, estimate INR fare, select a matching online vehicle, request one driver | No routing, surge pricing, proximity ranking or dispatch timeout. Availability can change before acceptance. |
| Trips | Accept, decline, start, complete, cancel, view history and rate once | Decline leaves the trip open for selection. Cancellation can also occur during a started trip. |
| Communication | Persist chat and notifications, publish per-trip and per-account updates | Location messages require a publisher. The driver UI does not stream GPS. |
| Accounting | Simulate cash, card or UPI. Show completed fares and paid trip totals | Drivers supply final fare through the API. Completed fares can include unpaid trips. There are no settlements or refunds. |
| Administration | List records and delete users or driver accounts subject to constraints | No general admin create/edit interface. Deleting a driver also attempts to delete its account. Related rows can block deletion. |
| Preferences | Store theme in browser storage | Notification preferences are a temporary preview. Password change, two-factor setup and account self-deletion are unavailable. |

## Quality goals

Keep the authoritative trip in a relational database, reject invalid transitions, separate credentials from responses and recover saved data after a reload. Tests exercise selected rules. There are no published capacity, availability, latency or coverage targets. A browser session can miss live events. Refresh the relevant screen to fetch saved state.

## Directory guide

| Path | Responsibility |
| --- | --- |
| `backend/src/main/java/com/quicklift/backend` | Application entry point, filters and socket setup in config, HTTP and messaging controllers, DTOs, domain models, repositories, services and JWT utility |
| `backend/src/main/resources` | Base and profile properties, Flyway scripts in db/migration |
| `backend/src/test` | JUnit service, controller, serialization and Spring integration checks |
| `frontend/src` | main.jsx mounts App.jsx. Routes select pages, context shares session/theme/notifications/toasts, api wraps HTTP and socket settings. Components and utils hold shared views and map helpers. |
| `frontend/public` | Branding, icon files and static-host SPA rewrite |
| `backend/Dockerfile` and `docker-compose.yaml` | Packaged API and PostgreSQL. The client builds separately. |

## Next improvements

Prioritize durable event delivery, pagination, session expiry for open sockets, safe administrative account lifecycles, and automated browser and PostgreSQL checks. A real dispatch service would also need driver location consent, freshness limits and a selection policy. A real checkout would need a provider, callback verification and reconciliation.

Ayush Agarwal · [LinkedIn](https://www.linkedin.com/in/ayushagarwal5/) · [Portfolio](https://ayush-agarwal.vercel.app/)
