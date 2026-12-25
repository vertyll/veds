-- The default an override was written against: once the service ships another one,
-- the override is outdated. The defaults that changed before are not known, so an
-- override made earlier starts from the present one, and one that says the same as
-- its default is none.
ALTER TABLE translation_value
    ADD COLUMN overridden_default TEXT;

UPDATE translation_value
SET override_value = NULL
WHERE override_value = default_value;

UPDATE translation_value
SET overridden_default = default_value
WHERE override_value IS NOT NULL;
