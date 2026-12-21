-- Names every unique constraint and unique index as the database rule does,
-- uk_<table>_<column>[_<column>...], in place of the uq_ prefix and the names
-- that left out a column. Renaming a constraint renames its index too, and
-- touches no row.

ALTER TABLE processed_event
    RENAME CONSTRAINT uk_processed_event_event_id_consumer TO uk_processed_event_event_id_consumer_group;

ALTER TABLE task RENAME CONSTRAINT uq_task_project_number TO uk_task_project_id_number;

ALTER TABLE task_category
    RENAME CONSTRAINT uq_task_category TO uk_task_category_task_id_category_id;

ALTER TABLE task_assignee RENAME CONSTRAINT uq_task_assignee TO uk_task_assignee_task_id_user_id;

ALTER TABLE task_attachment
    RENAME CONSTRAINT uq_task_attachment TO uk_task_attachment_task_id_attachment_id;

ALTER TABLE task_comment_attachment
    RENAME CONSTRAINT uq_task_comment_attachment TO uk_task_comment_attachment_comment_id_attachment_id;

ALTER TABLE project_category_ref_name
    RENAME CONSTRAINT uq_category_ref_name TO uk_project_category_ref_name_category_id_language;

ALTER TABLE project_status_ref_name
    RENAME CONSTRAINT uq_status_ref_name TO uk_project_status_ref_name_status_id_language;
