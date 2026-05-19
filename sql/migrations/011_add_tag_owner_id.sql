-- 标签表增加 owner_id 字段，实现公/私标签分离
ALTER TABLE tag ADD COLUMN owner_id BIGINT COMMENT '所有者ID：NULL=公共标签，非NULL=私有标签' AFTER deleted;

-- 将现有所有标签标记为公共标签（升级兼容）
UPDATE tag SET owner_id = NULL WHERE owner_id IS NULL;
