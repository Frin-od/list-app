-- SOP V2.3 测试数据准备脚本
-- 使用前请确保 customer 表已有足够的客户记录
-- 执行: mysql -uroot -proot crm < docs/test-scripts/v2.3-prepare-test-data.sql

-- 准备标签
INSERT INTO tag (name, color, description, deleted, create_time, update_time)
VALUES
  ('VIP客户', '#ff0000', 'VIP', 0, NOW(), NOW()),
  ('老客', '#00ff00', '老客户', 0, NOW(), NOW()),
  ('忠实客户', '#00ffff', '忠实', 0, NOW(), NOW()),
  ('沉睡', '#888888', '沉睡', 0, NOW(), NOW()),
  ('休眠', '#aaaaaa', '休眠', 0, NOW(), NOW()),
  ('熟络', '#ffff00', '熟络', 0, NOW(), NOW()),
  ('活跃', '#ff00ff', '活跃', 0, NOW(), NOW()),
  ('新客', '#0000ff', '新客', 0, NOW(), NOW()),
  ('潜在', '#ffa500', '潜在', 0, NOW(), NOW()),
  ('重要', '#000000', '重要', 0, NOW(), NOW()),
  ('待跟进', '#888888', '待跟进', 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 获取刚插入标签的ID
SET @vip_id = (SELECT id FROM tag WHERE name = 'VIP客户' LIMIT 1);
SET @old_id = (SELECT id FROM tag WHERE name = '老客' LIMIT 1);
SET @loyal_id = (SELECT id FROM tag WHERE name = '忠实客户' LIMIT 1);
SET @dormant_id = (SELECT id FROM tag WHERE name = '沉睡' LIMIT 1);
SET @sleep_id = (SELECT id FROM tag WHERE name = '休眠' LIMIT 1);
SET @engaged_id = (SELECT id FROM tag WHERE name = '熟络' LIMIT 1);
SET @active_id = (SELECT id FROM tag WHERE name = '活跃' LIMIT 1);
SET @new_id = (SELECT id FROM tag WHERE name = '新客' LIMIT 1);
SET @prospect_id = (SELECT id FROM tag WHERE name = '潜在' LIMIT 1);
SET @important_id = (SELECT id FROM tag WHERE name = '重要' LIMIT 1);
SET @followup_id = (SELECT id FROM tag WHERE name = '待跟进' LIMIT 1);

-- 绑定标签到客户 (customer_id 1-14 需要存在)
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (1, @vip_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (2, @old_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (3, @loyal_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (4, @dormant_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (5, @sleep_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (6, @engaged_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (7, @active_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (8, @new_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (9, @prospect_id);

-- J10: customer 10 同时有 [沉睡, VIP]（沉睡在前，VIP在后，用于测试VIP优先）
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (10, @dormant_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (10, @vip_id);

-- J11: customer 11 = 90天无联系 (无标签)
UPDATE customer SET last_contact_time = DATE_SUB(NOW(), INTERVAL 100 DAY) WHERE id = 11;

-- J12: customer 12 = 亲密分>=70 + 复购>=3 + 成交>=1000 (无标签)
UPDATE customer SET intimacy_score = 80, rebuy_count = 5, deal_amount = 5000 WHERE id = 12;

-- J14: customer 14 = 普通标签 [重要, 待跟进]
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (14, @important_id);
INSERT IGNORE INTO customer_tag (customer_id, tag_id) VALUES (14, @followup_id);

-- 验证数据
SELECT '测试数据准备完成' AS status;
SELECT 'sop_step_template 记录数' AS check_item, COUNT(*) AS count FROM sop_step_template WHERE deleted = 0;
SELECT 'tag 记录数' AS check_item, COUNT(*) AS count FROM tag WHERE deleted = 0;
SELECT 'customer_tag 记录数' AS check_item, COUNT(*) AS count FROM customer_tag;
