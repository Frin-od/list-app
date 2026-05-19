USE crm_db;

CREATE TABLE IF NOT EXISTS chat_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    customer_id BIGINT COMMENT '关联客户ID',
    wechat_id VARCHAR(255) COMMENT '微信唯一ID',
    content TEXT COMMENT '聊天内容',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记：0-未删除，1-已删除',
    KEY idx_customer_id (customer_id),
    KEY idx_wechat_id (wechat_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天记录表';
