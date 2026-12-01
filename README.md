> **Part of the [QorVertex live demo](https://qorvertex.com).** A small sample application that shows one part of Larkspan Outfitters, a fictional retailer whose repositories span two generations of technology, coupled through shared databases, message queues and API contracts. It is intentionally minimal and not production code.

# order-events-bridge

> **Larkspan Outfitters is a fictional company.** This repository is sample code
> written for the QorVertex demo; the business, its people and its data are invented.

The strangler bridge between the two generations. Orders taken by the legacy
ERP (`erp-order-service`, over SOAP) are announced on JMS; the 2023 services
listen on Kafka. This Spring Boot service subscribes to the JMS topic, places a
copy of each order in the `commerce` schema through `commerce.place_order`
(channel `legacy`), and publishes `order.placed` exactly as `order-service`
does, so `inventory-service` reserves stock for legacy orders too.

| | |
|---|---|
| consumes | JMS topic `OrderSubmitted` on WildFly's Artemis broker (`@JmsListener`, durable subscription `order-events-bridge`) |
| database | PostgreSQL `commerce` (owned by `commerce-db`): calls `commerce.place_order`, reads `commerce.orders`; owns `bridge.mirrored_orders` (Flyway) |
| publishes | Kafka `order.placed` |

A JMS message is acknowledged only after Kafka has acknowledged the event. A
redelivered message finds its order in `bridge.mirrored_orders` and republishes
the same event rather than placing the order twice.

When the ERP's order entry is retired, this repository goes with it.

## Build and test

```sh
mvn package          # Java 21; runs the unit tests
```

The unit tests cover the message mapping and the redelivery rule against fakes.
The JDBC, JMS and Kafka wiring needs the brokers and the database and was not
run for the demo.

## License

MIT
