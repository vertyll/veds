-- A comment is for everybody in the project, or only for the team. Those written before are for everybody.
ALTER TABLE task_comment ADD COLUMN visibility VARCHAR(16) NOT NULL DEFAULT 'PROJECT';
ALTER TABLE task_comment ALTER COLUMN visibility DROP DEFAULT;
ALTER TABLE task_comment ADD CONSTRAINT chk_task_comment_visibility CHECK (visibility IN ('PROJECT', 'TEAM'));
