-- Whether a project wants a description with every entry of the work log. None did until now.
ALTER TABLE project ADD COLUMN work_log_description_required BOOLEAN NOT NULL DEFAULT FALSE;
