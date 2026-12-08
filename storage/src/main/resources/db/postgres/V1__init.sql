-- HyperFactions schema V1 (PostgreSQL). Do not edit after release.
CREATE TABLE IF NOT EXISTS "${prefix}schema_version" (
    version INT NOT NULL PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    applied_at BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS "${prefix}factions" (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    name_lower VARCHAR(64) NOT NULL,
    tag VARCHAR(16) NOT NULL,
    description TEXT NOT NULL,
    color VARCHAR(32) NOT NULL,
    motd TEXT NOT NULL,
    leader_id VARCHAR(36) NOT NULL,
    home_world VARCHAR(128),
    home_x DOUBLE PRECISION,
    home_y DOUBLE PRECISION,
    home_z DOUBLE PRECISION,
    home_yaw REAL,
    home_pitch REAL,
    created_at BIGINT NOT NULL,
    open_flag BOOLEAN NOT NULL,
    power_boost DOUBLE PRECISION NOT NULL,
    shield_until BIGINT,
    level INT NOT NULL,
    experience BIGINT NOT NULL,
    tax_rate DECIMAL(19,2) NOT NULL,
    flags TEXT NOT NULL,
    version BIGINT NOT NULL
);
CREATE UNIQUE INDEX IF NOT EXISTS "${prefix}uq_factions_name_lower" ON "${prefix}factions" (name_lower);
CREATE INDEX IF NOT EXISTS "${prefix}idx_factions_leader" ON "${prefix}factions" (leader_id);

CREATE TABLE IF NOT EXISTS "${prefix}members" (
    faction_id VARCHAR(36) NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    last_known_name VARCHAR(64) NOT NULL,
    role VARCHAR(16) NOT NULL,
    joined_at BIGINT NOT NULL,
    last_seen BIGINT NOT NULL,
    power DOUBLE PRECISION NOT NULL,
    kills INT NOT NULL,
    deaths INT NOT NULL,
    quest_points BIGINT NOT NULL,
    PRIMARY KEY (faction_id, player_id)
);
CREATE UNIQUE INDEX IF NOT EXISTS "${prefix}uq_members_player" ON "${prefix}members" (player_id);
CREATE INDEX IF NOT EXISTS "${prefix}idx_members_faction" ON "${prefix}members" (faction_id);

CREATE TABLE IF NOT EXISTS "${prefix}claims" (
    world VARCHAR(128) NOT NULL,
    chunk_x INT NOT NULL,
    chunk_z INT NOT NULL,
    faction_id VARCHAR(36) NOT NULL,
    claimed_by VARCHAR(36),
    claimed_at BIGINT NOT NULL,
    flags TEXT NOT NULL,
    PRIMARY KEY (world, chunk_x, chunk_z)
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_claims_faction" ON "${prefix}claims" (faction_id);

CREATE TABLE IF NOT EXISTS "${prefix}relations" (
    faction_a VARCHAR(36) NOT NULL,
    faction_b VARCHAR(36) NOT NULL,
    relation VARCHAR(16) NOT NULL,
    since BIGINT NOT NULL,
    PRIMARY KEY (faction_a, faction_b)
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_relations_b" ON "${prefix}relations" (faction_b);

CREATE TABLE IF NOT EXISTS "${prefix}invites" (
    faction_id VARCHAR(36) NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    invited_by VARCHAR(36),
    created_at BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    PRIMARY KEY (faction_id, player_id)
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_invites_player" ON "${prefix}invites" (player_id);
CREATE INDEX IF NOT EXISTS "${prefix}idx_invites_expires" ON "${prefix}invites" (expires_at);

CREATE TABLE IF NOT EXISTS "${prefix}warps" (
    faction_id VARCHAR(36) NOT NULL,
    name VARCHAR(64) NOT NULL,
    world VARCHAR(128) NOT NULL,
    x DOUBLE PRECISION NOT NULL,
    y DOUBLE PRECISION NOT NULL,
    z DOUBLE PRECISION NOT NULL,
    yaw REAL NOT NULL,
    pitch REAL NOT NULL,
    password_hash VARCHAR(255),
    cost DECIMAL(19,2) NOT NULL,
    created_by VARCHAR(36),
    created_at BIGINT NOT NULL,
    PRIMARY KEY (faction_id, name)
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_warps_faction" ON "${prefix}warps" (faction_id);

CREATE TABLE IF NOT EXISTS "${prefix}homes" (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    faction_id VARCHAR(36) NOT NULL,
    name VARCHAR(64) NOT NULL,
    world VARCHAR(128) NOT NULL,
    x DOUBLE PRECISION NOT NULL,
    y DOUBLE PRECISION NOT NULL,
    z DOUBLE PRECISION NOT NULL,
    yaw REAL NOT NULL,
    pitch REAL NOT NULL,
    created_by VARCHAR(36),
    created_at BIGINT NOT NULL
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_homes_faction" ON "${prefix}homes" (faction_id);

CREATE TABLE IF NOT EXISTS "${prefix}bans" (
    faction_id VARCHAR(36) NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    banned_by VARCHAR(36),
    reason VARCHAR(255) NOT NULL,
    created_at BIGINT NOT NULL,
    expires_at BIGINT,
    PRIMARY KEY (faction_id, player_id)
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_bans_player" ON "${prefix}bans" (player_id);
CREATE INDEX IF NOT EXISTS "${prefix}idx_bans_expires" ON "${prefix}bans" (expires_at);

CREATE TABLE IF NOT EXISTS "${prefix}quest_progress" (
    owner_id VARCHAR(36) NOT NULL,
    quest_id VARCHAR(128) NOT NULL,
    state VARCHAR(16) NOT NULL,
    objectives TEXT NOT NULL,
    started_at BIGINT NOT NULL,
    completed_at BIGINT,
    claimed_at BIGINT,
    PRIMARY KEY (owner_id, quest_id)
);

CREATE TABLE IF NOT EXISTS "${prefix}faction_upgrades" (
    faction_id VARCHAR(36) NOT NULL,
    upgrade_id VARCHAR(64) NOT NULL,
    level INT NOT NULL,
    purchased_at BIGINT NOT NULL,
    PRIMARY KEY (faction_id, upgrade_id)
);

CREATE TABLE IF NOT EXISTS "${prefix}wars" (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    attacker_id VARCHAR(36) NOT NULL,
    defender_id VARCHAR(36) NOT NULL,
    state VARCHAR(16) NOT NULL,
    started_at BIGINT NOT NULL,
    ends_at BIGINT,
    attacker_score INT NOT NULL,
    defender_score INT NOT NULL,
    winner_id VARCHAR(36),
    reason TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_wars_attacker" ON "${prefix}wars" (attacker_id);
CREATE INDEX IF NOT EXISTS "${prefix}idx_wars_defender" ON "${prefix}wars" (defender_id);
CREATE INDEX IF NOT EXISTS "${prefix}idx_wars_state" ON "${prefix}wars" (state);

CREATE TABLE IF NOT EXISTS "${prefix}sieges" (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    war_id VARCHAR(36) NOT NULL,
    attacker_id VARCHAR(36) NOT NULL,
    defender_id VARCHAR(36) NOT NULL,
    world VARCHAR(128) NOT NULL,
    chunk_x INT NOT NULL,
    chunk_z INT NOT NULL,
    state VARCHAR(16) NOT NULL,
    started_at BIGINT NOT NULL,
    ends_at BIGINT,
    progress DOUBLE PRECISION NOT NULL
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_sieges_war" ON "${prefix}sieges" (war_id);
CREATE INDEX IF NOT EXISTS "${prefix}idx_sieges_state" ON "${prefix}sieges" (state);
CREATE INDEX IF NOT EXISTS "${prefix}idx_sieges_claim" ON "${prefix}sieges" (world, chunk_x, chunk_z);

CREATE TABLE IF NOT EXISTS "${prefix}economy_accounts" (
    account_type VARCHAR(16) NOT NULL,
    owner_id VARCHAR(64) NOT NULL,
    balance DECIMAL(19,2) NOT NULL,
    currency VARCHAR(16) NOT NULL,
    version BIGINT NOT NULL,
    PRIMARY KEY (account_type, owner_id)
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_accounts_currency" ON "${prefix}economy_accounts" (account_type, currency);

CREATE TABLE IF NOT EXISTS "${prefix}transactions" (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    account_type VARCHAR(16) NOT NULL,
    owner_id VARCHAR(64) NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    balance_after DECIMAL(19,2) NOT NULL,
    currency VARCHAR(16) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    actor_id VARCHAR(36),
    created_at BIGINT NOT NULL
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_transactions_account" ON "${prefix}transactions" (account_type, owner_id, created_at);

CREATE TABLE IF NOT EXISTS "${prefix}player_settings" (
    player_id VARCHAR(36) NOT NULL PRIMARY KEY,
    language VARCHAR(16) NOT NULL,
    map_enabled BOOLEAN NOT NULL,
    chat_channel VARCHAR(16) NOT NULL,
    claim_notifications BOOLEAN NOT NULL,
    quest_notifications BOOLEAN NOT NULL,
    spy BOOLEAN NOT NULL,
    updated_at BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS "${prefix}audit_log" (
    id BIGSERIAL PRIMARY KEY,
    actor_id VARCHAR(36),
    action VARCHAR(64) NOT NULL,
    target VARCHAR(128) NOT NULL,
    details TEXT NOT NULL,
    created_at BIGINT NOT NULL
);
CREATE INDEX IF NOT EXISTS "${prefix}idx_audit_created" ON "${prefix}audit_log" (created_at);
CREATE INDEX IF NOT EXISTS "${prefix}idx_audit_target" ON "${prefix}audit_log" (target);

CREATE TABLE IF NOT EXISTS "${prefix}faction_chests" (
    faction_id VARCHAR(36) NOT NULL PRIMARY KEY,
    chest_rows INT NOT NULL,
    items TEXT NOT NULL,
    updated_at BIGINT NOT NULL,
    version BIGINT NOT NULL
);
