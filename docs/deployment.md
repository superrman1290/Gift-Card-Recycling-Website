# 部署说明

## 本地开发

1. 从 `.env.example` 创建 `.env` 并更换所有密码和密钥。
2. 执行 `docker compose up -d`。
3. 执行 `docker compose ps`，等待 MySQL、Redis、RabbitMQ 健康。
4. 在 `backend` 中执行 `mvn clean spring-boot:run`。
5. 在 `frontend` 中执行 `npm install && npm run dev`。

## 配置注入

本地后端可读取根目录 `.env`；容器环境由 Docker Compose 注入。生产环境不得分发 `.env` 文件，应使用部署平台的 Secret、Docker Secret、Kubernetes Secret 或云厂商密钥服务注入。

## 密钥管理

- JWT 密钥至少 256 位，使用加密安全随机数生成。
- 卡券 AES-256-GCM 密钥以 Base64 形式注入，版本由 `CARD_SECRET_KEY_VERSION` 标识。
- 新版本密钥先加入解密密钥环，再切换写入版本；旧数据完成重加密后才能移除旧密钥。
- 泄露时立即停用受影响版本、轮换 JWT 与卡券密钥、吊销会话、审计访问日志并重加密受影响数据。
- 生产环境建议使用 KMS/HSM 保存主密钥，应用仅获得最小化解密权限。

## 生产注意事项

- MySQL、Redis 和 RabbitMQ 使用托管服务或独立高可用集群，不直接暴露公网端口。
- 前端静态文件由 Web 服务器或 CDN 托管，`/api` 反向代理到后端。
- TLS 在入口网关终止，并对内部敏感链路启用加密。
- Flyway 迁移在发布步骤中单实例执行，执行前完成备份。
- Actuator 仅暴露 `health` 和 `info`，健康详情不可公开。

