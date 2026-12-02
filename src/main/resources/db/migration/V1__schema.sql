CREATE TABLE policy (
    code VARCHAR(32) NOT NULL,
    version INTEGER NOT NULL CHECK (version > 0),
    platform VARCHAR(40) NOT NULL,
    region VARCHAR(40) NOT NULL,
    source VARCHAR(500) NOT NULL,
    PRIMARY KEY (code, version)
);

CREATE TABLE grade (
    code VARCHAR(32) NOT NULL,
    version INTEGER NOT NULL,
    position INTEGER NOT NULL CHECK (position >= 0),
    label VARCHAR(16) NOT NULL,
    PRIMARY KEY (code, version, position),
    UNIQUE (code, version, label),
    FOREIGN KEY (code, version) REFERENCES policy (code, version)
);

CREATE TABLE rating_rule (
    code VARCHAR(32) NOT NULL,
    version INTEGER NOT NULL,
    descriptor VARCHAR(16) NOT NULL CHECK (descriptor IN ('VIOLENCE','LANGUAGE','FEAR','GAMBLING')),
    intensity VARCHAR(8) NOT NULL CHECK (intensity IN ('MILD','STRONG')),
    grade_position INTEGER NOT NULL,
    PRIMARY KEY (code, version, descriptor, intensity),
    FOREIGN KEY (code, version, grade_position) REFERENCES grade (code, version, position)
);

CREATE TABLE assessment (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    profile VARCHAR(32) NOT NULL,
    policy_version INTEGER NOT NULL,
    game VARCHAR(120) NOT NULL,
    build VARCHAR(40) NOT NULL,
    target VARCHAR(16) NOT NULL,
    minimum VARCHAR(16) NOT NULL,
    verdict VARCHAR(16) NOT NULL CHECK (verdict IN ('MATCH','ABOVE_TARGET','REVIEW')),
    snapshot CLOB NOT NULL,
    FOREIGN KEY (profile, policy_version, target) REFERENCES grade (code, version, label),
    FOREIGN KEY (profile, policy_version, minimum) REFERENCES grade (code, version, label)
);

CREATE INDEX assessment_history ON assessment (created_at DESC, id DESC);

