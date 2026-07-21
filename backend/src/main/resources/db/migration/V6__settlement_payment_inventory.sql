CREATE TABLE settlement_order (
    id BIGINT NOT NULL AUTO_INCREMENT,
    settlement_no VARCHAR(64) NOT NULL,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    payment_account_id BIGINT NOT NULL,
    payment_account_type VARCHAR(32) NOT NULL,
    payment_account_masked VARCHAR(128) NOT NULL,
    amount DECIMAL(18, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    failure_code VARCHAR(64) NULL,
    failure_reason VARCHAR(500) NULL,
    paid_at TIMESTAMP(3) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_settlement_no UNIQUE (settlement_no),
    CONSTRAINT uk_settlement_order UNIQUE (order_id),
    CONSTRAINT fk_settlement_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_settlement_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_settlement_payment_account FOREIGN KEY (payment_account_id) REFERENCES user_payment_account (id)
);

CREATE INDEX idx_settlement_status
    ON settlement_order (status, created_at);
CREATE INDEX idx_settlement_user
    ON settlement_order (user_id, created_at);

CREATE TABLE settlement_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    settlement_id BIGINT NOT NULL,
    old_status VARCHAR(32) NULL,
    new_status VARCHAR(32) NOT NULL,
    operation_type VARCHAR(64) NOT NULL,
    operator_type VARCHAR(32) NOT NULL,
    operator_id BIGINT NULL,
    remark VARCHAR(500) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_settlement_history FOREIGN KEY (settlement_id) REFERENCES settlement_order (id)
);

CREATE INDEX idx_settlement_history
    ON settlement_status_history (settlement_id, created_at);

CREATE TABLE payment_request (
    id BIGINT NOT NULL AUTO_INCREMENT,
    payment_no VARCHAR(64) NOT NULL,
    settlement_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    amount DECIMAL(18, 2) NOT NULL,
    provider VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    provider_transaction_no VARCHAR(128) NULL,
    provider_status VARCHAR(64) NULL,
    failure_code VARCHAR(64) NULL,
    failure_reason VARCHAR(500) NULL,
    requested_at TIMESTAMP(3) NOT NULL,
    completed_at TIMESTAMP(3) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_payment_no UNIQUE (payment_no),
    CONSTRAINT uk_payment_idempotency UNIQUE (settlement_id, idempotency_key),
    CONSTRAINT fk_payment_settlement FOREIGN KEY (settlement_id) REFERENCES settlement_order (id),
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_payment_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_payment_settlement_status
    ON payment_request (settlement_id, status, created_at);
CREATE INDEX idx_payment_status
    ON payment_request (status, requested_at);

CREATE TABLE payment_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    payment_request_id BIGINT NOT NULL,
    old_status VARCHAR(32) NULL,
    new_status VARCHAR(32) NOT NULL,
    provider_status VARCHAR(64) NULL,
    failure_code VARCHAR(64) NULL,
    remark VARCHAR(500) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_payment_history FOREIGN KEY (payment_request_id) REFERENCES payment_request (id)
);

CREATE INDEX idx_payment_history
    ON payment_status_history (payment_request_id, created_at);

CREATE TABLE financial_transaction (
    id BIGINT NOT NULL AUTO_INCREMENT,
    transaction_no VARCHAR(64) NOT NULL,
    settlement_id BIGINT NOT NULL,
    payment_request_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    transaction_type VARCHAR(32) NOT NULL,
    direction VARCHAR(16) NOT NULL,
    amount DECIMAL(18, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    provider_transaction_no VARCHAR(128) NULL,
    occurred_at TIMESTAMP(3) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_financial_transaction_no UNIQUE (transaction_no),
    CONSTRAINT uk_financial_payment UNIQUE (payment_request_id),
    CONSTRAINT fk_financial_settlement FOREIGN KEY (settlement_id) REFERENCES settlement_order (id),
    CONSTRAINT fk_financial_payment FOREIGN KEY (payment_request_id) REFERENCES payment_request (id),
    CONSTRAINT fk_financial_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_financial_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_financial_order
    ON financial_transaction (order_id, occurred_at);
CREATE INDEX idx_financial_status
    ON financial_transaction (status, occurred_at);

CREATE TABLE reconciliation_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reconciliation_no VARCHAR(64) NOT NULL,
    settlement_id BIGINT NOT NULL,
    payment_request_id BIGINT NOT NULL,
    expected_amount DECIMAL(18, 2) NOT NULL,
    actual_amount DECIMAL(18, 2) NOT NULL,
    difference_amount DECIMAL(18, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    checked_at TIMESTAMP(3) NOT NULL,
    remark VARCHAR(500) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_reconciliation_no UNIQUE (reconciliation_no),
    CONSTRAINT uk_reconciliation_settlement UNIQUE (settlement_id),
    CONSTRAINT fk_reconciliation_settlement FOREIGN KEY (settlement_id) REFERENCES settlement_order (id),
    CONSTRAINT fk_reconciliation_payment FOREIGN KEY (payment_request_id) REFERENCES payment_request (id)
);

CREATE INDEX idx_reconciliation_status
    ON reconciliation_record (status, checked_at);

CREATE TABLE card_inventory (
    id BIGINT NOT NULL AUTO_INCREMENT,
    inventory_no VARCHAR(64) NOT NULL,
    order_id BIGINT NOT NULL,
    order_card_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    face_value DECIMAL(18, 2) NOT NULL,
    acquisition_cost DECIMAL(18, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    acquired_at TIMESTAMP(3) NOT NULL,
    locked_at TIMESTAMP(3) NULL,
    sold_at TIMESTAMP(3) NULL,
    invalid_at TIMESTAMP(3) NULL,
    expired_at TIMESTAMP(3) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_inventory_no UNIQUE (inventory_no),
    CONSTRAINT uk_inventory_order_card UNIQUE (order_card_id),
    CONSTRAINT fk_inventory_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_inventory_order_card FOREIGN KEY (order_card_id) REFERENCES recovery_order_card (id),
    CONSTRAINT fk_inventory_product FOREIGN KEY (product_id) REFERENCES card_product (id)
);

CREATE INDEX idx_inventory_status
    ON card_inventory (status, product_id, acquired_at);
CREATE INDEX idx_inventory_order
    ON card_inventory (order_id, status);

CREATE TABLE inventory_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    inventory_id BIGINT NOT NULL,
    old_status VARCHAR(32) NULL,
    new_status VARCHAR(32) NOT NULL,
    operation_type VARCHAR(64) NOT NULL,
    operator_type VARCHAR(32) NOT NULL,
    operator_id BIGINT NULL,
    remark VARCHAR(500) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_inventory_history FOREIGN KEY (inventory_id) REFERENCES card_inventory (id)
);

CREATE INDEX idx_inventory_history
    ON inventory_status_history (inventory_id, created_at);

INSERT INTO sys_permission (code, name, resource_type, resource_value, http_method) VALUES
    ('user:settlement:read', '查看本人结算结果', 'API', '/api/v1/users/me/orders/{orderId}/settlement', 'GET'),
    ('admin:settlement:read', '查看结算与支付', 'API', '/api/v1/admin/settlements', 'GET'),
    ('admin:settlement:create', '创建结算单', 'API', '/api/v1/admin/settlements', 'POST'),
    ('admin:payment:create', '发起模拟支付', 'API', '/api/v1/admin/settlements/{settlementId}/payments', 'POST'),
    ('admin:reconciliation:read', '查看基础对账', 'API', '/api/v1/admin/reconciliations', 'GET'),
    ('admin:inventory:read', '查看卡券库存', 'API', '/api/v1/admin/inventory', 'GET'),
    ('admin:inventory:manage', '管理卡券库存状态', 'API', '/api/v1/admin/inventory/{inventoryId}/status', 'PATCH')
ON DUPLICATE KEY UPDATE name = VALUES(name), resource_value = VALUES(resource_value), http_method = VALUES(http_method);

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.code = 'user:settlement:read'
WHERE role.code = 'USER'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_permission existing
      WHERE existing.role_id = role.id AND existing.permission_id = permission.id
  );

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission
    ON permission.code IN (
        'admin:settlement:read', 'admin:settlement:create',
        'admin:payment:create', 'admin:reconciliation:read')
WHERE role.code IN ('PLATFORM_ADMIN', 'FINANCE_ADMIN')
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_permission existing
      WHERE existing.role_id = role.id AND existing.permission_id = permission.id
  );

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission
    ON permission.code IN ('admin:inventory:read', 'admin:inventory:manage')
WHERE role.code = 'PLATFORM_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_permission existing
      WHERE existing.role_id = role.id AND existing.permission_id = permission.id
  );
