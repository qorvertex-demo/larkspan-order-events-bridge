package com.larkspan.bridge;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * One legacy order in, one order.placed out. Container-free so it can be tested
 * with fakes; the listener wires the real store and publisher.
 */
public class Bridge {

    /** What the bridge needs from the commerce database. */
    public interface Orders {
        Optional<MirroredOrder> alreadyMirrored(String erpOrderNumber);

        MirroredOrder place(LegacyOrder order);
    }

    private final Orders orders;
    private final Consumer<OrderPlacedEvent> publish;

    public Bridge(Orders orders, Consumer<OrderPlacedEvent> publish) {
        this.orders = orders;
        this.publish = publish;
    }

    /**
     * A redelivered message finds its order already mirrored and publishes the
     * same event again; inventory's reservation is idempotent per order, so a
     * duplicate event is harmless where a duplicate order would not be.
     */
    public OrderPlacedEvent forward(String messageBody) {
        LegacyOrder legacy = LegacyOrder.parse(messageBody);
        MirroredOrder mirrored = orders.alreadyMirrored(legacy.orderNumber())
                .orElseGet(() -> orders.place(legacy));
        OrderPlacedEvent event = new OrderPlacedEvent(
                mirrored.orderId(),
                mirrored.orderNumber(),
                legacy.customerNo(),
                "legacy",
                mirrored.totalCents(),
                "USD",
                mirrored.placedAt(),
                legacy.lines().stream().map(l -> new OrderPlacedEvent.Line(l.sku(), l.quantity())).toList());
        publish.accept(event);
        return event;
    }
}
