Event Streaming for Microservices with Apache Kafka
===================================================

*A tutorial based on the Sneaker Store project. Working example:
[github.com/andrapavel/soa-all](https://github.com/andrapavel/soa-all)*

1. The problem
--------------

When a customer places an order in the Sneaker Store, two things must happen: the order is saved, and the
customer gets a confirmation email. The direct solution is for `order-service` to call an `email-service`
REST endpoint. That creates three problems:

- **Temporal coupling.** If the email service is down or slow, placing the order fails or waits.
- **Knowledge coupling.** `order-service` has to know every service that cares about new orders. Adding an
  "analytics" or "loyalty points" service means changing and redeploying `order-service`.
- **Lost history.** A REST call is gone once it is answered. A service added next month can't see the orders
  placed today.

**Event streaming** solves all three. `order-service` only records the fact *"order X was placed"* in a
durable, append-only log. Any number of services read that log at their own pace, now or later.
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

The key difference from a classic message broker such as RabbitMQ is that **reading does not delete**. Events
stay in the log for the retention period (7 days by default), so a new consumer group can replay them from the
beginning.

![Kafka flow in the Sneaker Store](tutorial/kafka-flow.png)

3. Running Kafka with Docker Compose
------------------------------------

Since Kafka 3.3 you no longer need ZooKeeper: **KRaft mode** lets one container be both broker and controller.
From [soa-beg/docker-compose.yml](https://github.com/andrapavel/soa-all/blob/main/soa-beg/docker-compose.yml):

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

The part that usually causes trouble is the **listeners**. A client first connects to any address, then
receives the *advertised* address and reconnects to it. Containers must be told `kafka:29092`, the Docker
network name. A service started on the host, for example from the IDE, must be told `localhost:9092`. That's
why there are two listeners, `PLAINTEXT` (internal) and `EXTERNAL`. The services choose one through
`KAFKA_BOOTSTRAP_SERVERS=kafka:29092` in Compose, and default to `localhost:9092` otherwise.

4. The producer: order-service
------------------------------

Add `org.springframework.kafka:spring-kafka` to the `pom.xml`. Spring Boot then configures a `KafkaTemplate`
from `application.yml`:

```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.apache.kafka.common.serialization.StringSerializer
      properties:
        max.block.ms: 5000   # don't block the HTTP request for 60 s if Kafka is down
app:
  kafka:
    order-topic: order-events
```

The topic is declared as a bean. On startup, Spring's `KafkaAdmin` creates it if it doesn't exist
([MessagingConfig.java](https://github.com/andrapavel/soa-all/blob/main/soa-beg/order-service/src/main/java/ro/ubb/soa/apavel/config/MessagingConfig.java)):

```java
@Bean
public NewTopic orderEventsTopic(@Value("${app.kafka.order-topic}") String topic) {
    return TopicBuilder.name(topic).partitions(3).replicas(1).build();
}
```

The event is an immutable record. It's the public **contract** between producer and consumers, so it carries
everything a consumer needs, and no consumer has to call back into `order-service`:

```java
public record OrderPlacedEvent(String eventType, String orderId, String username,
        String customerName, String emailAddress, String deliveryAddress, String phoneNumber,
        Float total, List<Item> items, Instant placedAt) {
    public record Item(String name, Float price) {}
}
```

The order is published *after* it has been saved
([OrderService.java](https://github.com/andrapavel/soa-all/blob/main/soa-beg/order-service/src/main/java/ro/ubb/soa/apavel/services/OrderService.java),
[OrderEventPublisher.java](https://github.com/andrapavel/soa-all/blob/main/soa-beg/order-service/src/main/java/ro/ubb/soa/apavel/messaging/OrderEventPublisher.java)):

```java
public void saveOrder(SneakerStoreOrder order) {
    orderItemRepository.saveAll(order.getItems());
    SneakerStoreOrder saved = orderRepository.save(order);
    orderEventPublisher.publishOrderPlaced(saved);
}

// OrderEventPublisher
String payload = objectMapper.writeValueAsString(toEvent(order));
kafkaTemplate.send(orderTopic, order.getOrderId(), payload)      // topic, KEY, value
        .whenComplete((result, ex) -> {
            if (ex != null) log.warn("Kafka: failed to publish order {}", order.getOrderId());
            else            log.info("Kafka: published order {} to {}", order.getOrderId(), orderTopic);
        });
```

Three design decisions:

1. **`orderId` is the key.** All events about the same order go to the same partition, so they're read in
   order. Different orders are spread over the 3 partitions and can be processed in parallel.
2. **`send` is asynchronous.** It returns a `CompletableFuture`, and the HTTP response doesn't wait for the
   broker to confirm.
3. **A Kafka outage doesn't fail the order.** The order is already stored, so the error is only logged.

5. The consumer: email-service
------------------------------

`email-service` has no REST API at all (`spring.main.web-application-type: none`). It's a pure event
consumer:

```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    consumer:
      group-id: email-service
      auto-offset-reset: earliest     # a brand-new group starts from the oldest event
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.apache.kafka.common.serialization.StringDeserializer
```

From [EmailKafkaConsumer.java](https://github.com/andrapavel/soa-all/blob/main/soa-beg/email-service/src/main/java/ro/ubb/soa/apavel/service/EmailKafkaConsumer.java):

```java
@KafkaListener(topics = "${app.kafka.order-topic}", groupId = "email-service")
public void listen(String payload) {
    OrderPlacedEvent order;
    try {
        order = objectMapper.readValue(payload, OrderPlacedEvent.class);
    } catch (Exception e) {
        log.error("Skipping malformed order event: {}", payload, e);
        return;                                   // don't block the partition with a "poison pill"
    }
    String text = "Hi " + order.customerName() + ",\n\nThank you for your order! ...";
    emailService.sendOrderConfirmationEmail(order.emailAddress(),
            "Order Confirmation " + order.orderId(), text);
}
```

The consumer has its **own copy** of `OrderPlacedEvent`, annotated with `@JsonIgnoreProperties(ignoreUnknown
= true)`. The two services share only the JSON format, not a Java library. The producer can therefore add
fields without breaking existing consumers, and each service can be built and deployed on its own.

Spring Kafka commits the offsets once the records returned by a poll have been processed (the default
`BATCH` acknowledgement mode). If the service crashes before that, the events are delivered again on restart.
This is **at-least-once** delivery, so consumers should be idempotent: processing the same event twice must be
harmless.

6. Try it
---------

```bash
git clone https://github.com/andrapavel/soa-all.git
cd soa-all
docker compose up --build
```

**a) Place an order.** Log in as `user` / `user123` at http://localhost:4203, open a store and order a pair of
sneakers. You can also run the *Login* and *POST Save Order* requests in
[soa-beg/test.http](https://github.com/andrapavel/soa-all/blob/main/soa-beg/test.http). The confirmation email appears in Mailpit at http://localhost:8025.

**b) Look at the raw stream.** Read the topic from the beginning with the console consumer that ships with
Kafka:

```bash
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server kafka:29092 --topic order-events --from-beginning --property print.key=true
```

Every order placed so far is printed, as `orderId` followed by the JSON. This works even though
`email-service` has already processed them, because reading doesn't delete. The console consumer
creates a new consumer group of its own, which is exactly how a future "analytics" service would replay the
history.

**c) Inspect the consumer group.**

```bash
docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server kafka:29092 --describe --group email-service
```

The output shows, for each partition, the committed offset, the log-end offset and the **lag**: how many
events are not yet processed.

**d) Stop the consumer and catch up.** Run `docker compose stop email-service`, then place two orders. Ordering
still works, because the producer doesn't depend on the consumer, and the `describe` command now shows
`LAG = 2`. Run `docker compose start email-service`, and both emails arrive: the consumer resumes from its
committed offset.

**e) Scale out.** Run `docker compose up -d --scale email-service=3` and describe the group again. Each of the 3
instances now owns one partition. A fourth instance would stay idle, because **the number of partitions is the
maximum parallelism of a consumer group**.

7. Limitations and next steps
-----------------------------

- **Dual write.** The order is saved to MySQL and then sent to Kafka in two separate steps. If Kafka is down
  at that moment, the event is lost; the code only logs it. The production fix is the **transactional outbox**
  pattern: write the event to an `outbox` table in the same database transaction, and let a relay (or
  Debezium CDC) publish it.
- **Single broker.** `replicas(1)` and a single-node cluster are fine for a demo. In production you'd use at
  least 3 brokers, replication factor 3 and `min.insync.replicas=2`, so that no acknowledged event is lost.
- **Plain JSON strings.** A schema registry with Avro or Protobuf would enforce the event contract and check
  that changes are compatible.
- **Error handling.** Instead of only logging a failed email, a `DefaultErrorHandler` with a
  `DeadLetterPublishingRecoverer` can retry and then move the event to an `order-events.DLT` topic.

8. Summary
----------

With one topic, one producer call and one `@KafkaListener`, `order-service` no longer depends on
`email-service`:

- It doesn't know who consumes its events.
- It keeps working when consumers are down.
- Consumers can be scaled up to the number of partitions.
- New consumers can be added later and replay the history.

The same project uses RabbitMQ for live notifications, where messages only matter at the moment they're sent.
Comparing the two shows the main rule: use a **message broker** for commands and messages that are discarded
once delivered, and **event streaming** for a durable, replayable record of what happened.
