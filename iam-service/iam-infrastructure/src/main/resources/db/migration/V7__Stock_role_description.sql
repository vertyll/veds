-- An administrator writes the description of a project role, so it is plain text. The roles a service ships used to get
-- the key of a translation there, which nothing translates.
UPDATE role SET description = NULL WHERE description = 'iam.role.shipped.description';
