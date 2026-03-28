package com.example.studyspring.esb;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;

/**
 * 一个非常小的 JDBC 实现的幂等仓库（idempotent repository）。
 * 实现思想：使用数据库表 `processed_messages` 的主键约束来保证只有第一次插入成功，
 * 之后的重复消息插入会因为 PK 约束失败，从而识别为重复消息。
 * 优点：简单、事务友好（与业务写入组合时可借助同一数据库事务）。
 * 注意：生产环境请使用连接池、批处理及更健壮的错误处理；在并发非常高的场景下需要额外的锁或更合适的数据结构。
 */
public class JdbcIdempotentRepository {
    private final IdempotentMapper idempotentMapper;

    public JdbcIdempotentRepository(IdempotentMapper idempotentMapper) {
        this.idempotentMapper = idempotentMapper;
    }

    /**
     * 尝试将 messageId 标记为已处理。
     * 如果返回 true 表示这是第一次处理该 messageId（插入成功）；
     * 如果抛出 SQLException（如主键冲突），调用者可以认为消息已存在。
     * 这里同时把 payload 存起来以便审计/排查。
     */
    public boolean add(String messageId, String payload) {
        try {
            idempotentMapper.add(messageId, payload);
            return true;
        } catch (Exception e) {
            // MyBatis会将SQL异常包装，根据需要可以进一步处理
            throw new RuntimeException("Failed to add message to idempotent repository", e);
        }
    }

    /**
     * 检查 messageId 是否已存在（已处理）。
     * 当需要在不插入的情况下判断时可用该方法。
     */
    public boolean contains(String messageId) {
        return idempotentMapper.contains(messageId);
    }
}
