package com.larkspan.bridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class BridgeTest {

    static final String MESSAGE = "<OrderSubmitted orderNumber=\"E0001234\" customerNo=\"C-000042\" total=\"178.90\" source=\"PARTNER\">"
            + "<Line sku=\"TNT-2P-GRN\" quantity=\"1\" unitPrice=\"129.90\"/>"
            + "<Line sku=\"STV-CMP-01\" quantity=\"2\" unitPrice=\"24.50\"/></OrderSubmitted>";

    static final OffsetDateTime AT = OffsetDateTime.parse("2026-03-01T09:00:00Z");

    final Map<String, MirroredOrder> store = new HashMap<>();
    final List<LegacyOrder> placed = new ArrayList<>();
    final List<OrderPlacedEvent> published = new ArrayList<>();

    final Bridge bridge = new Bridge(new Bridge.Orders() {
        @Override
        public Optional<MirroredOrder> alreadyMirrored(String erpOrderNumber) {
            return Optional.ofNullable(store.get(erpOrderNumber));
        }

        @Override
        public MirroredOrder place(LegacyOrder order) {
            placed.add(order);
            MirroredOrder m = new MirroredOrder(77, "100077", 17890, AT);
            store.put(order.orderNumber(), m);
            return m;
        }
    }, published::add);

    @Test
    void aLegacyOrderBecomesAnOrderPlacedEventOnTheLegacyChannel() {
        OrderPlacedEvent e = bridge.forward(MESSAGE);

        assertThat(e.orderId()).isEqualTo(77);
        assertThat(e.orderNumber()).isEqualTo("100077");
        assertThat(e.customerRef()).isEqualTo("C-000042");
        assertThat(e.channel()).isEqualTo("legacy");
        assertThat(e.totalCents()).isEqualTo(17890);
        assertThat(e.lines()).containsExactly(
                new OrderPlacedEvent.Line("TNT-2P-GRN", 1), new OrderPlacedEvent.Line("STV-CMP-01", 2));
        assertThat(published).containsExactly(e);
    }

    @Test
    void aRedeliveredMessageIsNotPlacedTwiceButIsPublishedAgain() {
        bridge.forward(MESSAGE);
        bridge.forward(MESSAGE);

        assertThat(placed).hasSize(1);
        assertThat(published).hasSize(2);
        assertThat(published.get(1).orderId()).isEqualTo(published.get(0).orderId());
    }

    @Test
    void aMessageWithoutLinesIsRefusedBeforeAnythingIsPlaced() {
        assertThatThrownBy(() -> bridge.forward("<OrderSubmitted orderNumber=\"E1\" customerNo=\"C-1\" total=\"0\"/>"))
                .hasMessage("OrderSubmitted E1 has no lines");
        assertThat(placed).isEmpty();
        assertThat(published).isEmpty();
    }

    @Test
    void anotherMessageIsRefused() {
        assertThatThrownBy(() -> bridge.forward("<InvoicePosted/>"))
                .hasMessage("not an OrderSubmitted message: <InvoicePosted>");
    }
}
