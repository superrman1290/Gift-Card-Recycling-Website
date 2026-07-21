CREATE TABLE card_category (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_card_category_code UNIQUE (code)
);

CREATE INDEX idx_card_category_visible
    ON card_category (enabled, deleted, sort_order);

CREATE TABLE card_product (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_id BIGINT NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    issuer VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    image_url VARCHAR(255) NULL,
    redemption_instructions VARCHAR(500) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_card_product_code UNIQUE (code),
    CONSTRAINT fk_card_product_category FOREIGN KEY (category_id) REFERENCES card_category (id)
);

CREATE INDEX idx_card_product_visible
    ON card_product (category_id, enabled, deleted, sort_order);

CREATE TABLE card_denomination (
    id BIGINT NOT NULL AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    face_value DECIMAL(18, 2) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_card_denomination_value UNIQUE (product_id, face_value),
    CONSTRAINT fk_card_denomination_product FOREIGN KEY (product_id) REFERENCES card_product (id)
);

CREATE INDEX idx_card_denomination_visible
    ON card_denomination (product_id, enabled, deleted, sort_order);

CREATE TABLE card_recovery_rate (
    id BIGINT NOT NULL AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    denomination_id BIGINT NOT NULL,
    recovery_rate DECIMAL(8, 6) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    updated_by BIGINT NULL,
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_card_recovery_rate_denomination UNIQUE (denomination_id),
    CONSTRAINT fk_card_recovery_rate_product FOREIGN KEY (product_id) REFERENCES card_product (id),
    CONSTRAINT fk_card_recovery_rate_denomination FOREIGN KEY (denomination_id) REFERENCES card_denomination (id),
    CONSTRAINT fk_card_recovery_rate_user FOREIGN KEY (updated_by) REFERENCES sys_user (id)
);

CREATE INDEX idx_card_recovery_rate_active
    ON card_recovery_rate (product_id, enabled, deleted);

CREATE TABLE card_recovery_rate_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recovery_rate_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    denomination_id BIGINT NOT NULL,
    old_rate DECIMAL(8, 6) NULL,
    new_rate DECIMAL(8, 6) NOT NULL,
    changed_by BIGINT NULL,
    change_reason VARCHAR(255) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT fk_card_rate_history_rate FOREIGN KEY (recovery_rate_id) REFERENCES card_recovery_rate (id),
    CONSTRAINT fk_card_rate_history_product FOREIGN KEY (product_id) REFERENCES card_product (id),
    CONSTRAINT fk_card_rate_history_denomination FOREIGN KEY (denomination_id) REFERENCES card_denomination (id),
    CONSTRAINT fk_card_rate_history_user FOREIGN KEY (changed_by) REFERENCES sys_user (id)
);

CREATE INDEX idx_card_rate_history_lookup
    ON card_recovery_rate_history (product_id, denomination_id, created_at);

CREATE TABLE card_quote (
    id BIGINT NOT NULL AUTO_INCREMENT,
    quote_no VARCHAR(64) NOT NULL,
    user_id BIGINT NULL,
    product_id BIGINT NOT NULL,
    denomination_id BIGINT NOT NULL,
    face_value DECIMAL(18, 2) NOT NULL,
    quantity INT NOT NULL,
    recovery_rate DECIMAL(8, 6) NOT NULL,
    estimated_amount DECIMAL(18, 2) NOT NULL,
    expires_at TIMESTAMP(3) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    version INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_card_quote_no UNIQUE (quote_no),
    CONSTRAINT fk_card_quote_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_card_quote_product FOREIGN KEY (product_id) REFERENCES card_product (id),
    CONSTRAINT fk_card_quote_denomination FOREIGN KEY (denomination_id) REFERENCES card_denomination (id)
);

CREATE INDEX idx_card_quote_expiration
    ON card_quote (status, expires_at, deleted);
CREATE INDEX idx_card_quote_user
    ON card_quote (user_id, created_at);

INSERT INTO sys_permission (code, name, resource_type, resource_value, http_method) VALUES
    ('card:catalog:read', '查看卡券目录', 'API', '/api/v1/cards', 'GET'),
    ('card:quote:create', '获取卡券报价', 'API', '/api/v1/quotes', 'POST'),
    ('admin:card-catalog:manage', '管理卡券目录', 'API', '/api/v1/admin/card-catalog', 'ALL'),
    ('admin:recovery-rate:manage', '管理回收率', 'API', '/api/v1/admin/recovery-rates', 'ALL');

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission
    ON permission.code IN ('card:catalog:read', 'card:quote:create')
WHERE role.code = 'USER';

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM sys_role role
JOIN sys_permission permission
    ON permission.code IN ('admin:card-catalog:manage', 'admin:recovery-rate:manage')
WHERE role.code = 'PLATFORM_ADMIN';

INSERT INTO card_category (code, name, description, sort_order) VALUES
    ('ECOMMERCE', '电商购物', '主流电商平台电子礼品卡', 10),
    ('SUPERMARKET', '商超百货', '连锁商超与综合零售礼品卡', 20),
    ('LIFESTYLE', '生活服务', '餐饮、出行与本地生活礼品卡', 30);

INSERT INTO card_product (
    category_id, code, name, issuer, description, image_url, redemption_instructions, sort_order
) VALUES
    ((SELECT id FROM card_category WHERE code = 'ECOMMERCE'), 'JD_ECARD', '京东E卡', '京东',
     '适用于京东自营商品的电子礼品卡。', '/images/cards/jd-ecard.webp', '提交前请确认卡券未绑定且余额可用。', 10),
    ((SELECT id FROM card_category WHERE code = 'ECOMMERCE'), 'TMALL_SUPERMARKET', '天猫超市卡', '天猫超市',
     '适用于天猫超市指定商品的电子卡券。', '/images/cards/tmall-supermarket.webp', '请提供完整卡号并确认卡券处于有效期内。', 20),
    ((SELECT id FROM card_category WHERE code = 'SUPERMARKET'), 'WALMART_GIFT', '沃尔玛购物卡', '沃尔玛',
     '适用于沃尔玛指定渠道的购物卡。', '/images/cards/walmart-gift.webp', '实体卡请确保卡面信息清晰且未挂失。', 10);

INSERT INTO card_denomination (product_id, face_value, sort_order) VALUES
    ((SELECT id FROM card_product WHERE code = 'JD_ECARD'), 100.00, 10),
    ((SELECT id FROM card_product WHERE code = 'JD_ECARD'), 200.00, 20),
    ((SELECT id FROM card_product WHERE code = 'JD_ECARD'), 500.00, 30),
    ((SELECT id FROM card_product WHERE code = 'JD_ECARD'), 1000.00, 40),
    ((SELECT id FROM card_product WHERE code = 'TMALL_SUPERMARKET'), 100.00, 10),
    ((SELECT id FROM card_product WHERE code = 'TMALL_SUPERMARKET'), 500.00, 20),
    ((SELECT id FROM card_product WHERE code = 'WALMART_GIFT'), 100.00, 10),
    ((SELECT id FROM card_product WHERE code = 'WALMART_GIFT'), 500.00, 20);

INSERT INTO card_recovery_rate (product_id, denomination_id, recovery_rate)
SELECT denomination.product_id, denomination.id,
    CASE
        WHEN product.code = 'JD_ECARD' AND denomination.face_value <= 200.00 THEN 0.940000
        WHEN product.code = 'JD_ECARD' THEN 0.935000
        WHEN product.code = 'TMALL_SUPERMARKET' THEN 0.920000
        ELSE 0.900000
    END
FROM card_denomination denomination
JOIN card_product product ON product.id = denomination.product_id;

INSERT INTO card_recovery_rate_history (
    recovery_rate_id, product_id, denomination_id, old_rate, new_rate, change_reason
)
SELECT rate.id, rate.product_id, rate.denomination_id, NULL, rate.recovery_rate, 'V3 初始回收率'
FROM card_recovery_rate rate;
