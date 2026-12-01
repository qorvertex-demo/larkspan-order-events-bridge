-- The bridge's own bookkeeping: which ERP orders it has already copied into
-- commerce, so a redelivered OrderSubmitted message is not placed twice.
CREATE SCHEMA IF NOT EXISTS bridge;

CREATE TABLE bridge.mirrored_orders (
    erp_order_number      varchar(20)  PRIMARY KEY,
    commerce_order_id     bigint       NOT NULL,
    commerce_order_number varchar(20)  NOT NULL,
    mirrored_at           timestamptz  NOT NULL DEFAULT now()
);
