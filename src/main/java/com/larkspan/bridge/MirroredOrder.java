package com.larkspan.bridge;

import java.time.OffsetDateTime;

/** A legacy order's copy in the commerce schema. */
public record MirroredOrder(long orderId, String orderNumber, int totalCents, OffsetDateTime placedAt) {
}
