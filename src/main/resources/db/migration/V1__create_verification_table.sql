CREATE TYPE verification_source AS ENUM ('FREE', 'PREMIUM');

CREATE TYPE verification_status as ENUM ('SUCCESS', 'NO_RESULTS', 'SERVICE_UNAVAILABLE');

CREATE TABLE IF NOT EXISTS verification (
    id BIGSERIAL NOT NULL PRIMARY KEY,
    verification_id UUID NOT NULL,
    query_text TEXT NOT NULL,
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    result JSONB,
    source verification_source,
    status verification_status NOT NULL,
    CONSTRAINT uk_verification_id UNIQUE (verification_id)
);

CREATE INDEX idx_verification_verification_id ON verification(verification_id);
CREATE INDEX idx_verification_timestamp ON verification(timestamp DESC);