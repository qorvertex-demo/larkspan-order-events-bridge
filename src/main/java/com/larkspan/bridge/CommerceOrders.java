package com.larkspan.bridge;

import java.sql.CallableStatement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Places a legacy order into the commerce schema through commerce.place_order,
 * the same procedure order-service uses, with channel "legacy". The commerce
 * prices apply; the ERP total is kept in the message for reconciliation only.
 */
@Repository
public class CommerceOrders {

    private final JdbcTemplate jdbc;

    public CommerceOrders(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<MirroredOrder> alreadyMirrored(String erpOrderNumber) {
        return jdbc.query("""
                SELECT o.id, o.order_number, o.total_cents, o.placed_at
                  FROM bridge.mirrored_orders m
                  JOIN commerce.orders o ON o.id = m.commerce_order_id
                 WHERE m.erp_order_number = ?
                """,
                (rs, n) -> new MirroredOrder(rs.getLong(1), rs.getString(2), rs.getInt(3),
                        rs.getObject(4, OffsetDateTime.class)),
                erpOrderNumber).stream().findFirst();
    }

    public MirroredOrder place(LegacyOrder order) {
        String lines = order.lines().stream()
                .map(l -> "{\"sku\":\"" + l.sku() + "\",\"quantity\":" + l.quantity() + "}")
                .collect(Collectors.joining(",", "[", "]"));
        long[] id = new long[1];
        String[] number = new String[1];
        jdbc.execute((java.sql.Connection c) -> {
            try (CallableStatement call = c.prepareCall("CALL commerce.place_order(?, ?, ?::jsonb, ?, ?)")) {
                call.setString(1, order.customerNo());
                call.setString(2, "legacy");
                call.setString(3, lines);
                call.setNull(4, Types.BIGINT);
                call.setNull(5, Types.VARCHAR);
                call.registerOutParameter(4, Types.BIGINT);
                call.registerOutParameter(5, Types.VARCHAR);
                call.execute();
                id[0] = call.getLong(4);
                number[0] = call.getString(5);
            }
            return null;
        });
        jdbc.update("""
                INSERT INTO bridge.mirrored_orders (erp_order_number, commerce_order_id, commerce_order_number)
                VALUES (?, ?, ?)
                """, order.orderNumber(), id[0], number[0]);
        return jdbc.queryForObject(
                "SELECT total_cents, placed_at FROM commerce.orders WHERE id = ?",
                (rs, n) -> new MirroredOrder(id[0], number[0], rs.getInt(1), rs.getObject(2, OffsetDateTime.class)),
                id[0]);
    }
}
