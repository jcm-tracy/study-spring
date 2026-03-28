package com.example.studyspring.esb;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;

/**
 * 演示用的简单业务处理服务。
 * 在真实系统中，这里会包含复杂的业务逻辑；为演示幂等效果，我们将 payload 写入 `business_payloads` 表。
 */
public class BizService {
    private final BizMapper bizMapper;

    public BizService(BizMapper bizMapper) {
        this.bizMapper = bizMapper;
    }

    /**
     * 处理业务逻辑并持久化业务 payload（简化为插入业务表）。
     */
    public void handle(String messageId, String payload) {
        bizMapper.insertPayload(messageId, payload);
    }
}
