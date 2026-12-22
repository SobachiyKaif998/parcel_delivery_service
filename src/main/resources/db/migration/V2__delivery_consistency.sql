ALTER TABLE deliveries ADD CONSTRAINT ck_dispatch CHECK (
  (status IN ('ACCEPTED','CANCELLED') AND dispatched_at IS NULL)
  OR (status IN ('IN_TRANSIT','OUT_FOR_DELIVERY','DELIVERED') AND dispatched_at IS NOT NULL)
);
ALTER TABLE deliveries ADD CONSTRAINT ck_hand_over CHECK (
  (status = 'DELIVERED' AND delivered_at IS NOT NULL AND delivered_at >= dispatched_at)
  OR (status <> 'DELIVERED' AND delivered_at IS NULL)
);
ALTER TABLE tracking_records ADD CONSTRAINT uq_delivery_step UNIQUE (delivery_id, status);
CREATE INDEX ix_delivery_route_status ON deliveries(route_id, status, id);
CREATE INDEX ix_tracking_cursor ON tracking_records(delivery_id, id);
