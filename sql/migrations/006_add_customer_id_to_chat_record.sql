USE crm_db;

-- 添加 customer_id 字段，如果字段不存在则添加
ALTER TABLE chat_record 
ADD COLUMN customer_id BIGINT COMMENT '关联客户ID' AFTER id;

-- 添加索引，如果索引不存在则添加
ALTER TABLE chat_record 
ADD INDEX idx_customer_id (customer_id);
