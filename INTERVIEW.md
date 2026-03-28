ESB 面试题要点（15 道，精简答案）

1. 什么是 ESB？它解决哪些问题？
- 答：企业级中间件，用于协议/格式转换、消息路由、编排、可靠投递和适配器复用，降低点对点耦合。

2. ESB 和 API Gateway 的区别？
- 答：ESB 聚焦内部系统集成（协议转换、编排、异步路由）；API Gateway 聚焦北向服务暴露（认证、限流、路由）。

3. 解释 EIP 中的 Content-Based Router、Splitter、Aggregator。
- 答：根据消息内容路由、将消息拆分为多个子消息、收集并聚合子消息为单个结果。

4. 如何在 ESB 中实现幂等性？
- 答：使用唯一消息 ID + 幂等存储（DB/Redis）或 outbox pattern，避免重复处理。

5. 如何处理失败消息？重试策略如何设计？
- 答：区分可重试/不可重试错误，使用重试次数 + 指数退避，最终落 DLQ，记录错误原因与元数据。

6. 说说事务一致性如何保证（跨多个系统）？
- 答：避免分布式强一致性，优先采用本地事务 + 补偿事务（Saga）或 outbox pattern + CDC（Debezium）。

7. MQ（Kafka/ActiveMQ）与 ESB 的关系？
- 答：MQ 提供消息传输与持久化，ESB 使用 MQ 实现解耦与异步路由；Kafka 适合事件流场景，ActiveMQ 更适合队列式集成。

8. 什么是 Dead Letter Queue（DLQ）？如何设计？
- 答：保存无法自动处理的消息，设计需要包含错误原因、重试计数、元数据和可回放机制。

9. 如何实现消息追踪与链路追踪？
- 答：在消息 header 中携带 traceId，接入 Zipkin/Jaeger，日志与指标包含 traceId。

10. ESB 中常见的适配器（connectors）有哪些？
- 答：HTTP/REST, SOAP, JMS/RabbitMQ/Kafka, JDBC, FTP/SFTP, SMTP, 文件系统等。

11. Describe the Outbox Pattern and why it’s used.
- 答：先在本地 DB 写入业务表 + outbox 表，再异步将 outbox 消息发到消息总线，保证原子性，避免丢消息或重复。

12. 如何在高并发下防止缓存击穿？
- 答：分布式锁、逻辑过期、双层缓存、预热与热点数据永不过期策略。

13. 常见的监控指标有哪些？
- 答：吞吐量(msg/s)、平均延迟、失败率、队列深度、消费者滞后、DLQ 大小。

14. 如何处理消息格式升级（向后/向前兼容）？
- 答：使用 schema versioning、保持兼容字段或做消息适配器，采用向后/向前兼容策略。

15. 给出一个幂等消费者的实现思路（伪代码）。
- 答：在消费前检查 idempotent_store 是否存在 messageId；若不存在，插入并处理；若存在，跳过。store 可使用 DB（with unique constraint）或 Redis set。


使用建议：准备 1-2 个可演示的 demo（如 Camel HTTP->JMS->DB，幂等 + DLQ），并能在 5-10 分钟内跑通。
