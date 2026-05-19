-- 清理重复标签：保留 id 最小的，删除其余
DELETE t1 FROM tag t1
INNER JOIN tag t2
WHERE t1.name = t2.name AND t1.id > t2.id;

-- 添加唯一约束
ALTER TABLE tag ADD UNIQUE KEY uk_name (name);
