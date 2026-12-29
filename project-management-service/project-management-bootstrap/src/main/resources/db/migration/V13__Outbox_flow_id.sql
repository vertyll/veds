-- The flow id of the request that caused a message, sent with it. A row from before has none.
ALTER TABLE kafka_outbox ADD COLUMN flow_id VARCHAR(128) NULL;
