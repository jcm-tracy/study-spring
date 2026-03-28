package com.example.studyspring.esb;

import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

import javax.sql.DataSource;
import java.util.Properties;

/**
 * MyBatis 配置工具类，用于创建 SqlSessionFactory。
 */
public class MyBatisConfig {
    private static SqlSessionFactory sqlSessionFactory;

    public static synchronized SqlSessionFactory getSqlSessionFactory(DataSource dataSource) {
        if (sqlSessionFactory == null) {
            Properties props = new Properties();
            props.put("dataSource", dataSource);
            sqlSessionFactory = new SqlSessionFactoryBuilder().build(props);
        }
        return sqlSessionFactory;
    }
}
