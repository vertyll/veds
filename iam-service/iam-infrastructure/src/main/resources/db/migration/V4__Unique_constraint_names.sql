-- Names every unique constraint and unique index as the database rule does,
-- uk_<table>_<column>[_<column>...], in place of the uq_ prefix and the names
-- that left out a column. Renaming a constraint renames its index too, and
-- touches no row.

ALTER TABLE processed_event
    RENAME CONSTRAINT uk_processed_event_event_id_consumer TO uk_processed_event_event_id_consumer_group;
