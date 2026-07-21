ALTER TABLE card_verify_task ADD COLUMN consume_attempts INT NOT NULL DEFAULT 0;
ALTER TABLE card_verify_task ADD COLUMN last_consumed_at TIMESTAMP(3) NULL;
ALTER TABLE card_verify_task ADD COLUMN next_retry_at TIMESTAMP(3) NULL;
ALTER TABLE card_verify_task ADD COLUMN dead_lettered_at TIMESTAMP(3) NULL;
ALTER TABLE card_verify_task ADD COLUMN last_result_code VARCHAR(64) NULL;

CREATE TABLE card_verify_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    task_id BIGINT NOT NULL,
    message_id VARCHAR(64) NOT NULL,
    order_id BIGINT NOT NULL,
    order_card_id BIGINT NOT NULL,
    attempt_no INT NOT NULL,
    result_code VARCHAR(64) NOT NULL,
    provider_status VARCHAR(64) NOT NULL,
    retryable TINYINT NOT NULL DEFAULT 0,
    provider_reference VARCHAR(128) NULL,
    remark VARCHAR(500) NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_card_verify_record_task FOREIGN KEY (task_id) REFERENCES card_verify_task (id),
    CONSTRAINT fk_card_verify_record_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_card_verify_record_card FOREIGN KEY (order_card_id) REFERENCES recovery_order_card (id)
);

CREATE INDEX idx_card_verify_record_task
    ON card_verify_record (task_id, attempt_no);
CREATE INDEX idx_card_verify_record_order
    ON card_verify_record (order_id, created_at);

CREATE TABLE risk_review (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    risk_level VARCHAR(16) NOT NULL,
    status VARCHAR(32) NOT NULL,
    decision VARCHAR(32) NULL,
    score INT NOT NULL DEFAULT 0,
    reviewer_id BIGINT NULL,
    reviewed_at TIMESTAMP(3) NULL,
    remark VARCHAR(500) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_risk_review_order UNIQUE (order_id),
    CONSTRAINT fk_risk_review_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_risk_review_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_risk_review_queue
    ON risk_review (status, risk_level, created_at);

CREATE TABLE risk_rule_hit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    risk_review_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    rule_code VARCHAR(64) NOT NULL,
    risk_level VARCHAR(16) NOT NULL,
    evidence VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_risk_rule_hit_review FOREIGN KEY (risk_review_id) REFERENCES risk_review (id),
    CONSTRAINT fk_risk_rule_hit_order FOREIGN KEY (order_id) REFERENCES recovery_order (id)
);

CREATE INDEX idx_risk_rule_hit_order
    ON risk_rule_hit (order_id, created_at);
CREATE INDEX idx_risk_rule_hit_review
    ON risk_rule_hit (risk_review_id, risk_level);

CREATE TABLE order_appeal (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(32) NOT NULL,
    reviewer_id BIGINT NULL,
    reviewed_at TIMESTAMP(3) NULL,
    result VARCHAR(32) NULL,
    remark VARCHAR(500) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_order_appeal_order FOREIGN KEY (order_id) REFERENCES recovery_order (id),
    CONSTRAINT fk_order_appeal_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_order_appeal_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_order_appeal_queue
    ON order_appeal (status, created_at);
CREATE INDEX idx_order_appeal_user
    ON order_appeal (user_id, order_id, created_at);

INSERT INTO sys_permission (code, name, resource_type, resource_value, http_method) VALUES
    ('user:order:appeal', '提交订单申诉', 'API', '/api/v1/users/me/orders/{orderId}/appeal', 'POST'),
    ('admin:risk:read', '查看风控审核', 'API', '/api/v1/admin/risk-reviews', 'GET'),
    ('admin:risk:review', '处理风控审核', 'API', '/api/v1/admin/risk-reviews/{reviewId}', 'PATCH'),
    ('admin:verification:read', '查看验卡任务', 'API', '/api/v1/admin/verification-tasks', 'GET'),
    ('admin:appeal:review', '处理订单申诉', 'API', '/api/v1/admin/appeals/{appealId}', 'PATCH')
ON DUPLICATE KEY UPDATE name = VALUES(name), resource_value = VALUES(resource_value), http_method = VALUES(http_method);

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission ON permission.code = 'user:order:appeal'
WHERE role.code = 'USER'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_permission existing
      WHERE existing.role_id = role.id AND existing.permission_id = permission.id
  );

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission
    ON permission.code IN ('admin:risk:read', 'admin:risk:review', 'admin:verification:read', 'admin:appeal:review')
WHERE role.code = 'PLATFORM_ADMIN'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_permission existing
      WHERE existing.role_id = role.id AND existing.permission_id = permission.id
  );
