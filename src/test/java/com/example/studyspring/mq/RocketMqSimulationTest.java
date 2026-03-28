package com.example.studyspring.mq;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

public class RocketMqSimulationTest {

    private InMemoryBroker broker;
    private IdempotentConsumer consumer;

    @BeforeEach
    void setup() {
        broker = new InMemoryBroker();
        consumer = new IdempotentConsumer();
    }

    @AfterEach
    void tearDown() {
        broker.clear();
        consumer.clear();
    }

    @Test
    void testAtLeastOnceAndIdempotentHandling() {
        // 1) Producer 发布一条消息
        String msgId = UUID.randomUUID().toString();
        broker.publish(new InMemoryBroker.Message(msgId, "hello-1"));

        // 2) Broker 误操作，重复投递（模拟网络重试/ack 丢失）
        broker.publish(new InMemoryBroker.Message(msgId, "hello-1"));

        // Consumer 从 broker 获取所有消息并依次消费
        List<InMemoryBroker.Message> msgs = broker.pollAll();
        int processed = 0;
        for (InMemoryBroker.Message m : msgs) {
            boolean ok = consumer.consume(m.id, m.body);
            if (ok) processed++;
        }

        // 幂等消费确保只处理一次
        Assertions.assertEquals(1, processed);
    }

    @Test
    void testMessageLossSimulation() {
        // 1) 发布一条消息
        String msgId = UUID.randomUUID().toString();
        broker.publish(new InMemoryBroker.Message(msgId, "hello-2"));

        // 2) 模拟消息丢失（消费之前 broker 丢弃）
        // 直接清空队列，模拟丢失
        broker.clear();

        // 3) Consumer pollAll 得到空列表
        List<InMemoryBroker.Message> msgs = broker.pollAll();
        Assertions.assertTrue(msgs.isEmpty());

        // 4) 这种情况的解决方向：开启 Producer 的可靠投递（重试/持久化到磁盘或事务outbox），
        //    或者 Broker 的持久化策略；这里不模拟实现，只说明验证点。
    }
}

