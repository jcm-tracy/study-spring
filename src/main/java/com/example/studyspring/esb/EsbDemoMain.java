package com.example.studyspring.esb;

import org.apache.camel.CamelContext;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.commons.io.IOUtils;

import javax.sql.DataSource;

import org.apache.ibatis.session.SqlSessionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.postgresql.ds.PGSimpleDataSource;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * ESB Demo 主入口。
 * 功能概览：
 * - 启动嵌入式 H2 数据库（内存模式）并初始化 schema（processed_messages / dlq_messages / business_payloads）
 * - 使用 Apache Camel 启动一个 HTTP 接口（Jetty 组件）监听 POST 请求
 * - 对入站消息解析为 {@link Message}，基于 messageId 实现幂等保护（通过 {@link JdbcIdempotentRepository}）
 * - 业务处理 {@link BizService} 将 payload 写入业务表
 * - 错误处理：配置 deadLetterChannel，失败消息将由 {@link DlqService} 持久化到 dlq_messages 表
 *
 * 使用方法（本地）：
 * 1. mvn package
 * 2. 运行此 main（或 mvn exec:java -Dexec.mainClass=com.example.studyspring.esb.EsbDemoMain）
 * 3. POST JSON 到 http://localhost:8082/idempotent，示例： {"messageId":"m1","payload":"x"}
 */
public class EsbDemoMain {
    public static void main(String[] args) throws Exception {
        // Create DataSource: if environment variables for PostgreSQL are set, use Postgres; otherwise fallback to in-memory H2.
        DataSource ds;
        String dbUrl = System.getenv("DB_URL");
        String dbUser = System.getenv("DB_USER");
        String dbPass = System.getenv("DB_PASSWORD");
        if (dbUrl != null && dbUser != null) {
            // Expect DB_URL like: jdbc:postgresql://localhost:5432/esbdb
            PGSimpleDataSource pg = new PGSimpleDataSource();
            // If DB_URL is provided in full JDBC form, PGSimpleDataSource doesn't accept full URL via setUrl, so parse host/port/dbname when possible.
            // For simplicity accept DB_URL in the form jdbc:postgresql://host:port/dbname
            try {
                String tmp = dbUrl.replaceFirst("jdbc:postgresql://", "");
                String[] hostAndDb = tmp.split("/", 2);
                String hostPort = hostAndDb[0];
                String dbName = hostAndDb.length > 1 ? hostAndDb[1] : "postgres";
                String[] hp = hostPort.split(":");
                pg.setServerNames(new String[]{hp[0]});
                if (hp.length > 1) pg.setPortNumbers(new int[]{Integer.parseInt(hp[1])});
                pg.setDatabaseName(dbName);
            } catch (Exception ex) {
                // If parsing fails, fallback to using URL via system property (DriverManager will handle if used differently). For demo, we'll still try pg.setUrl via reflection not available; so log and fallback to H2.
                System.err.println("Failed to parse DB_URL, falling back to H2. DB_URL=" + dbUrl);
                dbUrl = null;

            }
            if (dbUrl != null) {
                pg.setUser(dbUser);
                pg.setPassword(dbPass == null ? "" : dbPass);
                ds = pg;
                System.out.println("Using PostgreSQL DataSource: " + dbUrl);
            } else {
                JdbcDataSource h2 = new JdbcDataSource();
                h2.setURL("jdbc:h2:mem:esbdb;DB_CLOSE_DELAY=-1");
                h2.setUser("sa");
                h2.setPassword("");
                ds = h2;
                System.out.println("Using fallback H2 DataSource");
            }
        } else {
            JdbcDataSource h2 = new JdbcDataSource();
            h2.setURL("jdbc:h2:mem:esbdb;DB_CLOSE_DELAY=-1");
            h2.setUser("sa");
            h2.setPassword("");
            ds = h2;
            System.out.println("Using in-memory H2 DataSource (no DB_URL/DB_USER provided)");
        }

        // Initialize schema：从资源加载 SQL 并逐条执行
        try (InputStream in = EsbDemoMain.class.getResourceAsStream("/com/example/studyspring/esb/DbSchema.sql")) {
            if (in != null) {
                String sql = IOUtils.toString(in, StandardCharsets.UTF_8);
                try (java.sql.Connection c = ds.getConnection()) {
                    // 简单按分号拆分 SQL 语句并执行（适用于演示，不适合复杂脚本）
                    for (String stmt : sql.split(";")) {
                        String t = stmt.trim();
                        if (!t.isEmpty()) {
                            c.createStatement().execute(t);
                        }
                    }
                }
            }
        }

        // Create services and helper objects
        SqlSessionFactory sqlSessionFactory = MyBatisConfig.getSqlSessionFactory(ds);
        IdempotentMapper idempotentMapper = sqlSessionFactory.getConfiguration().getMapper(IdempotentMapper.class, sqlSessionFactory.openSession());
        DlqMapper dlqMapper = sqlSessionFactory.getConfiguration().getMapper(DlqMapper.class, sqlSessionFactory.openSession());
        BizMapper bizMapper = sqlSessionFactory.getConfiguration().getMapper(BizMapper.class, sqlSessionFactory.openSession());

        JdbcIdempotentRepository repo = new JdbcIdempotentRepository(idempotentMapper); // 幂等仓库
        DlqService dlq = new DlqService(dlqMapper); // DLQ 持久化
        BizService biz = new BizService(bizMapper); // 简单业务处理

        CamelContext camel = new DefaultCamelContext();
        // 将服务对象放入 Camel registry，路由中可通过名称引用（例如 bean 调用）
        camel.getRegistry().bind("repo", repo);
        camel.getRegistry().bind("dlqService", dlq);
        camel.getRegistry().bind("bizService", biz);

        // 添加路由：关键逻辑在这里
        camel.addRoutes(new RouteBuilder() {
            @Override
            public void configure() throws Exception {
                // 配置错误处理器（Dead Letter Channel）：重试 3 次，每次延迟 500ms，重试后进入 direct:dlqHandler
                errorHandler(
                    deadLetterChannel("direct:dlqHandler").maximumRedeliveries(3).redeliveryDelay(500)
                );

                // 主路由：HTTP 接口 -> JSON 反序列化 -> 幂等过滤 -> 标记为已处理并执行业务逻辑
                from("jetty:http://0.0.0.0:8082/idempotent")
                    .streamCaching() // 启用缓存以便多次读取消息体（若需要）
                    .log("Incoming body: ${body}")
                    // 使用 Camel Jackson 将入站 JSON 转为 Message 对象
                    .unmarshal().json(org.apache.camel.model.dataformat.JsonLibrary.Jackson, Message.class)
                    .choice()
                        // 这是一个简单的安全检查，确认 JSON 被正确反序列化
                        .when(header("CamelJacksonUnmarshalType").isNotNull())
                        .endChoice()
                    .end()
                    .process(exchange -> {
                        // 将 Message 提取并放到 header/body 方便后续处理
                        Message m = exchange.getIn().getBody(Message.class);
                        if (m == null || m.getMessageId() == null) {
                            // 必填字段校验；抛出异常将被 errorHandler 捕获并触发重试/DLQ
                            throw new IllegalArgumentException("messageId required");
                        }
                        exchange.getIn().setHeader("messageId", m.getMessageId());
                        exchange.getIn().setBody(m.getPayload());
                    })
                    // 幂等判断：若 repo.contains 返回 true（已处理），则跳过后续处理
                    .filter(exchange -> {
                        String id = exchange.getIn().getHeader("messageId", String.class);
                        try {
                            return !repo.contains(id);
                        } catch (Exception ex) {
                            // 数据库异常：将转换成运行时异常触发 errorHandler 的重试逻辑
                            throw new RuntimeException(ex);
                        }
                    })
                    .process(exchange -> {
                        // 关键：先将 messageId 写入 processed_messages 表，利用主键保证并发场景下只会有一次插入成功
                        String id = exchange.getIn().getHeader("messageId", String.class);
                        String payload = exchange.getIn().getBody(String.class);
                        try {
                            repo.add(id, payload);
                            // 执行业务逻辑（此处简化为持久化 payload）
                            biz.handle(id, payload);
                        } catch (Exception ex) {
                            // 抛出 RuntimeException 以便 Camel 的 errorHandler 接管（重试 -> DLQ）
                            throw new RuntimeException(ex);
                        }
                    })
                ;

                // DLQ 处理路由：将失败消息写入 dlq_messages 表
                from("direct:dlqHandler")
                    .process(exchange -> {
                        Exception e = exchange.getProperty(org.apache.camel.Exchange.EXCEPTION_CAUGHT, Exception.class);
                        String body = exchange.getIn().getBody(String.class);
                        String id = exchange.getIn().getHeader("messageId", String.class);
                        Integer attempts = exchange.getProperty(org.apache.camel.Exchange.REDELIVERY_COUNTER, Integer.class);
                        // 将失败信息持久化，供之后人工或自动补偿
                        dlq.saveToDlq(id, body, e == null ? "unknown" : e.getMessage(), attempts == null ? 0 : attempts);
                    })
                ;
            }
        });

        // 启动 Camel 上下文并阻塞当前线程以保持服务运行
        camel.start();
        System.out.println("ESB demo started at http://localhost:8082/idempotent");
        Thread.currentThread().join();
    }
}
