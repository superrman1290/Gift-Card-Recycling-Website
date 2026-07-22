# Stage 08: Admin Operations And Statistics

## Administration APIs

- `GET /api/v1/admin/statistics`: operational metrics and product ranking.
- `GET /api/v1/admin/users`: paged, masked user directory.
- `GET/POST/PATCH /api/v1/admin/tickets`: customer-service ticket workflow.
- `GET/POST/PATCH /api/v1/admin/blacklists`: platform blacklist management.
- `GET /api/v1/admin/operation-logs` and `GET /api/v1/admin/audit-logs`: operational and sensitive-view audit trails.
- `GET /api/v1/admin/exports/{orders|inventory|tickets}`: platform-admin CSV exports without card secrets.
- `POST /api/v1/admin/orders/cards/{cardId}/sensitive-view`: requires `confirmed: true` and a business reason; every response is auditable.

## Role Boundaries

- `PLATFORM_ADMIN` has full administration access, including masked user data, blacklists, exports, logs, and confirmed sensitive-card viewing.
- `RISK_AUDITOR` can access risk reviews and verification tasks only.
- `FINANCE_ADMIN` can access settlement and reconciliation only.
- `CUSTOMER_SERVICE` can create and resolve tickets only. Card number and password endpoints remain unavailable.

## Metrics

Statistics are aggregated directly from operational tables. The dashboard reports registered and verified users, enterprises, order volume, recovery transaction amount, paid amount, terminal verification success and failure rates, risk interceptions, available inventory count and face value, estimated inventory margin, and the top ten product ranking.
