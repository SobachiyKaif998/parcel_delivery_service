-- A late registration must never put an already accepted or deleted parcel back into the queue.
CREATE VIEW delivery_intake AS
SELECT i.parcel_id, p.sender_city, p.recipient_city, i.occurred_at AS registered_at, i.received_at
FROM event_inbox i JOIN parcels p ON p.id = i.parcel_id
WHERE i.kind = 'ParcelRegistered' AND p.status = 'REGISTERED';
CREATE INDEX ix_intake_received ON event_inbox(kind, received_at, parcel_id);
