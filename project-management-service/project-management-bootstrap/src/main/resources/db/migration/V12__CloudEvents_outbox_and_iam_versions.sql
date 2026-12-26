-- A message now carries its CloudEvents type and subject, and its payload has a new schema.
-- What the outbox still holds was written with the old one, which no consumer reads any more.
DELETE FROM kafka_outbox;
ALTER TABLE kafka_outbox ADD COLUMN type VARCHAR(255) NOT NULL;
ALTER TABLE kafka_outbox ADD COLUMN subject VARCHAR(255) NOT NULL;

-- The version of the user or role a row was built from, so an older event cannot overwrite a newer
-- state. A user known only from a token has none, and a role from before is older than any version;
-- iam-service announces every role again at startup.
ALTER TABLE user_ref ADD COLUMN version BIGINT;
ALTER TABLE project_role ADD COLUMN iam_generation BIGINT NOT NULL DEFAULT -1;
ALTER TABLE project_role ADD COLUMN iam_version BIGINT NOT NULL DEFAULT -1;
ALTER TABLE project_role ALTER COLUMN iam_generation DROP DEFAULT;
ALTER TABLE project_role ALTER COLUMN iam_version DROP DEFAULT;
