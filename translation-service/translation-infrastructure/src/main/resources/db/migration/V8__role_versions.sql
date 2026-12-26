-- The version of the role a row was built from, so an older event cannot overwrite a newer state.
-- A row from before is older than any version; iam-service announces every role again at startup.
ALTER TABLE role_permission_projection ADD COLUMN generation BIGINT NOT NULL DEFAULT -1;
ALTER TABLE role_permission_projection ADD COLUMN version BIGINT NOT NULL DEFAULT -1;
ALTER TABLE role_permission_projection ALTER COLUMN generation DROP DEFAULT;
ALTER TABLE role_permission_projection ALTER COLUMN version DROP DEFAULT;
