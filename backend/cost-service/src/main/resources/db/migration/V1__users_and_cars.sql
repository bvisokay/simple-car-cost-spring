CREATE TABLE users (
    id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    username      text        NOT NULL CONSTRAINT users_username_key UNIQUE,
    email         text        NOT NULL CONSTRAINT users_email_key UNIQUE,
    password_hash text        NOT NULL,
    annual_miles  integer     NOT NULL,
    useful_miles  integer     NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now()
);

-- Ranges are enforced by the API (Limits.java), so there is one place to change them.
CREATE TABLE cars (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    description text        NOT NULL,
    price       integer     NOT NULL,
    miles       integer     NOT NULL,
    link        text,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX cars_owner_idx ON cars (owner_id, created_at);
