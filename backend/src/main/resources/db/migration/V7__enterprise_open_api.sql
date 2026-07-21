CREATE TABLE enterprise (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enterprise_no VARCHAR(64) NOT NULL,
    name VARCHAR(160) NOT NULL,
    unified_social_credit_code VARCHAR(32) NOT NULL,
    contact_name VARCHAR(64) NOT NULL,
    contact_mobile VARCHAR(32) NOT NULL,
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
    CONSTRAINT uk_enterprise_no UNIQUE (enterprise_no),
    CONSTRAINT uk_enterprise_credit_code UNIQUE (unified_social_credit_code),
    CONSTRAINT fk_enterprise_reviewer FOREIGN KEY (reviewed_by) REFERENCES sys_user (id)
);

CREATE INDEX idx_enterprise_status ON enterprise (status, submitted_at, deleted);

CREATE TABLE enterprise_member (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enterprise_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role_code VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_by BIGINT NOT NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_enterprise_member_user UNIQUE (user_id),
    CONSTRAINT fk_enterprise_member_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprise (id),
    CONSTRAINT fk_enterprise_member_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_enterprise_member_creator FOREIGN KEY (created_by) REFERENCES sys_user (id)
);

CREATE INDEX idx_enterprise_member_enterprise ON enterprise_member (enterprise_id, status);

CREATE TABLE enterprise_api_key (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enterprise_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    app_key VARCHAR(96) NOT NULL,
    secret_encrypted VARCHAR(1024) NOT NULL,
    secret_masked VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    last_used_at TIMESTAMP(3) NULL,
    created_by BIGINT NOT NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_enterprise_api_app_key UNIQUE (app_key),
    CONSTRAINT fk_enterprise_api_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprise (id),
    CONSTRAINT fk_enterprise_api_creator FOREIGN KEY (created_by) REFERENCES sys_user (id)
);

CREATE INDEX idx_enterprise_api_key_owner ON enterprise_api_key (enterprise_id, status);

CREATE TABLE enterprise_ip_whitelist (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enterprise_id BIGINT NOT NULL,
    ip_address VARCHAR(64) NOT NULL,
    remark VARCHAR(160) NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_enterprise_ip UNIQUE (enterprise_id, ip_address),
    CONSTRAINT fk_enterprise_ip_owner FOREIGN KEY (enterprise_id) REFERENCES enterprise (id),
    CONSTRAINT fk_enterprise_ip_creator FOREIGN KEY (created_by) REFERENCES sys_user (id)
);

CREATE TABLE enterprise_batch (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enterprise_id BIGINT NOT NULL,
    batch_no VARCHAR(80) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    file_hash CHAR(64) NULL,
    source_type VARCHAR(16) NOT NULL,
    status VARCHAR(32) NOT NULL,
    total_count INT NOT NULL,
    success_count INT NOT NULL,
    failed_count INT NOT NULL,
    total_face_value DECIMAL(18, 2) NOT NULL,
    estimated_amount DECIMAL(18, 2) NOT NULL,
    created_by BIGINT NULL,
    submitted_at TIMESTAMP(3) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_enterprise_batch_no UNIQUE (enterprise_id, batch_no),
    CONSTRAINT uk_enterprise_batch_idempotency UNIQUE (enterprise_id, idempotency_key),
    CONSTRAINT uk_enterprise_batch_file UNIQUE (enterprise_id, file_hash),
    CONSTRAINT fk_enterprise_batch_owner FOREIGN KEY (enterprise_id) REFERENCES enterprise (id),
    CONSTRAINT fk_enterprise_batch_creator FOREIGN KEY (created_by) REFERENCES sys_user (id)
);

CREATE INDEX idx_enterprise_batch_list ON enterprise_batch (enterprise_id, submitted_at, status);

CREATE TABLE enterprise_batch_item (
    id BIGINT NOT NULL AUTO_INCREMENT,
    batch_id BIGINT NOT NULL,
    row_no INT NOT NULL,
    product_id BIGINT NULL,
    product_code VARCHAR(64) NOT NULL,
    card_no_encrypted VARCHAR(1024) NULL,
    card_password_encrypted VARCHAR(1024) NULL,
    card_no_hash CHAR(64) NULL,
    card_no_masked VARCHAR(64) NULL,
    face_value DECIMAL(18, 2) NOT NULL,
    recovery_rate DECIMAL(8, 6) NULL,
    estimated_amount DECIMAL(18, 2) NULL,
    status VARCHAR(32) NOT NULL,
    failure_reason VARCHAR(255) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_enterprise_batch_row UNIQUE (batch_id, row_no),
    CONSTRAINT uk_enterprise_batch_card UNIQUE (card_no_hash),
    CONSTRAINT fk_enterprise_batch_item_batch FOREIGN KEY (batch_id) REFERENCES enterprise_batch (id),
    CONSTRAINT fk_enterprise_batch_item_product FOREIGN KEY (product_id) REFERENCES card_product (id)
);

CREATE INDEX idx_enterprise_batch_item_result ON enterprise_batch_item (batch_id, status);

CREATE TABLE enterprise_settlement (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enterprise_id BIGINT NOT NULL,
    batch_id BIGINT NOT NULL,
    settlement_no VARCHAR(64) NOT NULL,
    amount DECIMAL(18, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_enterprise_settlement_no UNIQUE (settlement_no),
    CONSTRAINT uk_enterprise_settlement_batch UNIQUE (batch_id),
    CONSTRAINT fk_enterprise_settlement_owner FOREIGN KEY (enterprise_id) REFERENCES enterprise (id),
    CONSTRAINT fk_enterprise_settlement_batch FOREIGN KEY (batch_id) REFERENCES enterprise_batch (id)
);

CREATE INDEX idx_enterprise_settlement_list ON enterprise_settlement (enterprise_id, created_at, status);

CREATE TABLE api_request_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    enterprise_id BIGINT NULL,
    api_key_id BIGINT NULL,
    app_key VARCHAR(96) NULL,
    request_method VARCHAR(16) NOT NULL,
    request_path VARCHAR(255) NOT NULL,
    request_ip VARCHAR(64) NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    response_status INT NOT NULL,
    result_code VARCHAR(64) NOT NULL,
    duration_ms BIGINT NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_api_log_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprise (id),
    CONSTRAINT fk_api_log_key FOREIGN KEY (api_key_id) REFERENCES enterprise_api_key (id)
);

CREATE INDEX idx_api_log_enterprise ON api_request_log (enterprise_id, created_at);

INSERT INTO sys_permission (code, name, resource_type, resource_value, http_method) VALUES
    ('enterprise:profile:read', '查看企业资料', 'API', '/api/v1/enterprise/profile', 'GET'),
    ('enterprise:member:manage', '管理企业成员', 'API', '/api/v1/enterprise/members', 'ALL'),
    ('enterprise:batch:manage', '管理企业批次', 'API', '/api/v1/enterprise/batches', 'ALL'),
    ('enterprise:api:manage', '管理企业开放接口', 'API', '/api/v1/enterprise/api-keys', 'ALL'),
    ('enterprise:settlement:read', '查看企业结算', 'API', '/api/v1/enterprise/settlements', 'GET'),
    ('admin:enterprise:review', '审核企业认证', 'API', '/api/v1/admin/enterprises', 'ALL');

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.code IN (
    'enterprise:profile:read', 'enterprise:member:manage', 'enterprise:batch:manage',
    'enterprise:api:manage', 'enterprise:settlement:read')
WHERE role.code = 'ENTERPRISE_ADMIN';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.code IN (
    'enterprise:profile:read', 'enterprise:batch:manage', 'enterprise:settlement:read')
WHERE role.code = 'ENTERPRISE_MEMBER';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.code = 'admin:enterprise:review'
WHERE role.code = 'PLATFORM_ADMIN';
