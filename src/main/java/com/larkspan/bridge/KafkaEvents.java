package com.larkspan.bridge;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Publishes to the topic order-service publishes to, keyed the same way. */
@Component
public class KafkaEvents {

    static final String ORDER_PLACED = "order.placed";

    private final KafkaTemplate<String, Object> kafka;

    public KafkaEvents(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    /**
     * Waits for the broker's acknowledgement, so a failed send rolls back the
     * JMS transaction and the order is retried rather than lost.
     */
    public void orderPlaced(OrderPlacedEvent event) {
        try {
            kafka.send(ORDER_PLACED, event.orderNumber(), event).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted publishing " + event.orderNumber(), e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("order.placed not acknowledged for " + event.orderNumber(), e);
        }
    }
}
