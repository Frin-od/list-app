USE crm_db;

ALTER TABLE customer
    CHANGE COLUMN wx_external_userid wechat_id VARCHAR(255) COMMENT '微信唯一ID',
    ADD COLUMN wechat_nickname VARCHAR(100) COMMENT '微信昵称' AFTER wechat_id,
    DROP COLUMN company,
    ADD COLUMN customer_profile TEXT COMMENT '客户画像（AI分析预留）' AFTER remark;
