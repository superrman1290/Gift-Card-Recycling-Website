ALTER TABLE recovery_order ADD COLUMN submission_ip_hash CHAR(64) NULL;
ALTER TABLE recovery_order ADD COLUMN device_fingerprint_hash CHAR(64) NULL;

CREATE INDEX idx_recovery_order_submission_ip
    ON recovery_order (submission_ip_hash, user_id, submitted_at);
CREATE INDEX idx_recovery_order_device
    ON recovery_order (device_fingerprint_hash, user_id, submitted_at);
