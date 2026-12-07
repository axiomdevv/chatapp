UPDATE users SET email = lower(email);

CREATE UNIQUE INDEX uk_users_username_lower ON users (lower(username));

ALTER TABLE users ADD CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email));