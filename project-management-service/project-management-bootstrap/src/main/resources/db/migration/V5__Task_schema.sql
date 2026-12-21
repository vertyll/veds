-- The task module's schema. Tasks belong to a project of this service, so they
-- reference its project, statuses, categories and roles directly: deleting a
-- status clears it on its tasks and deleting a category drops it from them,
-- in the same transaction. Users and files are owned by other services and are
-- referenced by id only.
--
-- Identifiers are UUIDs assigned by the domain: an aggregate needs its id before
-- the transaction commits so outbox events can reference it.

-- ===============
-- Aggregate root
CREATE TABLE task (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    number INTEGER NOT NULL,
    name TEXT NOT NULL,
    description TEXT,
    price_estimation INTEGER NOT NULL DEFAULT 0,
    worked_minutes INTEGER NOT NULL DEFAULT 0,
    priority VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    status_id UUID,
    access_role_id UUID,
    created_by UUID NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    version BIGINT,
    CONSTRAINT fk_task_project FOREIGN KEY (project_id) REFERENCES project (id) ON DELETE CASCADE,
    CONSTRAINT fk_task_status FOREIGN KEY (status_id) REFERENCES project_status (id) ON DELETE SET NULL,
    CONSTRAINT fk_task_access_role FOREIGN KEY (access_role_id) REFERENCES project_role (id) ON DELETE SET NULL,
    CONSTRAINT chk_task_price_estimation_non_negative CHECK (price_estimation >= 0),
    CONSTRAINT chk_task_worked_minutes_non_negative CHECK (worked_minutes >= 0),
    CONSTRAINT uk_task_project_id_number UNIQUE (project_id, number)
);

-- The board is always filtered by project and almost always by active-only,
-- so the composite index is what the list query uses.
CREATE INDEX idx_task_project_id_is_active_created_at ON task (project_id, is_active, created_at DESC);
CREATE INDEX idx_task_status_id ON task (status_id);
CREATE INDEX idx_task_access_role_id ON task (access_role_id);
CREATE INDEX idx_task_created_by ON task (created_by);
CREATE INDEX idx_task_is_active ON task (is_active);

-- ===============
-- Element collections
CREATE TABLE task_category (
    task_id UUID NOT NULL,
    category_id UUID NOT NULL,
    CONSTRAINT fk_task_category_task FOREIGN KEY (task_id) REFERENCES task (id) ON DELETE CASCADE,
    CONSTRAINT fk_task_category_category FOREIGN KEY (category_id) REFERENCES project_category (id) ON DELETE CASCADE,
    CONSTRAINT uk_task_category_task_id_category_id UNIQUE (task_id, category_id)
);

CREATE INDEX idx_task_category_category_id ON task_category (category_id);

-- Users live in iam; user_ref is a projection that may arrive after the
-- assignment, so the assignee is referenced by id only.
CREATE TABLE task_assignee (
    task_id UUID NOT NULL,
    user_id UUID NOT NULL,
    CONSTRAINT fk_task_assignee_task FOREIGN KEY (task_id) REFERENCES task (id) ON DELETE CASCADE,
    CONSTRAINT uk_task_assignee_task_id_user_id UNIQUE (task_id, user_id)
);

CREATE INDEX idx_task_assignee_user_id ON task_assignee (user_id);

-- Files attached to a task itself, as opposed to a comment. The file records
-- live in file-service's database; the `file-deleted` event removes the
-- reference here rather than leaving a broken download behind.
CREATE TABLE task_attachment (
    task_id UUID NOT NULL,
    attachment_id UUID NOT NULL,
    CONSTRAINT fk_task_attachment_task FOREIGN KEY (task_id) REFERENCES task (id) ON DELETE CASCADE,
    CONSTRAINT uk_task_attachment_task_id_attachment_id UNIQUE (task_id, attachment_id)
);

CREATE INDEX idx_task_attachment_attachment_id ON task_attachment (attachment_id);

-- ===============
-- Comments
CREATE TABLE task_comment (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL,
    author_id UUID NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    version BIGINT,
    CONSTRAINT fk_task_comment_task FOREIGN KEY (task_id) REFERENCES task (id) ON DELETE CASCADE
);

CREATE INDEX idx_task_comment_task_id ON task_comment (task_id);
CREATE INDEX idx_task_comment_author_id ON task_comment (author_id);

CREATE TABLE task_comment_attachment (
    comment_id UUID NOT NULL,
    attachment_id UUID NOT NULL,
    CONSTRAINT fk_task_comment_attachment_comment FOREIGN KEY (comment_id) REFERENCES task_comment (id) ON DELETE CASCADE,
    CONSTRAINT uk_task_comment_attachment_comment_id_attachment_id UNIQUE (comment_id, attachment_id)
);

CREATE INDEX idx_task_comment_attachment_attachment_id ON task_comment_attachment (attachment_id);

-- ===============
-- Work log. task.worked_minutes holds the sum of these entries; it is never
-- typed in by hand, so the two cannot disagree. A hidden entry is readable by
-- its author and by whoever holds the permission to read hidden entries.
CREATE TABLE task_work_log (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL,
    author_id UUID NOT NULL,
    minutes INTEGER NOT NULL,
    worked_on DATE NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_task_work_log_task FOREIGN KEY (task_id) REFERENCES task (id) ON DELETE CASCADE,
    CONSTRAINT chk_task_work_log_minutes_within_a_day CHECK (minutes > 0 AND minutes <= 1440)
);

CREATE INDEX idx_task_work_log_task_id_worked_on ON task_work_log (task_id, worked_on);
CREATE INDEX idx_task_work_log_author_id ON task_work_log (author_id);
