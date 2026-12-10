-- =============================================================================
-- Social Network Friend Finder - MySQL Database Schema
-- =============================================================================
-- Run this script in MySQL 8.0+ (or MariaDB 10.6+):
--   mysql -u root -p < sql/schema.sql
-- =============================================================================

CREATE DATABASE IF NOT EXISTS social_friend_finder
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE social_friend_finder;

-- -----------------------------------------------------------------------------
-- 1. USERS TABLE
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id         BIGINT          NOT NULL AUTO_INCREMENT,
    full_name       VARCHAR(100)    NOT NULL,
    email           VARCHAR(150)    NOT NULL,
    username        VARCHAR(50)     NOT NULL,
    password_hash   VARCHAR(255)    NOT NULL,
    age             INT             NOT NULL,
    gender          VARCHAR(30)     NOT NULL,
    city            VARCHAR(100)    NOT NULL,
    interests       VARCHAR(500)    NOT NULL DEFAULT '',
    bio             VARCHAR(300)    NOT NULL DEFAULT '',
    profile_picture VARCHAR(255)    DEFAULT NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_users PRIMARY KEY (user_id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT chk_users_age CHECK (age BETWEEN 13 AND 120),
    INDEX idx_users_full_name (full_name),
    INDEX idx_users_city (city),
    INDEX idx_users_gender (gender),
    INDEX idx_users_age (age)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. FRIEND REQUESTS TABLE
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS friend_requests (
    request_id      BIGINT          NOT NULL AUTO_INCREMENT,
    sender_id       BIGINT          NOT NULL,
    receiver_id     BIGINT          NOT NULL,
    status          ENUM('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_friend_requests PRIMARY KEY (request_id),
    CONSTRAINT fk_fr_sender   FOREIGN KEY (sender_id)   REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_fr_receiver FOREIGN KEY (receiver_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT uq_fr_sender_receiver UNIQUE (sender_id, receiver_id),
    CONSTRAINT chk_fr_not_self CHECK (sender_id <> receiver_id),
    INDEX idx_fr_receiver_status (receiver_id, status),
    INDEX idx_fr_sender_status (sender_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. FRIENDSHIPS TABLE
-- Canonical ordering (user1_id < user2_id) prevents duplicate reverse rows.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS friendships (
    friendship_id   BIGINT          NOT NULL AUTO_INCREMENT,
    user1_id        BIGINT          NOT NULL,
    user2_id        BIGINT          NOT NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_friendships PRIMARY KEY (friendship_id),
    CONSTRAINT fk_fs_user1 FOREIGN KEY (user1_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_fs_user2 FOREIGN KEY (user2_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT uq_fs_pair  UNIQUE (user1_id, user2_id),
    CONSTRAINT chk_fs_order CHECK (user1_id < user2_id),
    INDEX idx_fs_user1 (user1_id),
    INDEX idx_fs_user2 (user2_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
