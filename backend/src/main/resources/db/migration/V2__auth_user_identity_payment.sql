ALTER TABLE sys_user ADD COLUMN nickname VARCHAR(64) NULL;
ALTER TABLE sys_user ADD COLUMN last_login_at TIMESTAMP(3) NULL;
ALTER TABLE sys_user ADD COLUMN password_updated_at TIMESTAMP(3) NULL;

CREATE INDEX idx_sys_user_status ON sys_user (status, deleted);

CREATE TABLE auth_refresh_token (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at TIMESTAMP(3) NOT NULL,
    revoked_at TIMESTAMP(3) NULL,
    replaced_by_token_hash CHAR(64) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_auth_refresh_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_auth_refresh_token_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_auth_refresh_token_user_active
    ON auth_refresh_token (user_id, revoked_at, expires_at);

CREATE TABLE user_identity_verification (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    real_name VARCHAR(64) NOT NULL,
    id_card_no_encrypted VARCHAR(512) NOT NULL,
    id_card_no_masked VARCHAR(64) NOT NULL,
    id_card_front_file_id BIGINT NULL,
    id_card_back_file_id BIGINT NULL,
    status VARCHAR(32) NOT NULL,
    reject_reason VARCHAR(255) NULL,
    reviewed_by BIGINT NULL,
    submitted_at TIMESTAMP(3) NOT NULL,
    reviewed_at TIMESTAMP(3) NULL,
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_user_identity_user UNIQUE (user_id),
    CONSTRAINT fk_user_identity_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_user_identity_reviewer FOREIGN KEY (reviewed_by) REFERENCES sys_user (id)
);

CREATE INDEX idx_user_identity_status
    ON user_identity_verification (status, submitted_at);

CREATE TABLE user_payment_account (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    account_type VARCHAR(32) NOT NULL,
    account_name VARCHAR(64) NOT NULL,
    account_no_encrypted VARCHAR(512) NOT NULL,
    account_no_hash CHAR(64) NOT NULL,
    account_no_masked VARCHAR(128) NOT NULL,
    is_default TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_user_payment_account_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_user_payment_account_user
    ON user_payment_account (user_id, deleted, is_default);
CREATE INDEX idx_user_payment_account_hash
    ON user_payment_account (user_id, account_no_hash, deleted);

INSERT INTO sys_permission (code, name, resource_type, resource_value, http_method) VALUES
    ('user:profile:read', '查看个人资料', 'API', '/api/v1/users/me', 'GET'),
    ('user:identity:write', '提交实名认证', 'API', '/api/v1/users/me/identity', 'POST'),
    ('user:payment-account:manage', '管理收款账户', 'API', '/api/v1/users/me/payment-accounts', 'ALL'),
    ('admin:identity:review', '审核实名认证', 'API', '/api/v1/admin/identity-verifications', 'ALL');

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission
    ON permission.code IN ('user:profile:read', 'user:identity:write', 'user:payment-account:manage')
WHERE role.code = 'USER';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.code = 'admin:identity:review'
WHERE role.code = 'PLATFORM_ADMIN';
