package com.example.studyspring.esb;

/**
 * 简单的消息 POJO，用于演示 ESB demo 的输入数据格式。
 * JSON 示例：{"messageId":"m1","payload":"..."}
 * - messageId: 消息唯一标识，用于幂等去重
 * - payload: 业务载荷（任意字符串或 JSON）
 */
public class Message {
    // 唯一消息 ID（必须）
    private String messageId;
    // 业务负载
    private String payload;

    public Message() {}

    public Message(String messageId, String payload) {
        this.messageId = messageId;
        this.payload = payload;
    }

    // Getter/Setter 保持简单，便于 JSON 反序列化
    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }
}
