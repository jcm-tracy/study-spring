-- 创建 processed_messages 表用于幂等检查
CREATE TABLE IF NOT EXISTS processed_messages (
    message_id VARCHAR(255) PRIMARY KEY,
    processed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    payload TEXT
);

-- 创建 business_payloads 表用于存储业务数据
CREATE TABLE IF NOT EXISTS business_payloads (
    id SERIAL PRIMARY KEY,
    message_id VARCHAR(255) UNIQUE REFERENCES processed_messages(message_id),
    payload TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 创建 dlq_messages 表用于死信队列
CREATE TABLE IF NOT EXISTS dlq_messages (
    id SERIAL PRIMARY KEY,
    message_id VARCHAR(255),
    payload TEXT,
    error_message TEXT,
    attempts INTEGER,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 为DLQ表创建索引以提高查询性能
CREATE INDEX IF NOT EXISTS idx_dlq_message_id ON dlq_messages(message_id);
CREATE INDEX IF NOT EXISTS idx_dlq_created_at ON dlq_messages(created_at);