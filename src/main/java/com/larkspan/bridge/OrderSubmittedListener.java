package com.larkspan.bridge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * Subscribes to the legacy order system's OrderSubmitted topic alongside
 * erp-billing. This is how an order taken by a partner over SOAP reaches the
 * 2023 services: inventory-service reserves its stock from order.placed.
 */
@Component
public class OrderSubmittedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderSubmittedListener.class);

    private final Bridge bridge;

    public OrderSubmittedListener(CommerceOrders orders, KafkaEvents events) {
        this.bridge = new Bridge(new Bridge.Orders() {
            @Override
            public java.util.Optional<MirroredOrder> alreadyMirrored(String erpOrderNumber) {
                return orders.alreadyMirrored(erpOrderNumber);
            }

            @Override
            public MirroredOrder place(LegacyOrder order) {
                return orders.place(order);
            }
        }, events::orderPlaced);
    }

    @JmsListener(destination = "OrderSubmitted",
            subscription = "order-events-bridge",
            containerFactory = "durableTopicFactory")
    public void onOrderSubmitted(String body) {
        OrderPlacedEvent event = bridge.forward(body);
        log.info("legacy order mirrored as {} (order.placed)", event.orderNumber());
    }
}
