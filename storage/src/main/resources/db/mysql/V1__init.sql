-- HyperFactions schema V1 (MySQL/MariaDB). Do not edit after release.
CREATE TABLE IF NOT EXISTS `${prefix}schema_version` (
    version INT NOT NULL PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    applied_at BIGINT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}factions` (
    id VARCHAR(36) NOT NULL,
    name VARCHAR(64) NOT NULL,
    name_lower VARCHAR(64) NOT NULL,
    tag VARCHAR(16) NOT NULL,
    description TEXT NOT NULL,
    color VARCHAR(32) NOT NULL,
    motd TEXT NOT NULL,
    leader_id VARCHAR(36) NOT NULL,
    home_world VARCHAR(128) NULL,
    home_x DOUBLE NULL,
    home_y DOUBLE NULL,
    home_z DOUBLE NULL,
    home_yaw FLOAT NULL,
    home_pitch FLOAT NULL,
    created_at BIGINT NOT NULL,
    open_flag TINYINT(1) NOT NULL,
    power_boost DOUBLE NOT NULL,
    shield_until BIGINT NULL,
    level INT NOT NULL,
    experience BIGINT NOT NULL,
    tax_rate DECIMAL(19,2) NOT NULL,
    flags LONGTEXT NOT NULL,
    version BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY `${prefix}uq_factions_name_lower` (name_lower),
    KEY `${prefix}idx_factions_leader` (leader_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}members` (
    faction_id VARCHAR(36) NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    last_known_name VARCHAR(64) NOT NULL,
    role VARCHAR(16) NOT NULL,
    joined_at BIGINT NOT NULL,
    last_seen BIGINT NOT NULL,
    power DOUBLE NOT NULL,
    kills INT NOT NULL,
    deaths INT NOT NULL,
    quest_points BIGINT NOT NULL,
    PRIMARY KEY (faction_id, player_id),
    UNIQUE KEY `${prefix}uq_members_player` (player_id),
    KEY `${prefix}idx_members_faction` (faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}claims` (
    world VARCHAR(128) NOT NULL,
    chunk_x INT NOT NULL,
    chunk_z INT NOT NULL,
    faction_id VARCHAR(36) NOT NULL,
    claimed_by VARCHAR(36) NULL,
    claimed_at BIGINT NOT NULL,
    flags LONGTEXT NOT NULL,
    PRIMARY KEY (world, chunk_x, chunk_z),
    KEY `${prefix}idx_claims_faction` (faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}relations` (
    faction_a VARCHAR(36) NOT NULL,
    faction_b VARCHAR(36) NOT NULL,
    relation VARCHAR(16) NOT NULL,
    since BIGINT NOT NULL,
    PRIMARY KEY (faction_a, faction_b),
    KEY `${prefix}idx_relations_b` (faction_b)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}invites` (
    faction_id VARCHAR(36) NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    invited_by VARCHAR(36) NULL,
    created_at BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    PRIMARY KEY (faction_id, player_id),
    KEY `${prefix}idx_invites_player` (player_id),
    KEY `${prefix}idx_invites_expires` (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}warps` (
    faction_id VARCHAR(36) NOT NULL,
    name VARCHAR(64) NOT NULL,
    world VARCHAR(128) NOT NULL,
    x DOUBLE NOT NULL,
    y DOUBLE NOT NULL,
    z DOUBLE NOT NULL,
    yaw FLOAT NOT NULL,
    pitch FLOAT NOT NULL,
    password_hash VARCHAR(255) NULL,
    cost DECIMAL(19,2) NOT NULL,
    created_by VARCHAR(36) NULL,
    created_at BIGINT NOT NULL,
    PRIMARY KEY (faction_id, name),
    KEY `${prefix}idx_warps_faction` (faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}homes` (
    id VARCHAR(36) NOT NULL,
    faction_id VARCHAR(36) NOT NULL,
    name VARCHAR(64) NOT NULL,
    world VARCHAR(128) NOT NULL,
    x DOUBLE NOT NULL,
    y DOUBLE NOT NULL,
    z DOUBLE NOT NULL,
    yaw FLOAT NOT NULL,
    pitch FLOAT NOT NULL,
    created_by VARCHAR(36) NULL,
    created_at BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY `${prefix}idx_homes_faction` (faction_id),
    KEY `${prefix}idx_homes_name` (faction_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}bans` (
    faction_id VARCHAR(36) NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    banned_by VARCHAR(36) NULL,
    reason VARCHAR(255) NOT NULL,
    created_at BIGINT NOT NULL,
    expires_at BIGINT NULL,
    PRIMARY KEY (faction_id, player_id),
    KEY `${prefix}idx_bans_player` (player_id),
    KEY `${prefix}idx_bans_expires` (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}quest_progress` (
    owner_id VARCHAR(36) NOT NULL,
    quest_id VARCHAR(128) NOT NULL,
    state VARCHAR(16) NOT NULL,
    objectives LONGTEXT NOT NULL,
    started_at BIGINT NOT NULL,
    completed_at BIGINT NULL,
    claimed_at BIGINT NULL,
    PRIMARY KEY (owner_id, quest_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}faction_upgrades` (
    faction_id VARCHAR(36) NOT NULL,
    upgrade_id VARCHAR(64) NOT NULL,
    level INT NOT NULL,
    purchased_at BIGINT NOT NULL,
    PRIMARY KEY (faction_id, upgrade_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}wars` (
    id VARCHAR(36) NOT NULL,
    attacker_id VARCHAR(36) NOT NULL,
    defender_id VARCHAR(36) NOT NULL,
    state VARCHAR(16) NOT NULL,
    started_at BIGINT NOT NULL,
    ends_at BIGINT NULL,
    attacker_score INT NOT NULL,
    defender_score INT NOT NULL,
    winner_id VARCHAR(36) NULL,
    reason TEXT NOT NULL,
    PRIMARY KEY (id),
    KEY `${prefix}idx_wars_attacker` (attacker_id),
    KEY `${prefix}idx_wars_defender` (defender_id),
    KEY `${prefix}idx_wars_state` (state)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}sieges` (
    id VARCHAR(36) NOT NULL,
    war_id VARCHAR(36) NOT NULL,
    attacker_id VARCHAR(36) NOT NULL,
    defender_id VARCHAR(36) NOT NULL,
    world VARCHAR(128) NOT NULL,
    chunk_x INT NOT NULL,
    chunk_z INT NOT NULL,
    state VARCHAR(16) NOT NULL,
    started_at BIGINT NOT NULL,
    ends_at BIGINT NULL,
    progress DOUBLE NOT NULL,
    PRIMARY KEY (id),
    KEY `${prefix}idx_sieges_war` (war_id),
    KEY `${prefix}idx_sieges_state` (state),
    KEY `${prefix}idx_sieges_claim` (world, chunk_x, chunk_z)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}economy_accounts` (
    account_type VARCHAR(16) NOT NULL,
    owner_id VARCHAR(64) NOT NULL,
    balance DECIMAL(19,2) NOT NULL,
    currency VARCHAR(16) NOT NULL,
    version BIGINT NOT NULL,
    PRIMARY KEY (account_type, owner_id),
    KEY `${prefix}idx_accounts_currency` (account_type, currency)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}transactions` (
    id VARCHAR(36) NOT NULL,
    account_type VARCHAR(16) NOT NULL,
    owner_id VARCHAR(64) NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    balance_after DECIMAL(19,2) NOT NULL,
    currency VARCHAR(16) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    actor_id VARCHAR(36) NULL,
    created_at BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY `${prefix}idx_transactions_account` (account_type, owner_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}player_settings` (
    player_id VARCHAR(36) NOT NULL,
    language VARCHAR(16) NOT NULL,
    map_enabled TINYINT(1) NOT NULL,
    chat_channel VARCHAR(16) NOT NULL,
    claim_notifications TINYINT(1) NOT NULL,
    quest_notifications TINYINT(1) NOT NULL,
    spy TINYINT(1) NOT NULL,
    updated_at BIGINT NOT NULL,
    PRIMARY KEY (player_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}audit_log` (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_id VARCHAR(36) NULL,
    action VARCHAR(64) NOT NULL,
    target VARCHAR(128) NOT NULL,
    details LONGTEXT NOT NULL,
    created_at BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY `${prefix}idx_audit_created` (created_at),
    KEY `${prefix}idx_audit_target` (target)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `${prefix}faction_chests` (
    faction_id VARCHAR(36) NOT NULL,
    chest_rows INT NOT NULL,
    items LONGTEXT NOT NULL,
    updated_at BIGINT NOT NULL,
    version BIGINT NOT NULL,
    PRIMARY KEY (faction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
