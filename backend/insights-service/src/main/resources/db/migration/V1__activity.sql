-- The event id is the primary key, so receiving the same event twice changes nothing.
CREATE TABLE activity (
    id          uuid PRIMARY KEY,
    user_id     uuid        NOT NULL,
    type        text        NOT NULL,
    detail      text,
    occurred_at timestamptz NOT NULL
);

CREATE INDEX activity_user_idx ON activity (user_id, occurred_at DESC);
