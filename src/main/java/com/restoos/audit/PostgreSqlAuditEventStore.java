package com.restoos.audit;

import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * PostgreSQL-backed immutable AuditEventStore using audit_events (V6__service_requests_and_audit.sql, FR-026).
 */
@Primary
@Repository
public class PostgreSqlAuditEventStore implements AuditEventStore {

    private static final String INSERT_SQL = """
            INSERT INTO audit_events (actor_type, actor_id, action, entity_type, entity_id, before_json, after_json, reason, occurred_at)
            VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb), ?, ?)
            RETURNING id, actor_type, actor_id, action, entity_type, entity_id,
                      before_json::text AS before_json, after_json::text AS after_json, reason, occurred_at
            """;

    private static final String SELECT_BY_ENTITY_SQL = """
            SELECT id, actor_type, actor_id, action, entity_type, entity_id,
                   before_json::text AS before_json, after_json::text AS after_json, reason, occurred_at
            FROM audit_events
            WHERE entity_type = ? AND entity_id = ?
            ORDER BY occurred_at DESC, id DESC
            """;

    private static final String SELECT_ALL_SQL = """
            SELECT id, actor_type, actor_id, action, entity_type, entity_id,
                   before_json::text AS before_json, after_json::text AS after_json, reason, occurred_at
            FROM audit_events
            ORDER BY occurred_at DESC, id DESC
            """;

    private static final RowMapper<AuditEvent> ROW_MAPPER = (rs, rowNum) -> {
        long actorIdRaw = rs.getLong("actor_id");
        Long actorId = rs.wasNull() ? null : actorIdRaw;
        Timestamp ts = rs.getTimestamp("occurred_at");
        return new AuditEvent(
                rs.getLong("id"),
                ActorType.valueOf(rs.getString("actor_type")),
                actorId,
                rs.getString("action"),
                rs.getString("entity_type"),
                rs.getString("entity_id"),
                rs.getString("before_json"),
                rs.getString("after_json"),
                rs.getString("reason"),
                ts != null ? ts.toInstant() : Instant.now()
        );
    };

    private final JdbcTemplate jdbcTemplate;

    public PostgreSqlAuditEventStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public AuditEvent append(
            ActorType actorType,
            Long actorId,
            String action,
            String entityType,
            String entityId,
            String beforeJson,
            String afterJson,
            String reason
    ) {
        Objects.requireNonNull(actorType, "actorType must not be null");
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("action must not be blank");
        }
        if (entityType == null || entityType.isBlank()) {
            throw new IllegalArgumentException("entityType must not be blank");
        }
        Instant now = Instant.now();
        List<AuditEvent> rows = jdbcTemplate.query(
                con -> {
                    PreparedStatement ps = con.prepareStatement(INSERT_SQL);
                    ps.setString(1, actorType.name());
                    if (actorId != null) {
                        ps.setLong(2, actorId);
                    } else {
                        ps.setNull(2, Types.BIGINT);
                    }
                    ps.setString(3, action.trim());
                    ps.setString(4, entityType.trim());
                    if (entityId != null) {
                        ps.setString(5, entityId);
                    } else {
                        ps.setNull(5, Types.VARCHAR);
                    }
                    if (beforeJson != null && !beforeJson.isBlank()) {
                        ps.setString(6, beforeJson);
                    } else {
                        ps.setNull(6, Types.VARCHAR);
                    }
                    if (afterJson != null && !afterJson.isBlank()) {
                        ps.setString(7, afterJson);
                    } else {
                        ps.setNull(7, Types.VARCHAR);
                    }
                    if (reason != null) {
                        ps.setString(8, reason);
                    } else {
                        ps.setNull(8, Types.VARCHAR);
                    }
                    ps.setTimestamp(9, Timestamp.from(now));
                    return ps;
                },
                ROW_MAPPER
        );
        return rows.getFirst();
    }

    @Override
    public List<AuditEvent> findByEntity(String entityType, String entityId) {
        return jdbcTemplate.query(SELECT_BY_ENTITY_SQL, ROW_MAPPER, entityType, entityId);
    }

    @Override
    public List<AuditEvent> findAll() {
        return jdbcTemplate.query(SELECT_ALL_SQL, ROW_MAPPER);
    }

    public List<AuditEvent> search(String entityType, String action, ActorType actorType, int page, int size) {
        StringBuilder sql = new StringBuilder("""
                SELECT id, actor_type, actor_id, action, entity_type, entity_id,
                       before_json::text AS before_json, after_json::text AS after_json, reason, occurred_at
                FROM audit_events
                WHERE 1 = 1
                """);
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, entityType, action, actorType);
        sql.append(" ORDER BY occurred_at DESC, id DESC LIMIT ? OFFSET ?");
        params.add(size);
        params.add(Math.max(0, page) * size);
        return jdbcTemplate.query(sql.toString(), ROW_MAPPER, params.toArray());
    }

    public long count(String entityType, String action, ActorType actorType) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM audit_events WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, entityType, action, actorType);
        Long total = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return total != null ? total : 0L;
    }

    private static void appendFilters(
            StringBuilder sql,
            List<Object> params,
            String entityType,
            String action,
            ActorType actorType
    ) {
        if (entityType != null && !entityType.isBlank()) {
            sql.append(" AND LOWER(entity_type) = LOWER(?)");
            params.add(entityType.trim());
        }
        if (action != null && !action.isBlank()) {
            sql.append(" AND LOWER(action) LIKE LOWER(?)");
            params.add("%" + action.trim() + "%");
        }
        if (actorType != null) {
            sql.append(" AND actor_type = ?");
            params.add(actorType.name());
        }
    }
}
