CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    mfa_enabled BOOLEAN DEFAULT FALSE,
    mfa_secret VARCHAR(255),
    account_locked BOOLEAN DEFAULT FALSE,
    failed_login_attempts INTEGER DEFAULT 0,
    lockout_time TIMESTAMP,
    last_password_change TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_account_locked ON users(account_locked);
CREATE INDEX idx_users_enabled ON users(enabled);

COMMENT ON TABLE users IS 'User accounts with authentication and security details';
COMMENT ON COLUMN users.mfa_enabled IS 'Whether MFA/2FA is enabled for this user';
COMMENT ON COLUMN users.mfa_secret IS 'TOTP secret for MFA verification';
COMMENT ON COLUMN users.account_locked IS 'Whether account is locked due to failed attempts';
COMMENT ON COLUMN users.failed_login_attempts IS 'Counter for consecutive failed login attempts';
