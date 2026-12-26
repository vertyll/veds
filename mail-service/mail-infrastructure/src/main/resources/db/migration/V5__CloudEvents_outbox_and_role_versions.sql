-- A message now carries its CloudEvents type and subject, and its payload has a new schema.
-- What the outbox still holds was written with the old one, which no consumer reads any more.
DELETE FROM kafka_outbox;
ALTER TABLE kafka_outbox ADD COLUMN type VARCHAR(255) NOT NULL;
ALTER TABLE kafka_outbox ADD COLUMN subject VARCHAR(255) NOT NULL;

-- The version of the role a row was built from, so an older event cannot overwrite a newer state.
-- A row from before is older than any version; iam-service announces every role again at startup.
ALTER TABLE role_permission_projection ADD COLUMN generation BIGINT NOT NULL DEFAULT -1;
ALTER TABLE role_permission_projection ADD COLUMN version BIGINT NOT NULL DEFAULT -1;
ALTER TABLE role_permission_projection ALTER COLUMN generation DROP DEFAULT;
ALTER TABLE role_permission_projection ALTER COLUMN version DROP DEFAULT;
