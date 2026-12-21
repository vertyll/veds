-- Names every unique constraint and unique index as the database rule does,
-- uk_<table>_<column>[_<column>...], in place of the uq_ prefix and the names
-- that left out a column. Renaming a constraint renames its index too, and
-- touches no row.

ALTER TABLE processed_event
    RENAME CONSTRAINT uk_processed_event_event_id_consumer TO uk_processed_event_event_id_consumer_group;

ALTER INDEX uq_language_single_default RENAME TO uk_language_is_default;

ALTER TABLE translation_value
    RENAME CONSTRAINT uq_translation_value_key_language TO uk_translation_value_translation_key_language;
