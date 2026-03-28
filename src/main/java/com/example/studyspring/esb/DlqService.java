package com.example.studyspring.esb;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;

/**
 * 简单的 DLQ（Dead Letter Queue）持久化服务。
 * 当消息处理经过多次重试仍失败时，将其持久化到 `dlq_messages` 表，便于人工或自动补偿。
 * 字段说明：
 * - message_id: 原始消息 id（便于关联）
 * - payload: 原始消息体
 * - error_message: 失败原因（简单记录）
 * - attempts: 重试次数
 */
public class DlqService {
    private final DlqMapper dlqMapper;

    public DlqService(DlqMapper dlqMapper) {
        this.dlqMapper = dlqMapper;
    }

    /**
     * 将失败消息写入 DLQ 表。
     */
    public void saveToDlq(String messageId, String payload, String error, int attempts) {
        dlqMapper.saveToDlq(messageId, payload, error, attempts);
    }
}
