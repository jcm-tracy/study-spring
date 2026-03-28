package com.example.studyspring.mq;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class OutboxRepository {
    private final JdbcTemplate jdbc;

    public OutboxRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void initSchema() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS outbox (id VARCHAR(64) PRIMARY KEY, body VARCHAR(1024), created TIMESTAMP, sent BOOLEAN DEFAULT FALSE, sent_ts TIMESTAMP)");
    }

    public void saveOutbox(String id, String body) {
        jdbc.update("INSERT INTO outbox (id, body, created, sent) VALUES (?, ?, ?, ?)", id, body, new Timestamp(System.currentTimeMillis()), false);
    }

    public List<OutboxMessage> fetchUnsent() {
        return jdbc.query("SELECT id, body, created FROM outbox WHERE sent = FALSE ORDER BY created", new RowMapper<OutboxMessage>() {
            @Override
            public OutboxMessage mapRow(ResultSet rs, int rowNum) throws SQLException {
                return new OutboxMessage(rs.getString("id"), rs.getString("body"), rs.getTimestamp("created"));
            }
        });
    }

    public void markSent(String id) {
        jdbc.update("UPDATE outbox SET sent = TRUE, sent_ts = ? WHERE id = ?", new Timestamp(System.currentTimeMillis()), id);
    }

    public static class OutboxMessage {
        public final String id;
        public final String body;
        public final Timestamp created;

        public OutboxMessage(String id, String body, Timestamp created) {
            this.id = id;
            this.body = body;
            this.created = created;
        }
    }
}

