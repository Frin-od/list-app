-- 亲密关系评分迁移脚本
-- 为 customer 表添加 intimacy_score 字段，用于红绿灯风控系统

USE crm_db;

ALTER TABLE customer
    ADD COLUMN intimacy_score INT DEFAULT 0 COMMENT '亲密关系评分(0-100)，用于风控判断'
    AFTER last_contact_time;
