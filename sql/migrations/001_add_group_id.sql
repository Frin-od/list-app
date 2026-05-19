-- 迁移脚本 001: 为 tag 表添加 group_id 字段
-- 执行时机: 如果数据库是从 init.sql 创建的，则不需要执行此脚本

USE crm_db;

ALTER TABLE tag ADD COLUMN IF NOT EXISTS group_id BIGINT DEFAULT 0 COMMENT '标签分组ID';
