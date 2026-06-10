-- ============================================================
-- FollowTask 优先级和隐藏态字段迁移
-- 创建日期: 2026-06-10
-- 描述: 添加 priority 和 hidden 字段支持任务合并
-- ============================================================

-- 1. 添加 priority 字段
ALTER TABLE follow_task
  ADD COLUMN priority VARCHAR(10) NOT NULL DEFAULT 'MEDIUM'
    COMMENT 'HIGH/MEDIUM/LOW 来自 SopStepVO.priority' AFTER status;

-- 2. 添加 hidden 字段
ALTER TABLE follow_task
  ADD COLUMN hidden TINYINT NOT NULL DEFAULT 0
    COMMENT '0=主任务 1=建议任务' AFTER priority;

-- 3. 添加复合索引
ALTER TABLE follow_task
  ADD INDEX idx_customer_hidden (customer_id, hidden, status);

-- 4. 验证字段已添加
SELECT 'follow_task 表结构' AS info;
DESCRIBE follow_task;

-- 5. 验证无老 taskType（应该在 014 脚本中已清理）
SELECT 'task_type 分布' AS info;
SELECT task_type, COUNT(*) AS count
FROM follow_task
WHERE deleted = 0
GROUP BY task_type
ORDER BY count DESC;
