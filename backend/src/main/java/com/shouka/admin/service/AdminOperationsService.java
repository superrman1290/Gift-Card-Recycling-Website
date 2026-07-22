package com.shouka.admin.service;

import com.shouka.admin.dto.AdminOperationsDtos.AdminUserResponse;
import com.shouka.admin.dto.AdminOperationsDtos.BlacklistRequest;
import com.shouka.admin.dto.AdminOperationsDtos.BlacklistResponse;
import com.shouka.admin.dto.AdminOperationsDtos.BlacklistUpdateRequest;
import com.shouka.admin.dto.AdminOperationsDtos.LogResponse;
import com.shouka.admin.dto.AdminOperationsDtos.ProductRankingResponse;
import com.shouka.admin.dto.AdminOperationsDtos.SensitiveCardResponse;
import com.shouka.admin.dto.AdminOperationsDtos.StatisticsResponse;
import com.shouka.admin.dto.AdminOperationsDtos.TicketRequest;
import com.shouka.admin.dto.AdminOperationsDtos.TicketResponse;
import com.shouka.admin.dto.AdminOperationsDtos.TicketUpdateRequest;
import com.shouka.common.encryption.SensitiveDataCipher;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.response.PageResponse;
import com.shouka.common.util.Masking;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminOperationsService {
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);
    private static final DateTimeFormatter NUMBER_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final JdbcTemplate jdbc;
    private final SensitiveDataCipher cipher;
    private final Clock clock;

    public AdminOperationsService(JdbcTemplate jdbc, SensitiveDataCipher cipher, Clock clock) {
        this.jdbc = jdbc;
        this.cipher = cipher;
        this.clock = clock;
    }

    public StatisticsResponse statistics() {
        long registeredUsers = count("SELECT COUNT(*) FROM sys_user WHERE deleted = 0");
        long verifiedUsers = count("SELECT COUNT(*) FROM user_identity_verification WHERE status = 'APPROVED'");
        long enterprises = count("SELECT COUNT(*) FROM enterprise WHERE deleted = 0");
        long orders = count("SELECT COUNT(*) FROM recovery_order WHERE deleted = 0");
        BigDecimal transactionAmount = decimal("SELECT COALESCE(SUM(estimated_amount), 0) FROM recovery_order WHERE deleted = 0");
        BigDecimal paidAmount = decimal("SELECT COALESCE(SUM(amount), 0) FROM financial_transaction WHERE status = 'SUCCEEDED'");
        long terminalVerifications = count("SELECT COUNT(*) FROM card_verify_task WHERE status IN ('SUCCEEDED', 'FAILED', 'DEAD')");
        long successfulVerifications = count("SELECT COUNT(*) FROM card_verify_task WHERE status = 'SUCCEEDED'");
        BigDecimal successRate = rate(successfulVerifications, terminalVerifications);
        BigDecimal failureRate = terminalVerifications == 0 ? BigDecimal.ZERO : HUNDRED.subtract(successRate);
        long riskInterceptions = count("SELECT COUNT(*) FROM risk_review WHERE status IN ('REJECTED', 'FROZEN')");
        long inventoryCount = count("SELECT COUNT(*) FROM card_inventory WHERE status = 'AVAILABLE'");
        BigDecimal inventoryFaceValue = decimal("SELECT COALESCE(SUM(face_value), 0) FROM card_inventory WHERE status = 'AVAILABLE'");
        BigDecimal inventoryCost = decimal("SELECT COALESCE(SUM(acquisition_cost), 0) FROM card_inventory WHERE status = 'AVAILABLE'");
        List<ProductRankingResponse> ranking = jdbc.query("""
                SELECT p.id, p.code, p.name, COUNT(o.id) AS order_count, COALESCE(SUM(o.estimated_amount), 0) AS amount
                FROM recovery_order o JOIN card_product p ON p.id = o.product_id
                WHERE o.deleted = 0 GROUP BY p.id, p.code, p.name
                ORDER BY order_count DESC, amount DESC, p.id ASC LIMIT 10
                """, (rs, row) -> new ProductRankingResponse(
                rs.getLong("id"), rs.getString("code"), rs.getString("name"),
                rs.getLong("order_count"), rs.getBigDecimal("amount")));
        return new StatisticsResponse(registeredUsers, verifiedUsers, enterprises, orders, transactionAmount,
                paidAmount, successRate, failureRate, riskInterceptions, inventoryCount, inventoryFaceValue,
                inventoryFaceValue.subtract(inventoryCost), ranking);
    }

    public PageResponse<AdminUserResponse> users(String keyword, long page, long pageSize) {
        String filter = keyword == null || keyword.isBlank()
                ? " WHERE u.deleted = 0"
                : " WHERE u.deleted = 0 AND (u.mobile LIKE ? OR u.nickname LIKE ?)";
        Object[] arguments = keyword == null || keyword.isBlank() ? new Object[0]
                : new Object[] {"%" + keyword.trim() + "%", "%" + keyword.trim() + "%"};
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user u" + filter, Long.class, arguments);
        String sql = """
                SELECT u.id, u.mobile, u.nickname, u.status, u.created_at,
                       COALESCE(iv.status, 'NOT_SUBMITTED') AS identity_status
                FROM sys_user u LEFT JOIN user_identity_verification iv ON iv.user_id = u.id
                """ + filter + " ORDER BY u.id DESC LIMIT ? OFFSET ?";
        Object[] paging = new Object[arguments.length + 2];
        System.arraycopy(arguments, 0, paging, 0, arguments.length);
        paging[arguments.length] = pageSize;
        paging[arguments.length + 1] = (page - 1) * pageSize;
        List<AdminUserResponse> records = jdbc.query(sql, (rs, row) -> new AdminUserResponse(
                rs.getLong("id"), Masking.mobile(rs.getString("mobile")), rs.getString("nickname"),
                rs.getString("status"), roles(rs.getLong("id")), rs.getString("identity_status"),
                rs.getTimestamp("created_at").toLocalDateTime()), paging);
        return new PageResponse<>(records, page, pageSize, total);
    }

    @Transactional
    public TicketResponse createTicket(TicketRequest request, Long operatorId, String requestId, String remoteIp) {
        String ticketNo = "T" + NUMBER_TIME.format(now()) + String.format("%06d", Math.abs((int) (System.nanoTime() % 1_000_000)));
        jdbc.update("""
                INSERT INTO customer_ticket (ticket_no, user_id, order_id, subject, content, status, assignee_id)
                VALUES (?, ?, ?, ?, ?, 'OPEN', ?)
                """, ticketNo, request.userId(), request.orderId(), request.subject().trim(), request.content().trim(), operatorId);
        TicketResponse ticket = ticketByNo(ticketNo);
        operation(operatorId, "TICKET_CREATED", "CUSTOMER_TICKET", ticket.id().toString(), ticket.subject(), requestId, remoteIp);
        return ticket;
    }

    public PageResponse<TicketResponse> tickets(String status, long page, long pageSize) {
        String filter = status == null || status.isBlank() ? "" : " WHERE status = ?";
        Object[] args = status == null || status.isBlank() ? new Object[0] : new Object[] {status};
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM customer_ticket" + filter, Long.class, args);
        String sql = "SELECT * FROM customer_ticket" + filter + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?";
        Object[] paging = new Object[args.length + 2];
        System.arraycopy(args, 0, paging, 0, args.length);
        paging[args.length] = pageSize;
        paging[args.length + 1] = (page - 1) * pageSize;
        return new PageResponse<>(jdbc.query(sql, this::ticket, paging), page, pageSize, total);
    }

    @Transactional
    public TicketResponse updateTicket(Long ticketId, TicketUpdateRequest request, Long operatorId, String requestId, String remoteIp) {
        if (!List.of("OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED").contains(request.status())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Unsupported ticket status");
        }
        int changed = jdbc.update("""
                UPDATE customer_ticket SET status = ?, resolution = ?, assignee_id = ?,
                resolved_at = CASE WHEN ? IN ('RESOLVED', 'CLOSED') THEN CURRENT_TIMESTAMP ELSE NULL END,
                updated_at = CURRENT_TIMESTAMP WHERE id = ?
                """, request.status(), trim(request.resolution()), operatorId, request.status(), ticketId);
        if (changed == 0) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        TicketResponse ticket = ticketById(ticketId);
        operation(operatorId, "TICKET_UPDATED", "CUSTOMER_TICKET", ticketId.toString(), request.status(), requestId, remoteIp);
        return ticket;
    }

    @Transactional
    public BlacklistResponse createBlacklist(BlacklistRequest request, Long operatorId, String requestId, String remoteIp) {
        String targetType = request.targetType().trim().toUpperCase();
        if (!List.of("USER", "MOBILE", "CARD_HASH", "DEVICE", "IP").contains(targetType)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Unsupported blacklist target type");
        }
        try {
            jdbc.update("""
                    INSERT INTO admin_blacklist (target_type, target_value, reason, status, created_by)
                    VALUES (?, ?, ?, 'ACTIVE', ?)
                    """, targetType, request.targetValue().trim(), request.reason().trim(), operatorId);
        } catch (org.springframework.dao.DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Blacklist target already exists");
        }
        BlacklistResponse item = blacklist(targetType, request.targetValue().trim());
        operation(operatorId, "BLACKLIST_CREATED", "BLACKLIST", item.id().toString(), item.reason(), requestId, remoteIp);
        return item;
    }

    public PageResponse<BlacklistResponse> blacklists(String status, long page, long pageSize) {
        String filter = status == null || status.isBlank() ? "" : " WHERE status = ?";
        Object[] args = status == null || status.isBlank() ? new Object[0] : new Object[] {status};
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM admin_blacklist" + filter, Long.class, args);
        String sql = "SELECT * FROM admin_blacklist" + filter + " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?";
        Object[] paging = new Object[args.length + 2];
        System.arraycopy(args, 0, paging, 0, args.length);
        paging[args.length] = pageSize;
        paging[args.length + 1] = (page - 1) * pageSize;
        return new PageResponse<>(jdbc.query(sql, (rs, row) -> blacklist(rs, row), paging), page, pageSize, total);
    }

    @Transactional
    public BlacklistResponse updateBlacklist(Long id, BlacklistUpdateRequest request, Long operatorId, String requestId, String remoteIp) {
        if (!List.of("ACTIVE", "LIFTED").contains(request.status())) throw new BusinessException(ErrorCode.BAD_REQUEST);
        int changed = jdbc.update("""
                UPDATE admin_blacklist SET status = ?, lifted_by = CASE WHEN ? = 'LIFTED' THEN ? ELSE NULL END,
                lifted_at = CASE WHEN ? = 'LIFTED' THEN CURRENT_TIMESTAMP ELSE NULL END, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, request.status(), request.status(), operatorId, request.status(), id);
        if (changed == 0) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        BlacklistResponse item = blacklist(id);
        operation(operatorId, "BLACKLIST_UPDATED", "BLACKLIST", id.toString(), request.status(), requestId, remoteIp);
        return item;
    }

    public PageResponse<LogResponse> operations(long page, long pageSize) {
        return logs("admin_operation_log", page, pageSize, false);
    }

    public PageResponse<LogResponse> audits(long page, long pageSize) {
        return logs("admin_audit_log", page, pageSize, true);
    }

    @Transactional
    public SensitiveCardResponse viewSensitiveCard(Long cardId, String reason, Long operatorId, String requestId, String remoteIp) {
        List<SensitiveCardResponse> cards = jdbc.query("""
                SELECT id, order_id, card_no_encrypted, card_password_encrypted FROM recovery_order_card
                WHERE id = ? AND deleted = 0
                """, (rs, row) -> new SensitiveCardResponse(rs.getLong("id"), rs.getLong("order_id"),
                cipher.decrypt(rs.getString("card_no_encrypted")), cipher.decrypt(rs.getString("card_password_encrypted"))), cardId);
        if (cards.isEmpty()) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        jdbc.update("""
                INSERT INTO admin_audit_log (operator_id, audit_type, resource_type, resource_id, reason, request_id, remote_ip)
                VALUES (?, 'SENSITIVE_CARD_VIEW', 'RECOVERY_ORDER_CARD', ?, ?, ?, ?)
                """, operatorId, cardId.toString(), reason.trim(), requestId, remoteIp);
        return cards.get(0);
    }

    public String export(String dataset) {
        return switch (dataset) {
            case "orders" -> csv("orderNo,userId,status,estimatedAmount,submittedAt\n", jdbc.query("""
                    SELECT order_no, user_id, status, estimated_amount, submitted_at FROM recovery_order
                    WHERE deleted = 0 ORDER BY id DESC LIMIT 10000
                    """, (rs, row) -> csvRow(rs.getString("order_no"), rs.getLong("user_id"), rs.getString("status"), rs.getBigDecimal("estimated_amount"), rs.getTimestamp("submitted_at"))));
            case "inventory" -> csv("inventoryNo,productId,status,faceValue,acquisitionCost\n", jdbc.query("""
                    SELECT inventory_no, product_id, status, face_value, acquisition_cost FROM card_inventory
                    ORDER BY id DESC LIMIT 10000
                    """, (rs, row) -> csvRow(rs.getString("inventory_no"), rs.getLong("product_id"), rs.getString("status"), rs.getBigDecimal("face_value"), rs.getBigDecimal("acquisition_cost"))));
            case "tickets" -> csv("ticketNo,userId,orderId,subject,status,createdAt\n", jdbc.query("""
                    SELECT ticket_no, user_id, order_id, subject, status, created_at FROM customer_ticket
                    ORDER BY id DESC LIMIT 10000
                    """, (rs, row) -> csvRow(rs.getString("ticket_no"), rs.getObject("user_id"), rs.getObject("order_id"), rs.getString("subject"), rs.getString("status"), rs.getTimestamp("created_at"))));
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "Unsupported export dataset");
        };
    }

    private PageResponse<LogResponse> logs(String table, long page, long pageSize, boolean audit) {
        long total = count("SELECT COUNT(*) FROM " + table);
        String select = audit
                ? "SELECT id, operator_id, audit_type AS operation_type, resource_type, resource_id, reason AS detail, request_id, remote_ip, created_at FROM "
                : "SELECT id, operator_id, operation_type, resource_type, resource_id, detail, request_id, remote_ip, created_at FROM ";
        List<LogResponse> records = jdbc.query(select + table + " ORDER BY id DESC LIMIT ? OFFSET ?", (rs, row) -> new LogResponse(
                rs.getLong("id"), rs.getLong("operator_id"), rs.getString("operation_type"), rs.getString("resource_type"),
                rs.getString("resource_id"), rs.getString("detail"), rs.getString("request_id"), rs.getString("remote_ip"),
                rs.getTimestamp("created_at").toLocalDateTime()), pageSize, (page - 1) * pageSize);
        return new PageResponse<>(records, page, pageSize, total);
    }

    private TicketResponse ticketByNo(String ticketNo) {
        return jdbc.queryForObject("SELECT * FROM customer_ticket WHERE ticket_no = ?", this::ticket, ticketNo);
    }
    private TicketResponse ticketById(Long id) {
        List<TicketResponse> tickets = jdbc.query("SELECT * FROM customer_ticket WHERE id = ?", this::ticket, id);
        if (tickets.isEmpty()) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        return tickets.get(0);
    }
    private TicketResponse ticket(ResultSet rs, int row) throws SQLException {
        return new TicketResponse(rs.getLong("id"), rs.getString("ticket_no"), nullableLong(rs, "user_id"), nullableLong(rs, "order_id"),
                rs.getString("subject"), rs.getString("content"), rs.getString("status"), nullableLong(rs, "assignee_id"),
                rs.getString("resolution"), rs.getTimestamp("created_at").toLocalDateTime(), nullableTime(rs, "resolved_at"));
    }
    private BlacklistResponse blacklist(String type, String value) {
        return jdbc.queryForObject("SELECT * FROM admin_blacklist WHERE target_type = ? AND target_value = ?", this::blacklist, type, value);
    }
    private BlacklistResponse blacklist(Long id) {
        List<BlacklistResponse> records = jdbc.query("SELECT * FROM admin_blacklist WHERE id = ?", (rs, row) -> blacklist(rs, row), id);
        if (records.isEmpty()) throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND);
        return records.get(0);
    }
    private BlacklistResponse blacklist(ResultSet rs, int row) throws SQLException {
        return new BlacklistResponse(rs.getLong("id"), rs.getString("target_type"), rs.getString("target_value"),
                rs.getString("reason"), rs.getString("status"), rs.getLong("created_by"),
                rs.getTimestamp("created_at").toLocalDateTime(), nullableTime(rs, "lifted_at"));
    }
    private List<String> roles(long userId) {
        return jdbc.queryForList("""
                SELECT r.code FROM sys_role r JOIN sys_user_role ur ON ur.role_id = r.id
                WHERE ur.user_id = ? AND r.enabled = 1 AND r.deleted = 0 ORDER BY r.code
                """, String.class, userId);
    }
    private void operation(Long operatorId, String operation, String resourceType, String resourceId, String detail, String requestId, String remoteIp) {
        jdbc.update("""
                INSERT INTO admin_operation_log (operator_id, operation_type, resource_type, resource_id, detail, request_id, remote_ip)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, operatorId, operation, resourceType, resourceId, detail, requestId, remoteIp);
    }
    private long count(String sql) { return jdbc.queryForObject(sql, Long.class); }
    private BigDecimal decimal(String sql) { return jdbc.queryForObject(sql, BigDecimal.class); }
    private BigDecimal rate(long numerator, long denominator) {
        return denominator == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(numerator).multiply(HUNDRED).divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }
    private LocalDateTime now() { return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET); }
    private String trim(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private Long nullableLong(ResultSet rs, String column) throws SQLException { Object value = rs.getObject(column); return value == null ? null : ((Number) value).longValue(); }
    private LocalDateTime nullableTime(ResultSet rs, String column) throws SQLException { var value = rs.getTimestamp(column); return value == null ? null : value.toLocalDateTime(); }
    private String csv(String header, List<String> rows) { return header + String.join("\n", rows) + (rows.isEmpty() ? "" : "\n"); }
    private String csvRow(Object... cells) { return java.util.Arrays.stream(cells).map(cell -> '"' + String.valueOf(cell).replace("\"", "\"\"") + '"').collect(java.util.stream.Collectors.joining(",")); }
}
