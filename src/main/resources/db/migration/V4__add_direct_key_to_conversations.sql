-- The pair of users in a direct chat, smaller id first, like '7_42'.
ALTER TABLE conversations ADD COLUMN direct_key VARCHAR(50);

-- Fill it in for the chats that already exist.
UPDATE conversations c
SET direct_key = (
    SELECT min(m.user_id) || '_' || max(m.user_id)
    FROM conversation_members m
    WHERE m.conversation_id = c.id
)
WHERE c.type = 'DIRECT';

-- One direct chat per pair.
ALTER TABLE conversations ADD CONSTRAINT uk_conversations_direct_key UNIQUE (direct_key);

-- Direct chats must have a key, groups must not.
ALTER TABLE conversations ADD CONSTRAINT ck_conversations_direct_key
    CHECK ((type = 'DIRECT') = (direct_key IS NOT NULL));