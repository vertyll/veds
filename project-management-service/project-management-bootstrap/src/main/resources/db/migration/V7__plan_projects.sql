-- What a project is planned with: columns of the board in an order and with a
-- meaning, kinds of tasks, epics, sprints, estimates, links, and an order of the
-- tasks themselves.

-- ===============
-- Project module: the board's columns.
-- What an existing status stands for is not known, so each starts as TODO, in the
-- order they were made, until the project says otherwise.
ALTER TABLE project_status ADD COLUMN stage VARCHAR(16) NOT NULL DEFAULT 'TODO';
ALTER TABLE project_status ALTER COLUMN stage DROP DEFAULT;
ALTER TABLE project_status ADD CONSTRAINT chk_project_status_stage CHECK (stage IN ('TODO', 'IN_PROGRESS', 'DONE'));

ALTER TABLE project_status ADD COLUMN position INTEGER;
UPDATE project_status
SET position = ordered.position
FROM (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY project_id ORDER BY created_at, id) - 1 AS position
    FROM project_status
) ordered
WHERE project_status.id = ordered.id;
ALTER TABLE project_status ALTER COLUMN position SET NOT NULL;
ALTER TABLE project_status ADD CONSTRAINT chk_project_status_position_non_negative CHECK (position >= 0);

-- ===============
-- Task module: sprints
CREATE TABLE sprint (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    goal TEXT,
    starts_on DATE,
    ends_on DATE,
    state VARCHAR(16) NOT NULL,
    committed_points INTEGER,
    total_tasks INTEGER,
    completed_tasks INTEGER,
    total_points INTEGER,
    completed_points INTEGER,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT chk_sprint_state CHECK (state IN ('PLANNED', 'ACTIVE', 'COMPLETED')),
    CONSTRAINT chk_sprint_dates_in_order CHECK (ends_on >= starts_on),
    CONSTRAINT chk_sprint_started_has_dates CHECK (state = 'PLANNED' OR (starts_on IS NOT NULL AND ends_on IS NOT NULL))
);

CREATE INDEX idx_sprint_project_id_created_at ON sprint (project_id, created_at);
-- A project runs one sprint at a time, whoever starts two at once.
CREATE UNIQUE INDEX uk_sprint_project_id_active ON sprint (project_id) WHERE state = 'ACTIVE';

-- ===============
-- Task module: the plan of a task
ALTER TABLE task ADD COLUMN type VARCHAR(16) NOT NULL DEFAULT 'TASK';
ALTER TABLE task ALTER COLUMN type DROP DEFAULT;
ALTER TABLE task ADD COLUMN epic_id UUID;
ALTER TABLE task ADD COLUMN sprint_id UUID;
ALTER TABLE task ADD COLUMN story_points INTEGER;
ALTER TABLE task ADD COLUMN estimate_minutes INTEGER;
ALTER TABLE task ADD COLUMN due_date DATE;
ALTER TABLE task ADD COLUMN completed_at TIMESTAMPTZ;
ALTER TABLE task ADD COLUMN rank BIGINT;
-- The step TaskRank leaves between two neighbors.
UPDATE task SET rank = number::BIGINT * 65536;
ALTER TABLE task ALTER COLUMN rank SET NOT NULL;

ALTER TABLE task ADD CONSTRAINT chk_task_type CHECK (type IN ('TASK', 'STORY', 'BUG', 'EPIC'));
ALTER TABLE task ADD CONSTRAINT chk_task_epic_stands_alone CHECK (type <> 'EPIC' OR (epic_id IS NULL AND sprint_id IS NULL));
ALTER TABLE task ADD CONSTRAINT chk_task_story_points_non_negative CHECK (story_points >= 0);
ALTER TABLE task ADD CONSTRAINT chk_task_estimate_minutes_non_negative CHECK (estimate_minutes >= 0);
ALTER TABLE task ADD CONSTRAINT fk_task_epic FOREIGN KEY (epic_id) REFERENCES task (id) ON DELETE SET NULL;
ALTER TABLE task ADD CONSTRAINT fk_task_sprint FOREIGN KEY (sprint_id) REFERENCES sprint (id) ON DELETE SET NULL;

CREATE INDEX idx_task_project_id_rank ON task (project_id, rank);
CREATE INDEX idx_task_epic_id ON task (epic_id);
CREATE INDEX idx_task_sprint_id ON task (sprint_id);

-- ===============
-- Task module: links between tasks
CREATE TABLE task_link (
    id UUID PRIMARY KEY,
    source_id UUID NOT NULL,
    target_id UUID NOT NULL,
    type VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_task_link_source FOREIGN KEY (source_id) REFERENCES task (id) ON DELETE CASCADE,
    CONSTRAINT fk_task_link_target FOREIGN KEY (target_id) REFERENCES task (id) ON DELETE CASCADE,
    CONSTRAINT chk_task_link_type CHECK (type IN ('BLOCKS', 'DUPLICATES', 'RELATES_TO')),
    CONSTRAINT chk_task_link_not_to_itself CHECK (source_id <> target_id),
    CONSTRAINT uk_task_link_source_id_target_id_type UNIQUE (source_id, target_id, type)
);

CREATE INDEX idx_task_link_target_id ON task_link (target_id);

-- The time register of a project reads the entries of a period.
CREATE INDEX idx_task_work_log_worked_on ON task_work_log (worked_on);
