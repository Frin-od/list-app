-- ============================================================
-- SOP 步骤模板数据库迁移脚本
-- 创建日期: 2026-06-10
-- 描述: 将硬编码的 STEP_TEMPLATES 迁移到数据库存储
-- ============================================================

-- 创建 sop_step_template 表
CREATE TABLE IF NOT EXISTS sop_step_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    stage VARCHAR(50) NOT NULL COMMENT '阶段代码: VIP, DORMANT, LOYAL_CUSTOMER, ENGAGED, NEW_CUSTOMER, PROSPECT',
    step_order INT NOT NULL COMMENT '步骤序号(从1开始)',
    title VARCHAR(100) NOT NULL COMMENT '步骤标题',
    description TEXT COMMENT '步骤详细说明',
    action_type VARCHAR(50) NOT NULL COMMENT '动作类型: MESSAGE, CALL, MEETING, MILESTONE',
    action_type_label VARCHAR(20) COMMENT '动作类型中文标签',
    priority VARCHAR(20) NOT NULL COMMENT '优先级: HIGH, MEDIUM, LOW',
    priority_label VARCHAR(20) COMMENT '优先级中文标签',
    due_days INT NOT NULL DEFAULT 0 COMMENT '距今N天执行',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用: 1=启用, 0=禁用',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '删除标记: 0=正常, 1=已删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_stage_order (stage, step_order),
    INDEX idx_stage (stage),
    INDEX idx_enabled_deleted (enabled, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SOP步骤模板表';

-- ============================================================
-- 插入 NEW_CUSTOMER 阶段 (5个步骤)
-- ============================================================
INSERT INTO sop_step_template (stage, step_order, title, description, action_type, action_type_label, priority, priority_label, due_days) VALUES
('NEW_CUSTOMER', 1, '发送欢迎信息', '通过企业微信发送个性化的欢迎消息，介绍自己的身份与可提供的支持。', 'MESSAGE', '消息', 'HIGH', '高', 0),
('NEW_CUSTOMER', 2, '48h内确认需求', '主动询问客户背景、当前痛点与目标。', 'MESSAGE', '消息', 'HIGH', '高', 2),
('NEW_CUSTOMER', 3, '推送产品资料/Demo', '根据初步需求推送匹配的案例或试用入口。', 'MESSAGE', '消息', 'MEDIUM', '中', 3),
('NEW_CUSTOMER', 4, '7天评估回复率', '若3天内未回复则换电话/语音触达一次。', 'CALL', '电话', 'MEDIUM', '中', 7),
('NEW_CUSTOMER', 5, '转入熟络SOP', '一旦客户持续回复，转入ENGAGED阶段流程。', 'MILESTONE', '里程碑', 'LOW', '低', 14);

-- ============================================================
-- 插入 ENGAGED 阶段 (5个步骤)
-- ============================================================
INSERT INTO sop_step_template (stage, step_order, title, description, action_type, action_type_label, priority, priority_label, due_days) VALUES
('ENGAGED', 1, '每周一次价值触达', '推送行业洞察/解决方案/客户成功故事。', 'MESSAGE', '消息', 'MEDIUM', '中', 3),
('ENGAGED', 2, '两周一次案例推送', '针对客户行业场景发送同类客户成功案例。', 'MESSAGE', '消息', 'MEDIUM', '中', 10),
('ENGAGED', 3, '每月一次需求回顾', '主动约15-30分钟电话或线上会，回顾需求进展。', 'MEETING', '会议', 'HIGH', '高', 15),
('ENGAGED', 4, '评估成交阶段', '若客户有明确预算/决策时间点，评估推进成交。', 'MESSAGE', '消息', 'HIGH', '高', 20),
('ENGAGED', 5, '转入老客SOP', '首次成交后切换至LOYAL_CUSTOMER阶段。', 'MILESTONE', '里程碑', 'LOW', '低', 30);

-- ============================================================
-- 插入 LOYAL_CUSTOMER 阶段 (5个步骤)
-- ============================================================
INSERT INTO sop_step_template (stage, step_order, title, description, action_type, action_type_label, priority, priority_label, due_days) VALUES
('LOYAL_CUSTOMER', 1, '季度价值复盘', '每季度邀请客户复盘合作效果，呈现数据回报。', 'MEETING', '会议', 'HIGH', '高', 30),
('LOYAL_CUSTOMER', 2, '新功能优先体验', '新功能/新品上线优先邀请体验并收集反馈。', 'MESSAGE', '消息', 'MEDIUM', '中', 14),
('LOYAL_CUSTOMER', 3, '节日关怀与生日礼', '在客户生日/重要节日发送定制化祝福与小礼。', 'MESSAGE', '消息', 'LOW', '低', 7),
('LOYAL_CUSTOMER', 4, '推荐复购/升级方案', '基于使用情况推荐升级套餐或互补产品。', 'MESSAGE', '消息', 'MEDIUM', '中', 21),
('LOYAL_CUSTOMER', 5, '转介绍激励', '邀请客户参与转介绍计划，给予双方权益。', 'MESSAGE', '消息', 'LOW', '低', 60);

-- ============================================================
-- 插入 DORMANT 阶段 (5个步骤)
-- ============================================================
INSERT INTO sop_step_template (stage, step_order, title, description, action_type, action_type_label, priority, priority_label, due_days) VALUES
('DORMANT', 1, '激活推送', '发送1条关怀型信息（如问候、节日、季节话题）。', 'MESSAGE', '消息', 'HIGH', '高', 0),
('DORMANT', 2, '14天无回应降级', '若客户14天内无任何回复，标记为低优先级。', 'MILESTONE', '里程碑', 'LOW', '低', 14),
('DORMANT', 3, '专属优惠唤醒', '提供限时折扣/试用延长/独家福利唤醒兴趣。', 'MESSAGE', '消息', 'MEDIUM', '中', 7),
('DORMANT', 4, '30天评估激活效果', '汇总激活触达次数与回应情况，决定是否继续或归档。', 'MILESTONE', '里程碑', 'LOW', '低', 30),
('DORMANT', 5, '标记流失或继续激活', '若仍无回应，转入低频维护；若有回应，重新评估阶段。', 'MILESTONE', '里程碑', 'LOW', '低', 45);

-- ============================================================
-- 插入 PROSPECT 阶段 (4个步骤)
-- ============================================================
INSERT INTO sop_step_template (stage, step_order, title, description, action_type, action_type_label, priority, priority_label, due_days) VALUES
('PROSPECT', 1, '一周一次轻触达', '推送轻量内容（行业资讯/小贴士），避免过度打扰。', 'MESSAGE', '消息', 'LOW', '低', 5),
('PROSPECT', 2, '需求挖掘对话', '通过1-2个开放式问题引导客户说出具体场景。', 'MESSAGE', '消息', 'MEDIUM', '中', 10),
('PROSPECT', 3, '评估购买意向', '观察客户回复频率与内容深度，判断是否进入下一阶段。', 'MILESTONE', '里程碑', 'MEDIUM', '中', 20),
('PROSPECT', 4, '转入新客/熟络SOP', '若客户有明确意向，转入NEW_CUSTOMER或ENGAGED阶段。', 'MILESTONE', '里程碑', 'LOW', '低', 30);

-- ============================================================
-- 插入 VIP 阶段 (3个步骤)
-- ============================================================
INSERT INTO sop_step_template (stage, step_order, title, description, action_type, action_type_label, priority, priority_label, due_days) VALUES
('VIP', 1, '专属客户经理', '指定一位资深经理全程对接，避免频繁换人。', 'MILESTONE', '里程碑', 'HIGH', '高', 0),
('VIP', 2, '1v1定制方案', '基于客户业务目标定制专属产品/服务组合方案。', 'MEETING', '会议', 'HIGH', '高', 7),
('VIP', 3, '季度高管回访', '每季度安排公司高管回访，强化关系。', 'MEETING', '会议', 'HIGH', '高', 30);

-- ============================================================
-- 清理 sop_message_template 表的历史重复数据
-- ============================================================
-- 删除同一 stage + step_title 组合中 id 较大的重复记录（保留最早的）
DELETE smt1 FROM sop_message_template smt1
INNER JOIN sop_message_template smt2
WHERE smt1.id > smt2.id
  AND smt1.stage = smt2.stage
  AND smt1.step_title = smt2.step_title
  AND smt1.deleted = 1
  AND smt2.deleted = 1;
