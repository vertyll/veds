-- price_estimation was never a price: it held an estimated time in hundredths of an hour,
-- and was shown as hours and minutes. It moves to estimate_minutes, which says so.
UPDATE task
SET estimate_minutes = ROUND(price_estimation * 0.6)
WHERE price_estimation > 0 AND estimate_minutes IS NULL;

-- A project that estimated in time goes on doing so.
UPDATE project
SET estimation_unit = 'TIME'
WHERE EXISTS (SELECT 1 FROM task WHERE task.project_id = project.id AND task.price_estimation > 0);

ALTER TABLE task DROP COLUMN price_estimation;
