-- A project is seen by its members only, and says what its tasks are estimated in.
ALTER TABLE project DROP COLUMN is_public;

ALTER TABLE project ADD COLUMN estimation_unit VARCHAR(16) NOT NULL DEFAULT 'STORY_POINTS';
ALTER TABLE project ALTER COLUMN estimation_unit DROP DEFAULT;
ALTER TABLE project ADD CONSTRAINT chk_project_estimation_unit CHECK (estimation_unit IN ('STORY_POINTS', 'TIME'));
