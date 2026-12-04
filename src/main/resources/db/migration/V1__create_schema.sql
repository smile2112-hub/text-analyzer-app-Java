CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(320) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE TABLE submissions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_submissions_user_created ON submissions(user_id, created_at DESC);

CREATE TABLE submission_items (
    id BIGSERIAL PRIMARY KEY,
    submission_id BIGINT NOT NULL REFERENCES submissions(id) ON DELETE CASCADE,
    item_position INTEGER NOT NULL CHECK (item_position BETWEEN 1 AND 10),
    content TEXT NOT NULL,
    word_count INTEGER NOT NULL CHECK (word_count BETWEEN 150 AND 250),
    CONSTRAINT uq_submission_item_position UNIQUE (submission_id, item_position)
);

CREATE TABLE analyses (
    id BIGSERIAL PRIMARY KEY,
    submission_id BIGINT NOT NULL UNIQUE REFERENCES submissions(id) ON DELETE CASCADE,
    analysis_text TEXT NOT NULL,
    word_count INTEGER NOT NULL CHECK (word_count BETWEEN 1 AND 100),
    model_used VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
