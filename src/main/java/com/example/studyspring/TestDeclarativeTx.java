package com.example.studyspring;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;
import javax.sql.DataSource;

@Configuration
@EnableTransactionManagement // 启用事务管理
public class TestDeclarativeTx {

    // 1. 配置一个内存数据源（H2数据库，无需真实数据库）
    @Bean
    public DataSource dataSource() {
        return new EmbeddedDatabaseBuilder()
                .setType(EmbeddedDatabaseType.H2)
                .build();
    }

    // 2. 配置事务管理器
    @Bean
    public DataSourceTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    // 3. 通过 @Bean 显式注册业务服务，使用@Transactional注解
    @Bean
    public AccountService accountService() {
        return new AccountService();
    }

    public static class AccountService {
        @Transactional // ★★★ 关键注解，此方法将拥有事务 ★★★
        public void transferMoney() {
            System.out.println("执行转账核心业务逻辑...");
            // 这里可以模拟数据库操作
            // throw new RuntimeException("模拟业务异常，触发回滚"); // 可以放开这行注释测试回滚
        }
    }

    public static void main(String[] args) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(TestDeclarativeTx.class);
        AccountService accountService = context.getBean(AccountService.class);

        System.out.println("=== 开始调用事务方法 ===");
        try {
            accountService.transferMoney(); // ★★★ 这行调用将被TransactionInterceptor拦截 ★★★
            System.out.println("事务方法调用完成。");
        } catch (Exception e) {
            System.out.println("捕获到异常：" + e.getMessage());
        }

        context.close();
    }
}