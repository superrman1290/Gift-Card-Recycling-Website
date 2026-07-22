CREATE TABLE customer_ticket (
    id BIGINT NOT NULL AUTO_INCREMENT,
    ticket_no VARCHAR(64) NOT NULL,
    user_id BIGINT NULL,
    order_id BIGINT NULL,
    subject VARCHAR(200) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    status VARCHAR(32) NOT NULL,
    assignee_id BIGINT NULL,
    resolution VARCHAR(2000) NULL,
    resolved_at TIMESTAMP(3) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_customer_ticket_no UNIQUE (ticket_no),
    CONSTRAINT fk_customer_ticket_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_customer_ticket_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_customer_ticket_assignee FOREIGN KEY (assignee_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_customer_ticket_queue ON customer_ticket (status, created_at);

CREATE TABLE admin_blacklist (
    id BIGINT NOT NULL AUTO_INCREMENT,
    target_type VARCHAR(32) NOT NULL,
    target_value VARCHAR(256) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_by BIGINT NOT NULL,
    lifted_by BIGINT NULL,
    lifted_at TIMESTAMP(3) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_admin_blacklist_target UNIQUE (target_type, target_value),
    CONSTRAINT fk_admin_blacklist_creator FOREIGN KEY (created_by) REFERENCES sys_user (id),
    CONSTRAINT fk_admin_blacklist_lifter FOREIGN KEY (lifted_by) REFERENCES sys_user (id)
);

CREATE INDEX idx_admin_blacklist_status ON admin_blacklist (status, created_at);

CREATE TABLE admin_operation_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    operator_id BIGINT NULL,
    operation_type VARCHAR(64) NOT NULL,
    resource_type VARCHAR(64) NOT NULL,
    resource_id VARCHAR(64) NULL,
    detail VARCHAR(1000) NULL,
    request_id VARCHAR(64) NULL,
    remote_ip VARCHAR(64) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_admin_operation_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_admin_operation_log_created ON admin_operation_log (created_at, operation_type);

CREATE TABLE admin_audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    operator_id BIGINT NOT NULL,
    audit_type VARCHAR(64) NOT NULL,
    resource_type VARCHAR(64) NOT NULL,
    resource_id VARCHAR(64) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    request_id VARCHAR(64) NULL,
    remote_ip VARCHAR(64) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_admin_audit_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_admin_audit_log_created ON admin_audit_log (created_at, audit_type);

INSERT INTO sys_permission (code, name, resource_type, resource_value, http_method) VALUES
    ('admin:statistics:read', 'Read operation statistics', 'API', '/api/v1/admin/statistics', 'GET'),
    ('admin:export:read', 'Export operation data', 'API', '/api/v1/admin/exports/{dataset}', 'GET'),
    ('admin:ticket:manage', 'Manage customer tickets', 'API', '/api/v1/admin/tickets', '*'),
    ('admin:blacklist:manage', 'Manage blacklist', 'API', '/api/v1/admin/blacklists', '*'),
    ('admin:audit:read', 'Read admin audit logs', 'API', '/api/v1/admin/audit-logs', 'GET'),
    ('admin:sensitive-card:view', 'View complete card secret', 'API', '/api/v1/admin/orders/cards/{cardId}/sensitive-view', 'POST')
ON DUPLICATE KEY UPDATE name = VALUES(name), resource_value = VALUES(resource_value), http_method = VALUES(http_method);

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.code IN (
    'admin:statistics:read', 'admin:export:read', 'admin:blacklist:manage',
    'admin:audit:read', 'admin:sensitive-card:view')
WHERE role.code = 'PLATFORM_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_permission existing
      WHERE existing.role_id = role.id AND existing.permission_id = permission.id
  );

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.code = 'admin:ticket:manage'
WHERE role.code IN ('PLATFORM_ADMIN', 'CUSTOMER_SERVICE')
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_permission existing
      WHERE existing.role_id = role.id AND existing.permission_id = permission.id
  );
