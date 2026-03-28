package com.example.studyspring.mq;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 一个简单的幂等消费示例：
 * - 使用 messageId 做去重记录（内存）
 * - 在真实场景中，去重记录应持久化到外部存储（数据库 / Redis / RocksDB）以防止重启丢失
 */
public class IdempotentConsumer {

    // 内存去重集合（线程安全）
    private final Set<String> processedMessageIds = ConcurrentHashMap.newKeySet();

    public boolean consume(String messageId, String body) {
        // 检查是否已处理
        if (!processedMessageIds.add(messageId)) {
            // 已存在，说明重复消息
            return false; // 表示未执行业务（重复）
        }

        // 执行业务逻辑
        process(body);
        return true; // 表示成功消费一次
    }

    protected void process(String body) {
        // 模拟业务处理
        System.out.println("处理消息: " + body);
    }

    // 仅用于测试/演示：清理去重记录
    public void clear() {
        processedMessageIds.clear();
    }
}

