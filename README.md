# QuickLift

QuickLift is a full-stack ride-booking demo. A rider chooses pickup and destination points, gets a distance-based fare and requests an online driver. The driver can accept or decline. Both sides can follow trip updates and exchange messages.

**React 18 · Java 21 · Spring Boot 3.5 · PostgreSQL · STOMP over SockJS**

[Run locally](docs/SETUP_GUIDE.md) · [Project guide](docs/PROJECT_DOCUMENTATION.md) · [Architecture](docs/ARCHITECTURE.md) · [API](docs/API_REFERENCE.md) · [Database](docs/DATABASE_DESIGN.md) · [Deployment](docs/DEPLOYMENT.md)

## What you can try

| Role | Workflow |
| --- | --- |
| Rider | Select points on a Leaflet map, choose a vehicle and driver, follow status, chat, simulate a payment and rate a completed ride. |
| Driver | Change availability, respond to requests, start and complete trips, review history and completed fares. |
| Administrator | Inspect users, drivers and trips, review monthly trip counts and perform supported deletions. |

The server runs as one application. HTTP handles booking and driver selection. WebSocket messages deliver updates to subscribed clients. There is no automatic nearest-driver dispatch, continuous driver GPS feed or payment gateway. Use fictional data.

## Run locally

Use JDK 21 and Node.js 22.12+ or 24. Open two terminals from the repository root.

```sh
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

```sh
cd frontend
npm ci
npm run dev
```

Open [localhost:5173](http://localhost:5173). The dev profile uses an in-memory H2 database that resets on shutdown. For persistent data see [PostgreSQL and Compose](docs/DEPLOYMENT.md).

Use separate browser profiles for the rider and driver. Register a driver with a sedan, switch online, then request that sedan from the rider account. Open **Requests** as the driver to accept. Complete the ride to unlock simulated checkout.

## Screenshots

These original screenshots show an earlier interface. The admin chart, sample figures, marketing copy and login labels may differ from the current build. They do not establish usage or revenue.

| Rider dashboard | Driver dashboard |
| --- | --- |
| [![Rider dashboard](docs/screenshots/rider.png)](https://drive.google.com/uc?export=view&id=1yAJ0IuMcAEmGRL5y0ZHHOu3ZmH4eALgO) | [![Driver dashboard](docs/screenshots/driver.png)](https://drive.google.com/uc?export=view&id=1wCDWZfk6run2-zwvVsA8-ojyg2BjdlB-) |
| **Login** | **Admin dashboard** |
| [![Login form](docs/screenshots/login.png)](https://drive.google.com/uc?export=view&id=11ZcSpMvH357F3ug8xxNfZsIVB3irLpg-) | [![Admin dashboard](docs/screenshots/admin.png)](https://drive.google.com/uc?export=view&id=1FOajuEZgbQ9YSltB4jivtK_Sp0JT0T2S) |

## Verify a change

Run `./mvnw clean package` in `backend`. Run `npm ci`, `npm run lint` and `npm run build` in `frontend`. See the [verification checklist](docs/SETUP_GUIDE.md#verification) for browser and API checks.

## Author

Ayush Agarwal · [LinkedIn](https://www.linkedin.com/in/ayushagarwal5/) · [Portfolio](https://ayush-agarwal.vercel.app/)
