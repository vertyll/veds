-- Writes every key in camelCase, as the code does from this version on, so an
-- administrator's override stays with its text: interface.work_log.not_found
-- becomes interface.workLog.notFound. The value of an enumeration stands in a
-- key as the code writes it: interface.task.types.bug becomes
-- interface.task.types.BUG. Left alone, the renamed keys would come back as new
-- ones, without their overrides.
--
-- A key is the primary key its values refer to, so the renamed rows are written
-- first, then the values are moved to them, and the old rows go last.

CREATE TEMPORARY TABLE renamed_key ON COMMIT DROP AS
WITH split_key AS (
    SELECT k.translation_key AS old_key,
           coalesce(e.parts[1], k.translation_key) AS name,
           coalesce(upper(e.parts[2]), '') AS enum_value,
           coalesce(e.parts[3], '') AS rest
    FROM translation_key k
    LEFT JOIN LATERAL regexp_match(
        k.translation_key,
        '^(interface\.(?:notifications\.types|project\.estimation_units|project\.stages|task\.comment_visibilities|task\.link_types|task\.priorities|task\.types|work_log\.visibilities)\.)([a-z_]+)(.*)$'
    ) AS e (parts) ON TRUE
),
new_name AS (
    SELECT s.old_key,
           (SELECT string_agg(
                       CASE WHEN p.position = 1 THEN p.part ELSE upper(left(p.part, 1)) || substr(p.part, 2) END,
                       '' ORDER BY p.position
                   )
            FROM string_to_table(s.name, '_') WITH ORDINALITY AS p (part, position))
               || s.enum_value || s.rest AS new_key
    FROM split_key s
)
SELECT old_key, new_key
FROM new_name
WHERE new_key <> old_key;

INSERT INTO translation_key (translation_key, source_service, description, locked, created_at, updated_at)
SELECT r.new_key, k.source_service, k.description, k.locked, k.created_at, k.updated_at
FROM translation_key k
JOIN renamed_key r ON r.old_key = k.translation_key;

UPDATE translation_value v
SET translation_key = r.new_key
FROM renamed_key r
WHERE v.translation_key = r.old_key;

DELETE FROM translation_key k
USING renamed_key r
WHERE k.translation_key = r.old_key;

-- The newest change is the version readers compare their copy with, so it moves
-- on and nobody keeps the texts under their old keys.
UPDATE translation_value
SET updated_at = updated_at + INTERVAL '1 second';
