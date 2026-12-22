-- The audit trail also covers parcels subsequently removed while REGISTERED.
CREATE TABLE event_outbox (
    event_id varchar(36) PRIMARY KEY,
    kind varchar(32) NOT NULL,
    parcel_id bigint NOT NULL,
    payload text NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    published_at timestamp(6) with time zone,
    UNIQUE (kind, parcel_id)
);
CREATE INDEX ix_outbox_pending ON event_outbox(published_at, created_at);
CREATE TABLE event_inbox (
    event_id varchar(36) PRIMARY KEY,
    kind varchar(32) NOT NULL,
    parcel_id bigint NOT NULL,
    delivery_id bigint,
    occurred_at timestamp(6) with time zone NOT NULL,
    received_at timestamp(6) with time zone DEFAULT current_timestamp NOT NULL,
    UNIQUE (kind, parcel_id),
    CHECK ((kind='ParcelRegistered' AND delivery_id IS NULL) OR
           (kind='ParcelDelivered' AND delivery_id IS NOT NULL))
);
