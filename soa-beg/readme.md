Sneaker Store - SOA Project
===========================

A sneaker shop built from Spring Boot microservices (`soa-beg`) and an Angular micro frontend app (`soa-feg`).

Architecture
------------

C4 (context, container, component) and UML (deployment, class, sequence) diagrams are in
[docs/architecture.md](../docs/architecture.md).

Tutorial: [Event Streaming for Microservices with Apache Kafka](../docs/tutorial-kafka-event-streaming.md)
([PDF](../docs/tutorial-kafka-event-streaming.pdf)).

```mermaid
flowchart LR
    subgraph Browser
      shell[app1-home shell :4203] --> store[app2-store remote :4204]
      shell --> orders[app3-orders remote :4205]
    end
    Browser -- REST + JWT / SSE --> lb[nginx load balancer :8765]
    orders -- HTTP --> faas[FaaS computeSum :5001]
    lb --> gw1[gateway-1] & gw2[gateway-2]
    gw1 & gw2 -- lb:// via Eureka --> sss[sneaker-store-service x2]
    gw1 & gw2 --> os[order-service]
    gw1 & gw2 --> ns[notification-service x2]
    sss & os --> db[(MySQL)]
    os -- order-events topic --> kafka[(Kafka)] --> es[email-service] --> mail[Mailpit SMTP]
    os -- soa.notifications fanout --> rabbit[(RabbitMQ)] --> ns
```

| Requirement | Implementation |
|---|---|
| Secured REST API, > 2 microservices | `gateway-service` (Spring Cloud Gateway + Spring Security) issues HS256 JWTs at `POST /api/auth/login` and protects every route. It routes to `sneaker-store-service`, `order-service` and `notification-service`; `email-service` works behind Kafka. The gateway passes the user on to the services in the `X-User-Name` and `X-User-Roles` headers. |
| Scalability / load balancing | `nginx` (`nginx/nginx.conf`) balances requests across 2 gateway replicas. The gateways use Eureka client-side load balancing (`lb://`) across 2 `sneaker-store-service` and 2 `notification-service` replicas. The `X-Upstream` and `X-Gateway-Instance` response headers show which replica handled a request. |
| Message broker | RabbitMQ. `order-service` publishes to the `soa.notifications` fanout exchange. Each `notification-service` replica consumes it through its own queue. |
| Event streaming | Kafka (KRaft mode). `order-service` publishes `OrderPlacedEvent` to the `order-events` topic. `email-service` (consumer group `email-service`) sends the confirmation email. |
| FaaS | Firebase Cloud Function `computeSum` (`soa-feg/cloudFunctions`) runs in the Firebase emulator. The order history page uses it to compute the total. |
| Web app with server-side notifications | Angular. Login, JWT interceptor, route guard. The `pmo-notifications` component receives Server-Sent Events from `/api/notifications/stream`. |
| Micro frontends | Webpack Module Federation: the shell loads `StoreModule` and `OrderModule` from 2 independently built and deployed apps. |
| Containers | Docker Compose: one multi-stage `Dockerfile` for all Spring modules, one for the frontends, one for the FaaS emulator. |

Access rules (gateway)
----------------------

| Path | Rule |
|---|---|
| `POST /api/auth/login` | public |
| `GET /api/store/**` | public |
| other methods on `/api/store/**` | role `ADMIN` |
| `/api/order/**` | role `USER`. `GET` returns the user's own orders; admins get all orders. |
| `/api/notifications/**` | authenticated. The token can be passed as `?access_token=` because `EventSource` can't send headers. |
| anything else | denied |

Demo users are `user` / `user123` and `admin` / `admin123`. You can override them with `DEMO_USER_PASSWORD`, `DEMO_ADMIN_PASSWORD` and `JWT_SECRET` (at least 32 bytes).

Running with Docker (everything)
--------------------------------

From the repository root (`soa-all`):

```bash
docker compose up --build
```

| URL | What |
|---|---|
| http://localhost:4203 | Web app (shell) |
| http://localhost:8765/api | API (nginx load balancer to the gateways) |
| http://localhost:8761 | Eureka |
| http://localhost:9411 | Zipkin |
| http://localhost:15672 | RabbitMQ UI (guest/guest) |
| http://localhost:8025 | Mailpit inbox (order confirmation emails) |
| http://localhost:5001/demo-soa/us-central1/computeSum | FaaS function |

To run only the backend, use `docker compose up --build` inside `soa-beg`.

Demo flow: log in as `user` and open a store. Place an order: a toast notification appears (RabbitMQ → SSE) and an email arrives in Mailpit (Kafka). Order History shows the orders and the total computed by the FaaS function. Log in as `admin` in another browser to see notifications and orders for all users.

Running locally (without Docker for the Java services)
------------------------------------------------------

1. Start MySQL (database `soa`, user `user`; set `SPRING_DATASOURCE_PASSWORD`).
2. Start the brokers and the mail server in Docker:
   `docker compose up -d rabbitmq kafka mailpit zipkin`
3. Build: `mvn clean package -DskipTests`
4. Start the jars: `discovery-service`, `sneaker-store-service`, `order-service`, `notification-service`, `email-service` and `gateway-service`, for example `java -jar order-service/target/order-service.jar`.
   In this mode the gateway listens directly on 8765, with no nginx in front.

Ports: discovery 8761, gateway 8765, order 2222, sneaker-store 3333, notification 4444.

API Endpoints (through the gateway, prefix `/api`)
--------------------------------------------------

- `POST /auth/login` returns `{ token, username, roles, expiresAt }`.
- `GET /store` lists all sneaker stores.
- `GET /store/{id}` returns one store.
- `GET /store/{id}/inventory` lists the sneakers sold by a store.
- `GET /order` lists the orders of the current user (all orders for admins).
- `POST /order` places an order and publishes the `ORDER_PLACED` event.
- `GET /notifications/stream` is the SSE stream of the notifications for the current user.

See `test.http` for ready-to-run requests.
