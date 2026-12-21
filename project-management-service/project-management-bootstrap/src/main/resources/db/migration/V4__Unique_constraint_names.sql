-- Names every unique constraint and unique index as the database rule does,
-- uk_<table>_<column>[_<column>...], in place of the uq_ prefix and the names
-- that left out a column. Renaming a constraint renames its index too, and
-- touches no row.

ALTER TABLE processed_event
    RENAME CONSTRAINT uk_processed_event_event_id_consumer TO uk_processed_event_event_id_consumer_group;

ALTER TABLE saga_step RENAME CONSTRAINT uk_saga_step TO uk_saga_step_saga_id_step_name;

ALTER TABLE project_type_translation
    RENAME CONSTRAINT uq_project_type_translation TO uk_project_type_translation_project_type_id_language;

ALTER TABLE project_role_permission
    RENAME CONSTRAINT uq_project_role_permission TO uk_project_role_permission_project_role_id_permission;

ALTER TABLE project_role_translation
    RENAME CONSTRAINT uq_project_role_translation TO uk_project_role_translation_project_role_id_language;

ALTER TABLE project_category_translation
    RENAME CONSTRAINT uq_project_category_translation TO uk_project_category_translation_project_category_id_language;

ALTER TABLE project_status_translation
    RENAME CONSTRAINT uq_project_status_translation TO uk_project_status_translation_project_status_id_language;

ALTER TABLE project_member
    RENAME CONSTRAINT uq_project_member_project_user TO uk_project_member_project_id_user_id;

ALTER INDEX uq_project_invitation_pending RENAME TO uk_project_invitation_project_id_invitee_email_pending;
