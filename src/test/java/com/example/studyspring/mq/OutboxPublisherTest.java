package com.example.studyspring.mq;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

public class OutboxPublisherTest {

    private JdbcTemplate jdbc;
    private OutboxRepository repo;
    private InMemoryBroker broker;

    @BeforeEach
    void setup() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1");
        jdbc = new JdbcTemplate(ds);
        repo = new OutboxRepository(jdbc);
        repo.initSchema();
        broker = new InMemoryBroker();
    }

    @Test
    void testOutboxGuaranteesDeliveryAcrossCrash() {
        // 模拟业务事务：先把业务写入 DB（此处省略），同时写入 outbox（同一事务）
        String id = UUID.randomUUID().toString();
        // 模拟事务：直接写入 outbox
        repo.saveOutbox(id, "payload-1");

        // 假设系统在此时崩溃，outbox 中的数据仍在 DB
        // 重启后由一个独立 Poller 负责把未发送的 outbox 消息发送出去
        List<OutboxRepository.OutboxMessage> unsent = repo.fetchUnsent();
        Assertions.assertEquals(1, unsent.size());

        // Poller 将消息发送到 broker，并在成功后把 outbox 标记为 sent
        for (OutboxRepository.OutboxMessage m : unsent) {
            broker.publish(new InMemoryBroker.Message(m.id, m.body));
            repo.markSent(m.id);
        }

        // 验证 broker 接收到了消息
        List<InMemoryBroker.Message> msgs = broker.pollAll();
        Assertions.assertEquals(1, msgs.size());
        Assertions.assertEquals(id, msgs.get(0).id);
    }
}

