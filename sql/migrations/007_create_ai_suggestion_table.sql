-- CRM系统 - AI建议表创建脚本
-- 用于存储AI自动打标建议，支持人工审核流程

USE crm_db;

CREATE TABLE IF NOT EXISTS ai_suggestion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    customer_id BIGINT NOT NULL COMMENT '关联客户ID',
    suggested_tags TEXT COMMENT 'AI建议的标签（JSON格式）',
    reason TEXT COMMENT 'AI分析理由',
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态：PENDING-待审核，ACCEPTED-已采纳，REJECTED-已拒绝',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    process_time DATETIME COMMENT '处理时间（采纳或拒绝时间）',
    KEY idx_customer_id (customer_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI建议标签表';
