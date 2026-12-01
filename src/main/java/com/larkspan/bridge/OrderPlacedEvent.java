package com.larkspan.bridge;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * The order.placed message, in the shape order-service publishes. Copied here
 * rather than shared: the two services release independently, and the JSON is
 * the contract.
 */
public record OrderPlacedEvent(
        long orderId,
        String orderNumber,
        String customerRef,
        String channel,
        int totalCents,
        String currency,
        OffsetDateTime placedAt,
        List<Line> lines) {

    public record Line(String sku, int quantity) {
    }
}
