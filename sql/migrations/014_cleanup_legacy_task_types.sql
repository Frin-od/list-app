-- ============================================================
-- 清理 FollowTask 历史 taskType 脏数据
-- 创建日期: 2026-06-10
-- 描述: 清理 V2.1 老 taskType 和空格不一致导致的重复数据
-- ============================================================

-- 1. 软删 V2.1 老 taskType
UPDATE follow_task SET deleted = 1, update_time = NOW()
WHERE deleted = 0 AND task_type IN ('FIRST_CONTACT', 'INTERVAL', 'LOW_INTIMACY');

-- 2. 修复空格不一致的 taskType（全角→半角）
UPDATE follow_task SET task_type = 'PROSPECT:转入新客/熟络 SOP', update_time = NOW()
WHERE deleted = 0 AND task_type = 'PROSPECT:转入新客/熟络SOP';

-- 3. 验证清理结果
SELECT '清理后 task_type 分布' AS info;
SELECT task_type, COUNT(*) AS count
FROM follow_task
WHERE deleted = 0
GROUP BY task_type
ORDER BY count DESC;
