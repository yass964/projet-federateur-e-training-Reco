ALTER TABLE users ADD COLUMN IF NOT EXISTS first_name VARCHAR(80);
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_name VARCHAR(80);

UPDATE users
SET first_name = COALESCE(NULLIF(BTRIM(first_name), ''), 'Candidat'),
    last_name = COALESCE(NULLIF(BTRIM(last_name), ''), 'Existant');

ALTER TABLE users ALTER COLUMN first_name SET NOT NULL;
ALTER TABLE users ALTER COLUMN last_name SET NOT NULL;
