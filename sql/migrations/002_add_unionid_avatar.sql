-- 迁移脚本 002: 为 customer 表添加 union_id 和 avatar_url 字段
-- 执行时机: 如果数据库是从 init.sql 创建的，则不需要执行此脚本

USE crm_db;

ALTER TABLE customer ADD COLUMN IF NOT EXISTS union_id VARCHAR(100) COMMENT '企业微信union_id';
ALTER TABLE customer ADD COLUMN IF NOT EXISTS avatar_url VARCHAR(255) COMMENT '头像URL';

CREATE UNIQUE INDEX IF NOT EXISTS idx_customer_union_id ON customer(union_id);
