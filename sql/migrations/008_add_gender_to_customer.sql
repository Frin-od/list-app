-- CRM系统 - 客户表增加性别字段
-- 版本：008
-- 日期：2026-04-20

ALTER TABLE customer 
ADD COLUMN IF NOT EXISTS gender TINYINT DEFAULT 0 COMMENT '性别：0-未知，1-男，2-女' 
AFTER wechat_nickname;
