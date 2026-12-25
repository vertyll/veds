-- Whether nobody may reword a key's text, not even an administrator, such as the
-- terms of service. The service that declares the key decides, so the keys here
-- already stay open until it registers them again.
ALTER TABLE translation_key
    ADD COLUMN locked BOOLEAN NOT NULL DEFAULT FALSE;
