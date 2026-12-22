-- The task module's tables no longer reference the project module's: each
-- module owns its tables, and a project, status, category or role is held by
-- id only. When a status or category is removed, the project module tells the
-- task module, which clears it from the tasks in the same transaction.
-- Projects are archived and roles are kept, so neither leaves a task behind.
ALTER TABLE task DROP CONSTRAINT fk_task_project;
ALTER TABLE task DROP CONSTRAINT fk_task_status;
ALTER TABLE task DROP CONSTRAINT fk_task_access_role;
ALTER TABLE task_category DROP CONSTRAINT fk_task_category_category;
