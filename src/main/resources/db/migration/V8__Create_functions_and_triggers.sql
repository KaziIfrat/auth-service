-- Function to automatically update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
RETURN NEW;
END;
$$ language 'plpgsql';

-- Trigger for users table
CREATE TRIGGER update_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- Function to clean up expired refresh tokens
CREATE OR REPLACE FUNCTION cleanup_expired_tokens()
RETURNS void AS $$
BEGIN
DELETE FROM refresh_tokens
WHERE expiry_date < CURRENT_TIMESTAMP;
END;
$$ LANGUAGE plpgsql;

-- Function to log authentication events
CREATE OR REPLACE FUNCTION log_auth_event(
    p_user_id BIGINT,
    p_username VARCHAR(50),
    p_action VARCHAR(100),
    p_ip_address VARCHAR(45),
    p_status VARCHAR(20),
    p_details TEXT DEFAULT NULL
)
RETURNS void AS $$
BEGIN
INSERT INTO audit_logs (user_id, username, action, ip_address, status, details)
VALUES (p_user_id, p_username, p_action, p_ip_address, p_status, p_details);
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION update_updated_at_column() IS 'Auto-update updated_at timestamp on row modification';
COMMENT ON FUNCTION cleanup_expired_tokens() IS 'Remove expired refresh tokens from database';
COMMENT ON FUNCTION log_auth_event IS 'Helper function to log authentication events';
