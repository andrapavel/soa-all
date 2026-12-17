Sneaker Store - Architecture (C4 + UML)
========================================

The diagrams use [Mermaid](https://mermaid.js.org/), so GitHub and VS Code render them directly.

The C4 diagrams use the standard C4 notation, drawn as Mermaid flowcharts:

| Element | Look |
|---|---|
| Person | dark blue |
| Software system / container (inside the system) | blue |
| Component | light blue |
| External system | grey |
| Boundary (system or container) | dashed box |

Arrow labels give the purpose and, in brackets, the protocol.

1. [C4 Level 1 - System Context](#1-c4-level-1---system-context)
2. [C4 Level 2 - Containers](#2-c4-level-2---containers)
3. [C4 Level 3 - Components](#3-c4-level-3---components)
4. [UML Deployment diagram (Docker Compose)](#4-uml-deployment-diagram-docker-compose)
5. [UML Class diagram (domain model)](#5-uml-class-diagram-domain-model)
6. [UML Sequence diagrams](#6-uml-sequence-diagrams)

---

1. C4 Level 1 - System Context
------------------------------

Customers browse sneaker stores and place orders. Administrators see every order and every notification.
The system calls two external systems: a FaaS platform (Firebase Cloud Functions) and an SMTP server.

```mermaid
flowchart TB
  customer["<b>Customer</b><br/>[Person]<br/>Browses stores, places orders,<br/>sees own orders and live notifications"]
  admin["<b>Administrator</b><br/>[Person]<br/>Sees all orders and<br/>live notifications for all users"]
  system["<b>Sneaker Store System</b><br/>[Software System]<br/>Micro frontend web app and<br/>secured microservice backend"]
  faas["<b>Firebase Cloud Functions</b><br/>[External System: FaaS]<br/>Runs the computeSum function"]
  smtp["<b>Email server</b><br/>[External System: SMTP]<br/>Mailpit in the demo"]

  customer -->|"Uses<br/>[HTTP]"| system
  admin -->|"Uses<br/>[HTTP]"| system
  system -->|"Computes order totals<br/>[HTTP/JSON]"| faas
  system -->|"Sends order confirmations<br/>[SMTP]"| smtp
  smtp -.->|"Delivers email to"| customer

  classDef person fill:#08427b,stroke:#052e56,color:#fff
  classDef system fill:#1168bd,stroke:#0b4884,color:#fff
  classDef external fill:#999999,stroke:#6b6b6b,color:#fff
  class customer,admin person
  class system system
  class faas,smtp external
```

---

2. C4 Level 2 - Containers
--------------------------

```mermaid
flowchart TB
  user["<b>Customer / Administrator</b><br/>[Person]"]

  subgraph web["Web app - micro frontends (Webpack Module Federation) [runs in the browser]"]
    direction LR
    shell["<b>app1-home (shell)</b><br/>[Container: Angular, MF host, :4203]<br/>Layout, login, routing, auth guard,<br/>SSE notification toasts"]
    app2["<b>app2-store</b><br/>[Container: Angular, MF remote, :4204]<br/>Store list, store detail, inventory"]
    app3["<b>app3-orders</b><br/>[Container: Angular, MF remote, :4205]<br/>Order form, order history"]
  end

  subgraph backend["Sneaker Store System - backend [Software System]"]
    lb["<b>Load balancer</b><br/>[Container: nginx, :8765]<br/>Round-robin over the gateway replicas,<br/>unbuffered SSE"]
    gw["<b>API gateway x2</b><br/>[Container: Spring Cloud Gateway + Spring Security]<br/>JWT login and validation, access rules,<br/>lb:// routing, X-User-* headers"]
    disc["<b>Discovery service</b><br/>[Container: Eureka, :8761]<br/>Service registry"]
    store["<b>sneaker-store-service x2</b><br/>[Container: Spring Boot, JPA]<br/>Stores and inventory REST API"]
    order["<b>order-service</b><br/>[Container: Spring Boot, JPA]<br/>Places and lists orders,<br/>publishes ORDER_PLACED"]
    notif["<b>notification-service x2</b><br/>[Container: Spring WebFlux]<br/>Pushes notifications to<br/>browsers over SSE"]
    email["<b>email-service</b><br/>[Container: Spring Boot, Spring Mail]<br/>Sends order confirmation emails"]
    db[("<b>MySQL</b><br/>[Container: MySQL 8]<br/>Stores, sneakers, orders")]
    rabbit[["<b>RabbitMQ</b><br/>[Container: message broker]<br/>Fanout exchange soa.notifications"]]
    kafka[["<b>Kafka</b><br/>[Container: event stream, KRaft]<br/>Topic order-events"]]
  end

  faas["<b>Firebase Cloud Functions</b><br/>[External System: FaaS]<br/>computeSum, emulator on :5001"]
  smtp["<b>Email server</b><br/>[External System: SMTP]<br/>Mailpit"]

  user -->|"Opens<br/>[HTTP]"| shell
  shell -->|"Loads StoreModule<br/>[remoteStore.js]"| app2
  shell -->|"Loads OrderModule<br/>[remoteOrders.js]"| app3
  app2 -->|"Embeds OrderComponent<br/>[remoteOrders.js]"| app3

  shell -->|"Login, SSE stream<br/>[HTTP, JWT]"| lb
  app2 -->|"GET /api/store<br/>[HTTP/JSON]"| lb
  app3 -->|"GET/POST /api/order<br/>[HTTP/JSON, JWT]"| lb
  app3 -->|"POST computeSum<br/>[HTTP/JSON]"| faas

  lb -->|"Forwards<br/>[HTTP]"| gw
  gw -.->|"Looks up instances"| disc
  gw -->|"/api/store/**<br/>[lb://]"| store
  gw -->|"/api/order/**<br/>[lb://]"| order
  gw -->|"/api/notifications/**<br/>[lb://, SSE]"| notif

  store -->|"Reads<br/>[JDBC]"| db
  order -->|"Reads/writes<br/>[JDBC]"| db
  order -->|"ORDER_PLACED<br/>[AMQP]"| rabbit
  order -->|"OrderPlacedEvent<br/>[Kafka]"| kafka
  rabbit -->|"Delivers to every replica<br/>[AMQP]"| notif
  kafka -->|"Consumer group email-service"| email
  email -->|"Sends email<br/>[SMTP]"| smtp

  classDef person fill:#08427b,stroke:#052e56,color:#fff
  classDef container fill:#1168bd,stroke:#0b4884,color:#fff
  classDef external fill:#999999,stroke:#6b6b6b,color:#fff
  classDef boundary fill:none,stroke:#444,stroke-dasharray:5 5
  class user person
  class shell,app2,app3,lb,gw,disc,store,order,notif,email,db,rabbit,kafka container
  class faas,smtp external
  class web,backend boundary
```

Also present but not drawn: `sneaker-store-service`, `order-service` and `notification-service` register in Eureka, and
the Spring services send traces to Zipkin (`:9411`).

---

3. C4 Level 3 - Components
--------------------------

### 3.1 API gateway

```mermaid
flowchart TB
  lb["<b>Load balancer</b><br/>[Container: nginx]"]

  subgraph gw["gateway-service [Container]"]
    sec["<b>SecurityConfig</b><br/>[Component: Spring Security WebFlux]<br/>Access rules per path and role.<br/>HS256 JWT encoder/decoder.<br/>Token from Authorization header or ?access_token="]
    auth["<b>AuthController</b><br/>[Component: REST, POST /api/auth/login]<br/>Checks credentials, issues a signed JWT<br/>with a roles claim"]
    users["<b>MapReactiveUserDetailsService</b><br/>[Component: Spring Security]<br/>In-memory demo users<br/>from AppSecurityProperties"]
    hdr["<b>UserHeadersFilter</b><br/>[Component: GlobalFilter]<br/>Removes client X-User-* headers,<br/>sets X-User-Name and X-User-Roles from the JWT"]
    routes["<b>CustomerConfiguration</b><br/>[Component: RouteLocator]<br/>/api/store, /api/order, /api/notifications<br/>to lb:// services, strips the /api/x prefix"]
  end

  disc["<b>Discovery service</b><br/>[Container: Eureka]"]
  store["<b>sneaker-store-service</b><br/>[Container]"]
  order["<b>order-service</b><br/>[Container]"]
  notif["<b>notification-service</b><br/>[Container]"]

  lb -->|"Every request<br/>[HTTP]"| sec
  sec -->|"Public login"| auth
  auth -->|"Authenticates against"| users
  sec -->|"Authorized request"| hdr
  hdr -->|"Request with identity headers"| routes
  routes -.->|"Resolves instances"| disc
  routes -->|"[HTTP]"| store
  routes -->|"[HTTP]"| order
  routes -->|"[HTTP, SSE]"| notif

  classDef container fill:#1168bd,stroke:#0b4884,color:#fff
  classDef component fill:#85bbf0,stroke:#5d82a8,color:#000
  classDef boundary fill:none,stroke:#444,stroke-dasharray:5 5
  class lb,disc,store,order,notif container
  class sec,auth,users,hdr,routes component
  class gw boundary
```

### 3.2 Order processing (order, notification and email services)

```mermaid
flowchart TB
  gw["<b>API gateway</b><br/>[Container: Spring Cloud Gateway]"]

  subgraph os["order-service [Container]"]
    oc["<b>OrderController</b><br/>[Component: REST]<br/>GET: own orders, all orders for ADMIN.<br/>POST: place order for X-User-Name"]
    osvc["<b>OrderService</b><br/>[Component: Spring service]<br/>Saves the order, then publishes the event"]
    orepo["<b>OrderRepository, OrderItemRepository</b><br/>[Component: Spring Data JPA]"]
    pub["<b>OrderEventPublisher</b><br/>[Component: KafkaTemplate, RabbitTemplate]<br/>Serializes OrderPlacedEvent and publishes it<br/>to both brokers. Broker errors are logged<br/>and do not fail the request"]
  end

  db[("<b>MySQL</b><br/>[Container]")]
  rabbit[["<b>RabbitMQ</b><br/>[Container]<br/>fanout exchange soa.notifications"]]
  kafka[["<b>Kafka</b><br/>[Container]<br/>topic order-events"]]

  subgraph ns["notification-service [Container, every replica]"]
    rc["<b>RabbitConfig</b><br/>[Component: Spring AMQP]<br/>Fanout exchange and an anonymous<br/>exclusive queue per replica"]
    nl["<b>NotificationListener</b><br/>[Component: @RabbitListener]<br/>Parses the message into a Notification"]
    hub["<b>NotificationHub</b><br/>[Component: Reactor Sinks.Many]<br/>In-memory multicast to the<br/>SSE clients of this replica"]
    nc["<b>NotificationController</b><br/>[Component: GET /stream, text/event-stream]<br/>Filters by user (admins see all),<br/>15 s keep-alive"]
  end

  subgraph es["email-service [Container]"]
    kc["<b>EmailKafkaConsumer</b><br/>[Component: @KafkaListener, group email-service]<br/>Builds the confirmation text"]
    mail["<b>EmailService</b><br/>[Component: JavaMailSender]<br/>Sends the email"]
  end

  smtp["<b>Email server</b><br/>[External System: SMTP]"]

  gw -->|"/order<br/>[HTTP + X-User-*]"| oc
  oc --> osvc
  osvc --> orepo
  orepo -->|"[JDBC]"| db
  osvc -->|"publishOrderPlaced"| pub
  pub -->|"ORDER_PLACED<br/>[AMQP]"| rabbit
  pub -->|"OrderPlacedEvent, key orderId<br/>[Kafka]"| kafka

  rc -.->|"Declares queue for"| nl
  rabbit -->|"Delivers<br/>[AMQP]"| nl
  nl -->|"publish"| hub
  hub -->|"Flux of notifications"| nc
  gw -->|"/stream<br/>[SSE + X-User-*]"| nc

  kafka -->|"Polls<br/>[Kafka]"| kc
  kc -->|"sendOrderConfirmationEmail"| mail
  mail -->|"[SMTP]"| smtp

  classDef container fill:#1168bd,stroke:#0b4884,color:#fff
  classDef component fill:#85bbf0,stroke:#5d82a8,color:#000
  classDef external fill:#999999,stroke:#6b6b6b,color:#fff
  classDef boundary fill:none,stroke:#444,stroke-dasharray:5 5
  class gw,db,rabbit,kafka container
  class oc,osvc,orepo,pub,rc,nl,hub,nc,kc,mail component
  class smtp external
  class os,ns,es boundary
```

### 3.3 Web app (micro frontends)

```mermaid
flowchart TB
  subgraph shell["app1-home - shell / MF host [Container]"]
    routing["<b>AppRoutingModule + MfeUtil</b><br/>[Component: Angular Router]<br/>Lazy routes /stores and /order load<br/>remote modules via Module Federation"]
    login["<b>LoginComponent</b><br/>[Component]<br/>POST /api/auth/login"]
    guard["<b>AuthGuard</b><br/>[Component: CanActivate]<br/>Protects /order using AuthStore"]
    notif["<b>NotificationsComponent</b><br/>[Component: EventSource]<br/>SSE subscription with the AuthStore token,<br/>toasts for ORDER_PLACED"]
  end

  subgraph app2["app2-store - MF remote, exposes StoreModule [Container]"]
    storeCmp["<b>StoreComponent, StoreDetailComponent</b><br/>[Component]<br/>Store list and store detail"]
    storeSvc["<b>StoreService, DetailService</b><br/>[Component: HttpClient]<br/>GET /api/store"]
    mfeOrder["<b>MfeOrderComponentComponent</b><br/>[Component]<br/>Loads OrderComponent from app3 at runtime"]
  end

  subgraph app3["app3-orders - MF remote, exposes OrderModule and OrderComponent [Container]"]
    orderCmp["<b>OrderComponent</b><br/>[Component]<br/>Cart and order form"]
    history["<b>OrderHistoryComponent</b><br/>[Component]<br/>Order list, total from FaaS"]
    orderSvc["<b>OrderService</b><br/>[Component: HttpClient]<br/>GET/POST /api/order"]
  end

  subgraph utils["utils - shared library [used by every app]"]
    authStore["<b>AuthStore</b><br/>[Component: localStorage]<br/>JWT session, AUTH_CHANGED_EVENT"]
    interceptor["<b>AuthInterceptor</b><br/>[Component: HttpInterceptor]<br/>Adds Authorization: Bearer"]
  end

  api["<b>Load balancer + API gateway</b><br/>[Container: nginx, Spring Cloud Gateway]"]
  faas["<b>Firebase Cloud Functions</b><br/>[External System: computeSum]"]

  routing -->|"Loads StoreModule<br/>[remoteStore.js]"| storeCmp
  routing -->|"Loads OrderModule<br/>[remoteOrders.js]"| history
  mfeOrder -->|"Loads OrderComponent<br/>[remoteOrders.js]"| orderCmp
  storeCmp --> mfeOrder
  storeCmp --> storeSvc
  orderCmp --> orderSvc
  history --> orderSvc

  login -->|"Saves session"| authStore
  interceptor -->|"Reads token"| authStore
  orderSvc --> interceptor

  login -->|"[HTTP/JSON]"| api
  notif -->|"/api/notifications/stream<br/>[SSE]"| api
  storeSvc -->|"[HTTP/JSON]"| api
  interceptor -->|"[HTTP/JSON + JWT]"| api
  history -->|"POST computeSum<br/>[HTTP/JSON]"| faas

  classDef container fill:#1168bd,stroke:#0b4884,color:#fff
  classDef component fill:#85bbf0,stroke:#5d82a8,color:#000
  classDef external fill:#999999,stroke:#6b6b6b,color:#fff
  classDef boundary fill:none,stroke:#444,stroke-dasharray:5 5
  class api container
  class routing,login,guard,notif,storeCmp,storeSvc,mfeOrder,orderCmp,history,orderSvc,authStore,interceptor component
  class faas external
  class shell,app2,app3,utils boundary
```

---

4. UML Deployment diagram (Docker Compose)
------------------------------------------

`docker compose up --build` in the repository root starts the whole system on one Docker host. The root
`docker-compose.yml` includes `soa-beg/docker-compose.yml` and `soa-feg/docker-compose.yml`. Every box inside
the host is a container. `x2` means two replicas: `deploy.replicas` for the store and notification services,
and two separate services, `gateway-1` and `gateway-2`, for the gateway. The containers reach each other by
service name on the Compose network. The gateways find the service instances through `discovery` (Eureka), and the
Spring services send traces to `zipkin`.

Mermaid has no UML deployment diagram type, so this diagram is written in PlantUML:
[uml/deployment.puml](uml/deployment.puml). It uses UML notation: «device» and «executionEnvironment»
nodes drawn as 3D boxes, «container» nodes, artifacts (jars, bundles, config), and communication paths labelled
with their protocol.

![UML deployment diagram](uml/deployment.svg)

To regenerate the SVG: `java -jar plantuml.jar -tsvg docs/uml/deployment.puml`

---

5. UML Class diagram (domain model)
-----------------------------------

`sneaker-store-service` and `order-service` each have their own entities. They share the MySQL database but
no tables. `OrderPlacedEvent` is the message contract between `order-service`, `notification-service` and
`email-service`.

```mermaid
classDiagram
  direction LR

  namespace sneaker_store_service {
    class SneakerStore {
      <<Entity>>
      -String sneakerStoreId
      -String sneakerStoreName
      -String sneakerStoreAddress
      -String sneakerStoreDescription
      -Float sneakerStoreRating
    }
    class Sneaker {
      <<Entity>>
      -String sneakerId
      -String sneakerBrand
      -String sneakerName
      -Float sneakerPrice
      -Float sneakerSize
      -Integer pairsAvailable
      -Boolean isInStock
    }
  }

  namespace order_service {
    class SneakerStoreOrder {
      <<Entity>>
      -String orderId
      -String username
      -String name
      -String deliveryAddress
      -String phoneNumber
      -Float price
      -String emailAddress
    }
    class OrderItem {
      <<Entity>>
      -String itemId
      -String name
      -Float price
    }
    class OrderPlacedEvent {
      <<record>>
      +String eventType
      +String orderId
      +String username
      +String customerName
      +String emailAddress
      +String deliveryAddress
      +String phoneNumber
      +Float total
      +List~Item~ items
      +Instant placedAt
    }
    class Item {
      <<record>>
      +String name
      +Float price
    }
  }

  namespace notification_service {
    class Notification {
      <<record>>
      +String type
      +String username
      +String data
    }
  }

  SneakerStore "1" --> "*" Sneaker : inventory
  SneakerStoreOrder "1" *-- "*" OrderItem : items
  OrderPlacedEvent "1" *-- "*" Item : items
  SneakerStoreOrder ..> OrderPlacedEvent : mapped by OrderEventPublisher
  OrderPlacedEvent ..> Notification : parsed by NotificationListener
```

---

6. UML Sequence diagrams
------------------------

### 6.1 Login and an authenticated request (JWT)

```mermaid
sequenceDiagram
  autonumber
  actor U as User
  participant B as Browser (shell)
  participant LB as nginx
  participant G as gateway (any replica)
  participant E as Eureka
  participant O as order-service

  U->>B: Enter username / password
  B->>LB: POST /api/auth/login
  LB->>G: forward (round-robin)
  G->>G: check credentials (in-memory users)
  G-->>B: 200 { token (HS256 JWT, roles claim), expiresAt }
  B->>B: AuthStore saves the session

  B->>LB: GET /api/order (Authorization: Bearer JWT)
  LB->>G: forward (may hit the other replica)
  G->>G: validate signature + expiry (shared JWT_SECRET)<br/>check role USER
  G->>G: UserHeadersFilter: strip client X-User-*,<br/>set X-User-Name, X-User-Roles
  G->>E: resolve lb://order-service
  G->>O: GET / + X-User-Name, X-User-Roles
  O-->>G: own orders (all orders for ADMIN)
  G-->>B: 200 JSON + X-Gateway-Instance
  Note over B,G: No or invalid token: 401. Wrong role: 403. The services never see the JWT.
```

### 6.2 Place an order: RabbitMQ to SSE notification, Kafka to email

```mermaid
sequenceDiagram
  autonumber
  participant B as Browser
  participant G as nginx + gateway
  participant N1 as notification-service (replica 1)
  participant N2 as notification-service (replica 2)
  participant O as order-service
  participant DB as MySQL
  participant R as RabbitMQ (fanout soa.notifications)
  participant K as Kafka (order-events)
  participant M as email-service
  participant S as SMTP (Mailpit)

  Note over B,N2: When the app starts (logged in)
  B->>G: GET /api/notifications/stream?access_token=JWT
  G->>N1: GET /stream + X-User-* (lb:// picks one replica)
  N1-->>B: SSE: CONNECTED, then keep-alive every 15s

  Note over B,S: Placing the order
  B->>G: POST /api/order (Bearer JWT, order + items)
  G->>O: POST / + X-User-Name
  O->>DB: save order + items
  O->>K: send(order-events, key=orderId, OrderPlacedEvent)
  O->>R: convertAndSend(soa.notifications, ORDER_PLACED)
  O-->>B: 200 OK

  par fanout: each replica has its own queue
    R->>N1: ORDER_PLACED
    N1->>N1: NotificationHub.publish
    N1-->>B: SSE event ORDER_PLACED (owner or admin)
  and
    R->>N2: ORDER_PLACED
    N2-->>N2: push to its own SSE clients
  and event streaming
    K->>M: poll (group email-service)
    M->>S: order confirmation email
  end
  B->>B: toast "Order placed"
```

### 6.3 Order history: micro frontend loading and FaaS

```mermaid
sequenceDiagram
  autonumber
  actor U as User
  participant Sh as app1-home (shell)
  participant A3 as app3-orders (:4205)
  participant G as nginx + gateway
  participant O as order-service
  participant F as FaaS computeSum (:5001)

  U->>Sh: navigate to /order/order-history
  Sh->>Sh: AuthGuard: logged in?
  Sh->>A3: GET remoteOrders.js (Module Federation)
  A3-->>Sh: remote container
  Sh->>Sh: get OrderModule, share Angular singletons
  Sh->>G: GET /api/order (Bearer JWT, via AuthInterceptor)
  G->>O: GET / + X-User-*
  O-->>Sh: orders[]
  Sh->>F: POST computeSum { numbers: [prices] }
  F-->>Sh: { sum }
  Sh-->>U: order history + total
```
