-- Run once against an existing database. Multiple NULL mobile numbers are allowed.
-- Check duplicates first; resolve any returned groups before applying the ALTER.
SELECT mobile_number, COUNT(*) AS user_count
FROM users
WHERE mobile_number IS NOT NULL
GROUP BY mobile_number
HAVING COUNT(*) > 1;

ALTER TABLE users
    ADD CONSTRAINT uk_users_mobile_number UNIQUE (mobile_number);
