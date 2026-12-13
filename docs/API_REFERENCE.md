# HTTP and messaging reference

Canonical base `/api/v1`. Use JSON and `Authorization: Bearer <access-token>` for protected requests. Several controllers retain unversioned aliases. Use the versioned routes consistently because the refresh cookie is scoped to `/api/v1/auth`. See [controllers](../backend/src/main/java/com/quicklift/backend/controller) and [DTOs](../backend/src/main/java/com/quicklift/backend/dto) for serialization details.

## Accounts

| Method and path | Input and result |
| --- | --- |
| POST /auth/register | Public. username (3–50), email, password (at least 10 characters), firstName, lastName, optional phoneNumber and role. USER is the default. DRIVER also needs licenseNumber, vehicleType, vehicleModel, vehicleColor and licensePlate. Returns 201 and session. |
| POST /auth/login | Public. Send username (also accepts email) and password. Returns 200 and session. |
| POST /auth/refresh | Public route requiring refresh cookie. Rotates it and returns a session. |
| POST /auth/logout | Authenticated. Revokes supplied refresh cookie, clears it and returns 204. Existing access tokens have their own expiry. |
| GET /auth/me and /auth/validate | Current user including driverId when present, or token validity text respectively. |
| GET /auth/check-username?username= and /auth/check-email?email= | Public availability booleans. True means available. |
| GET /auth/oauth2/google/start and /auth/oauth2/google/callback | Public redirect and information. Spring handles the configured provider callback at /login/oauth2/code/google. |
| GET or PUT /users/me | Read account or update firstName, lastName and phoneNumber. /users/profile is an alias. |
| PUT /users/me/profile-picture | Send profilePictureUrl. Alias /users/profile/picture. |
| GET /users, GET or DELETE /users/{id} | Administrators only. List, look up or attempt deletion. |

A session response includes accessToken, a token alias, type, id, username, email, roles and optional driverId. The HttpOnly refresh cookie travels separately. A browser client must include credentials. Do not put tokens in URLs.

## Booking

Try this public estimate on the local server.

```sh
curl -sS http://localhost:8080/api/v1/trips/estimate \
  -H 'Content-Type: application/json' \
  -d '{"pickupLocation":"A","destination":"B","vehicleType":"SEDAN","pickupLatitude":0,"pickupLongitude":0,"destinationLatitude":0,"destinationLongitude":1}'
```

Expect approximately 111.195 km and INR 1223.14 in `distance`, `currency` and `estimatedFare`. Use the same body for booking. Latitude is bounded by ±90, longitude by ±180. Names accept up to 255 characters. Optional fields include notes (500), nonnegative tolls and paymentMethod. Vehicle names are SEDAN, SUV, LUXURY, MOTORCYCLE and VAN.

| Method and path | Contract |
| --- | --- |
| POST /trips or /trips/book | Authenticated. Create a REQUESTED trip for the current account. Returns trip JSON with id, user summary, optional driver, status, endpoints, fare, timestamps and payment state. |
| POST /trips/request-to-driver?driverId= | Create and request in one call using the booking body. |
| POST /trips/{id}/request-driver?driverId= | Owner selects an online driver of the requested type. |
| GET /trips/my-trips | Trips requested by this account. |
| GET /trips/{id} and /trips/{id}/messages | Owner, assigned driver or admin. Trip details or chronological chat. |
| POST /trips/{id}/cancel | Owner, assigned driver or admin. Completed and cancelled trips are terminal. |
| POST /trips/{id}/rating?rating=5 | Owner or admin. Optional review parameter. One rating from 1 to 5 on a completed trip. /rate also works. |
| PATCH /trips/{id}/payment-method | Owner or admin sends paymentMethod before payment on a non-cancelled trip. |
| PATCH /trips/{id}/pay | Owner or admin. Uses saved method or CASH, returns updated trip. Prefer POST /payments for retry keys. |
| GET /trips/status/{status} and /trips/driver/{driverId} | Admin trip filters. |

## Driver and administrator

| Method and path | Contract |
| --- | --- |
| GET /drivers/available | Any authenticated user. Online profiles. /drivers/online requires DRIVER. |
| POST /drivers/set-status?status=ONLINE | Driver can select ONLINE or OFFLINE outside an active trip. |
| GET /drivers/available-trips, /drivers/my-trips, /drivers/my-active-trip | Assigned requests, assigned history or active trip. No active trip can give an empty body. |
| GET /drivers/summary | Completed earnings, average rating, activeTrips, pendingRequests, historyTrips and status. |
| POST /drivers/trips/{id}/accept or /reject | Assigned driver. Accept requires online status. Reject clears the driver. |
| POST /drivers/trips/{id}/start or /complete?finalFare=100 | Assigned driver. Start an accepted trip or finish a started one with a positive fare. The /trips/{id} prefix also supports accept, start and complete. |
| GET /admin/users, /admin/drivers, /admin/trips | Admin lists. |
| DELETE /admin/drivers/{id} | Admin attempts deletion of profile and associated user in a transaction. Use disposable data only. |

## Payments and notifications

`POST /payments` takes `{"tripId":1,"method":"UPI","idempotencyKey":"trip-1-UPI"}`. The owner or admin can pay a completed unpaid trip. Methods are CASH, CARD, UPI and WALLET. The web checkout offers the first three. Amount comes from the trip. Expect 201 with payment id, tripId, amount, method, status SUCCEEDED and provider SIMULATED. Reusing the same key for the same trip and method returns that record. A conflicting reuse fails. Send no financial details.

`GET /payments/{paymentId}` and `GET /payments?tripId=` allow the owner, assigned driver or admin. `GET /notifications` lists the caller’s notifications, `GET /notifications/unread-count` returns a count, `PATCH /notifications/{id}/read` marks one and `PATCH /notifications/read-all` marks all.

## Public location and health routes

`GET /cities`, `/cities/search?query=`, `/cities/states`, `/cities/state/{state}` and `/cities/popular` query seeded records. `GET /locations/search?q=` and `/locations/reverse?lat=&lon=` proxy Nominatim. `/locations/health` only checks the controller. Outside the API prefix, use `/actuator/health` for service health. The root greeting requires authentication.

## Live events

Connect SockJS at `/ws` using an HTTP(S) URL. Supply the bearer Authorization header on STOMP CONNECT. HTTP negotiation alone does not grant messaging access.

- Subscribe to `/topic/user/{userId}/notifications` for your account or `/topic/driver/{driverId}/requests` and `/status` under the same driver prefix for your profile.
- Subscribe to `/topic/trip/{tripId}/status`, `/chat` or `/location` under that trip prefix as the rider or an assigned driver after acceptance. Riders can subscribe while waiting. A decline sends a small REJECTED event. Normal status events contain trip details.
- Send `{"message":"At the entrance"}` to `/app/chat/{tripId}`. The server derives the sender from the principal. Only the assigned driver can publish latitude and longitude to `/app/location/{tripId}`. Clients cannot send directly to broker topics.

## Errors

Common statuses include 400 for malformed or invalid requests, 401 for missing or invalid authentication, 403 for forbidden access, 404 on selected missing lookups, 409 for conflicting state or data, 429 for throttling and 500 for unexpected failures. Many errors use status, code, message, requestId and optional details. Some responses have text or no body. Check the status and X-Request-Id first. Reload state after a conflict.
