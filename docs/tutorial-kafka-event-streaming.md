Event Streaming for Microservices with Apache Kafka
===================================================

*A tutorial based on the Sneaker Store project. Working example:
[github.com/andrapavel/soa-all](https://github.com/andrapavel/soa-all)*

1. The problem
--------------

When an order is placed, a confirmation email must be sent. If `order-service` calls `email-service` over
REST, ordering fails when the email service is down, `order-service` must know every interested service, and
services added later can't see past orders. With **event streaming**, `order-service` only records *"order X
was placed"* in a durable, append-only log that any number of services read at their own pace.
[Apache Kafka](https://kafka.apache.org/) is the most widely used platform for this.

2. Kafka in five concepts
-------------------------

| Concept | Meaning | In this project |
|---|---|---|
| **Topic** | A named, append-only log of events | `order-events` |
| **Partition** | A topic is split into partitions for parallelism. Order is guaranteed *within* a partition | 3 partitions |
| **Key** | Decides the partition: same key, same partition, so events for the same key stay in order | `orderId` |
| **Producer** | Appends events to a topic | `order-service` |
| **Consumer group** | Consumers sharing a `group.id` split the partitions between them. Each group keeps its own **offset** (read position), so every group gets every event | `email-service` |

Unlike a classic broker such as RabbitMQ, **reading does not delete**: events stay for the retention period
(7 days by default), so a new consumer group can replay them from the beginning.

![Kafka flow in the Sneaker Store](tutorial/kafka-flow.png)

3. Running Kafka with Docker Compose
------------------------------------

Since Kafka 3.3, **KRaft mode** removes ZooKeeper: one container is both broker and controller
([soa-beg/docker-compose.yml](https://github.com/andrapavel/soa-all/blob/main/soa-beg/docker-compose.yml)):

```yaml
kafka:
  image: apache/kafka:3.8.0
  ports: ["9092:9092"]
  environment:
    KAFKA_PROCESS_ROLES: broker,controller
    KAFKA_LISTENERS: PLAINTEXT://:29092,CONTROLLER://:9093,EXTERNAL://:9092
    KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:29092,EXTERNAL://localhost:9092
    KAFKA_CONTROLLER_QUORUM_VOTERS: 1@kafka:9093
    # ... node id, listener protocol map, replication factor 1 for the internal topics
```

A client connects to any address, then reconnects to the *advertised* one. Containers must use `kafka:29092`
(the Docker network name) and services started from the IDE `localhost:9092`, hence the two listeners.
Services pick one through `KAFKA_BOOTSTRAP_SERVERS`, defaulting to `localhost:9092`.

4. The producer: order-service
------------------------------

With `spring-kafka` on the classpath, Spring Boot configures a `KafkaTemplate` from `spring.kafka.*` in
`application.yml` (bootstrap servers, String serializers, and `max.block.ms: 5000` so a Kafka outage doesn't
block the HTTP request for 60 s). A `NewTopic` bean, `TopicBuilder.name(topic).partitions(3).replicas(1)`, makes
`KafkaAdmin` create the topic on startup
([MessagingConfig.java](https://github.com/andrapavel/soa-all/blob/main/soa-beg/order-service/src/main/java/ro/ubb/soa/apavel/config/MessagingConfig.java)).
The event is the public **contract** between producer and consumers, so it carries everything they need:

```java
public record OrderPlacedEvent(String eventType, String orderId, String username,
        String customerName, String emailAddress, String deliveryAddress, String phoneNumber,
        Float total, List<Item> items, Instant placedAt) {
    public record Item(String name, Float price) {}
}
```

The order is published *after* it has been saved
([OrderEventPublisher.java](https://github.com/andrapavel/soa-all/blob/main/soa-beg/order-service/src/main/java/ro/ubb/soa/apavel/messaging/OrderEventPublisher.java)):

```java
kafkaTemplate.send(orderTopic, order.getOrderId(), objectMapper.writeValueAsString(toEvent(order)))
        .whenComplete((result, ex) -> {             // topic, KEY, value
            if (ex != null) log.warn("Kafka: failed to publish order {}", order.getOrderId());
        });
```

Keying by `orderId` keeps all events of an order in one partition, in order, while different orders are
processed in parallel. `send` is asynchronous, and a Kafka outage only logs an error, since the order is
already stored.

5. The consumer: email-service
------------------------------

`email-service` has no REST API. It's a pure consumer in group `email-service`, with
`auto-offset-reset: earliest` so a brand-new group starts from the oldest event
([EmailKafkaConsumer.java](https://github.com/andrapavel/soa-all/blob/main/soa-beg/email-service/src/main/java/ro/ubb/soa/apavel/service/EmailKafkaConsumer.java)):

```java
@KafkaListener(topics = "${app.kafka.order-topic}", groupId = "email-service")
public void listen(String payload) {
    OrderPlacedEvent order = objectMapper.readValue(payload, OrderPlacedEvent.class); // try/catch omitted
    emailService.sendOrderConfirmationEmail(order.emailAddress(),
            "Order Confirmation " + order.orderId(), "Hi " + order.customerName() + ", ...");
}
```

Malformed events are logged and skipped, so a "poison pill" can't block the partition. The consumer has its
**own copy** of `OrderPlacedEvent` with `@JsonIgnoreProperties(ignoreUnknown = true)`.
The services share only the JSON format, so the producer can add fields without breaking consumers. Offsets
are committed after processing, so a crash causes redelivery: delivery is **at-least-once**, and consumers
should be idempotent.

6. Try it
---------

```bash
git clone https://github.com/andrapavel/soa-all.git
cd soa-all
docker compose up --build
```

**a) Place an order** as `user` / `user123` at http://localhost:4203 (or with
[soa-beg/test.http](https://github.com/andrapavel/soa-all/blob/main/soa-beg/test.http)). The email appears in
Mailpit at http://localhost:8025.

**b) Replay the stream.** Every order so far is printed, although `email-service` already processed them:

```bash
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server kafka:29092 --topic order-events --from-beginning --property print.key=true
```

**c) Stop the consumer and catch up.** Run `docker compose stop email-service` and place two orders. Ordering
still works, and the consumer group now shows `LAG = 2`:

```bash
docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server kafka:29092 --describe --group email-service
```

After `docker compose start email-service`, both emails arrive: the consumer resumes from its committed offset.

**d) Scale out** with `docker compose up -d --scale email-service=3`: each instance owns one partition. A fourth
would stay idle, because **the number of partitions caps a consumer group's parallelism**.

7. Limitations and summary
--------------------------

- **Dual write.** Saving to MySQL and sending to Kafka are separate steps, so an event can be lost. In
  production, use the **transactional outbox** pattern (or Debezium CDC).
- **Single broker.** Production needs at least 3 brokers, replication factor 3 and `min.insync.replicas=2`.
- **Contract and errors.** A schema registry (Avro/Protobuf) would enforce the event contract, and a
  `DefaultErrorHandler` with a `DeadLetterPublishingRecoverer` would move failed events to `order-events.DLT`.

In short: use a **message broker** (RabbitMQ, used here for live notifications) for messages discarded once
delivered, and **event streaming** for a durable, replayable record of what happened.
