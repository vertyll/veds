-- A message now carries its CloudEvents type and subject, and its payload has a new schema.
-- What the outbox still holds was written with the old one, which no consumer reads any more.
DELETE FROM kafka_outbox;
ALTER TABLE kafka_outbox ADD COLUMN type VARCHAR(255) NOT NULL;
ALTER TABLE kafka_outbox ADD COLUMN subject VARCHAR(255) NOT NULL;
