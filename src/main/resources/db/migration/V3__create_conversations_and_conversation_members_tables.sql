CREATE TABLE conversations
(
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type            VARCHAR(10) NOT NULL check (type IN ('DIRECT' , 'GROUP')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE conversation_members
(
    conversation_id BIGINT NOT NULL REFERENCES conversations (id) ON DELETE CASCADE ,
    user_id BIGINT NOT NULL REFERENCES users (id),
    joined_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (conversation_id , user_id)
);

CREATE INDEX idx_conversation_members_user_id ON conversation_members (user_id);