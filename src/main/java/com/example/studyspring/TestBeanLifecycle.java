package com.example.studyspring;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * @author lenovo-pc
 */
@Configuration
public class TestBeanLifecycle {

    @Bean(initMethod = "customInit", destroyMethod = "customDestroy")
    public LifecycleDemoBean lifecycleDemoBean() {
        return new LifecycleDemoBean();
    }

    public static class LifecycleDemoBean {
        public LifecycleDemoBean() {
            System.out.println("1. 构造函数执行...");
        }

        @PostConstruct
        public void postConstruct() {
            System.out.println("2. @PostConstruct方法执行...");
        }

        public void customInit() {
            System.out.println("3. init-method执行...");
        }

        @PreDestroy
        public void preDestroy() {
            System.out.println("4. @PreDestroy方法执行...");
        }

        public void customDestroy() {
            System.out.println("5. destroy-method执行...");
        }
    }

    public static void main(String[] args) {
        System.out.println("=== 开始创建容器，Bean即将被创建 ===");
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(TestBeanLifecycle.class);

        System.out.println("\n=== 获取Bean，触发初始化完成 ===");
        LifecycleDemoBean bean = context.getBean(LifecycleDemoBean.class);

        System.out.println("\n=== 关闭容器，Bean即将被销毁 ===");
        context.close(); // 触发Bean的销毁流程
    }
}