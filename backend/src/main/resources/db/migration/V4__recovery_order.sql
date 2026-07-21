CREATE TABLE idempotency_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    business_type VARCHAR(64) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    owner_id BIGINT NOT NULL,
    request_hash CHAR(64) NOT NULL,
    resource_type VARCHAR(64) NULL,
    resource_id BIGINT NULL,
    status VARCHAR(32) NOT NULL,
    expires_at TIMESTAMP(3) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_idempotency_business_key UNIQUE (business_type, idempotency_key),
    CONSTRAINT fk_idempotency_owner FOREIGN KEY (owner_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_idempotency_owner
    ON idempotency_record (owner_id, business_type, created_at);
CREATE INDEX idx_idempotency_expiration
    ON idempotency_record (status, expires_at);

CREATE TABLE recovery_order (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL,
    user_id BIGINT NOT NULL,
    quote_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    denomination_id BIGINT NOT NULL,
    payment_account_id BIGINT NOT NULL,
    face_value DECIMAL(18, 2) NOT NULL,
    quantity INT NOT NULL,
    total_face_value DECIMAL(18, 2) NOT NULL,
    recovery_rate DECIMAL(8, 6) NOT NULL,
    estimated_amount DECIMAL(18, 2) NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    source_description VARCHAR(500) NULL,
    status VARCHAR(32) NOT NULL,
    submitted_at TIMESTAMP(3) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_recovery_order_no UNIQUE (order_no),
    CONSTRAINT uk_recovery_order_quote UNIQUE (quote_id),
    CONSTRAINT fk_recovery_order_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_recovery_order_quote FOREIGN KEY (quote_id) REFERENCES card_quote (id),
    CONSTRAINT fk_recovery_order_product FOREIGN KEY (product_id) REFERENCES card_product (id),
    CONSTRAINT fk_recovery_order_denomination FOREIGN KEY (denomination_id) REFERENCES card_denomination (id),
    CONSTRAINT fk_recovery_order_payment FOREIGN KEY (payment_account_id) REFERENCES user_payment_account (id)
);

CREATE INDEX idx_recovery_order_user
    ON recovery_order (user_id, submitted_at, deleted);
CREATE INDEX idx_recovery_order_admin
    ON recovery_order (status, product_id, submitted_at, deleted);

CREATE TABLE recovery_order_card (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    card_no_encrypted VARCHAR(1024) NOT NULL,
    card_password_encrypted VARCHAR(1024) NOT NULL,
    card_no_hash CHAR(64) NOT NULL,
    card_no_masked VARCHAR(64) NOT NULL,
    face_value DECIMAL(18, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_recovery_order_card_hash UNIQUE (card_no_hash),
    CONSTRAINT fk_recovery_order_card_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_recovery_order_card_product FOREIGN KEY (product_id) REFERENCES card_product (id)
);

CREATE INDEX idx_recovery_order_card_order
    ON recovery_order_card (order_id, status, deleted);

CREATE TABLE order_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    old_status VARCHAR(32) NULL,
    new_status VARCHAR(32) NOT NULL,
    operation_type VARCHAR(64) NOT NULL,
    operator_type VARCHAR(32) NOT NULL,
    operator_id BIGINT NULL,
    remark VARCHAR(500) NULL,
    request_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_order_status_history_order FOREIGN KEY (order_id) REFERENCES recovery_order (id)
);

CREATE INDEX idx_order_status_history_order
    ON order_status_history (order_id, created_at);

CREATE TABLE card_verify_task (
    id BIGINT NOT NULL AUTO_INCREMENT,
    task_no VARCHAR(64) NOT NULL,
    message_id VARCHAR(64) NOT NULL,
    order_id BIGINT NOT NULL,
    order_card_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    publish_attempts INT NOT NULL DEFAULT 0,
    published_at TIMESTAMP(3) NULL,
    last_error VARCHAR(500) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_card_verify_task_no UNIQUE (task_no),
    CONSTRAINT uk_card_verify_message_id UNIQUE (message_id),
    CONSTRAINT uk_card_verify_order_card UNIQUE (order_card_id),
    CONSTRAINT fk_card_verify_task_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_card_verify_task_card FOREIGN KEY (order_card_id) REFERENCES recovery_order_card (id)
);

CREATE INDEX idx_card_verify_task_pending
    ON card_verify_task (status, created_at);
CREATE INDEX idx_card_verify_task_order
    ON card_verify_task (order_id, status);

INSERT INTO sys_permission (code, name, resource_type, resource_value, http_method) VALUES
    ('order:create', '创建回收订单', 'API', '/api/v1/users/me/orders', 'POST'),
    ('order:read', '查看本人回收订单', 'API', '/api/v1/users/me/orders', 'GET'),
    ('admin:order:read', '查看平台回收订单', 'API', '/api/v1/admin/orders', 'GET');

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission
    ON permission.code IN ('order:create', 'order:read')
WHERE role.code = 'USER';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission
    ON permission.code = 'admin:order:read'
WHERE role.code = 'PLATFORM_ADMIN';
