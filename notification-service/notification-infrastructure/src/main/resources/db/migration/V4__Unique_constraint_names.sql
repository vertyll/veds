-- Names every unique constraint and unique index as the database rule does,
-- uk_<table>_<column>[_<column>...], in place of the uq_ prefix and the names
-- that left out a column. Renaming a constraint renames its index too, and
-- touches no row.

ALTER TABLE processed_event
    RENAME CONSTRAINT uk_processed_event_event_id_consumer TO uk_processed_event_event_id_consumer_group;

ALTER TABLE notification_param
    RENAME CONSTRAINT uq_notification_param TO uk_notification_param_notification_id_param_key;

ALTER TABLE notification_muted_type
    RENAME CONSTRAINT uq_notification_muted_type TO uk_notification_muted_type_user_id_type;

ALTER TABLE notification_email_type
    RENAME CONSTRAINT uq_notification_email_type TO uk_notification_email_type_user_id_type;
