package com.example.crm.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseMigrationRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseMigrationRunner.class);

    private final JdbcTemplate jdbcTemplate;

    public DatabaseMigrationRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        migrateOwnerId();
        migrateDropSort();
        migrateFollowTask();
        migrateCustomerTransactionFields();
        migrateCustomerTrackTable();
        migrateCustomerRadarFields();
        migrateSopMessageTemplate();
        migrateSopExecution();
        migrateSopStepTemplate();
    }

    private void migrateOwnerId() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tag' AND COLUMN_NAME = 'owner_id'",
                    Integer.class
            );
            if (count != null && count > 0) {
                log.info("tag.owner_id 列已存在，跳过");
                return;
            }
            log.info("添加 tag.owner_id 列...");
            jdbcTemplate.execute("ALTER TABLE tag ADD COLUMN owner_id BIGINT " +
                    "COMMENT '所有者ID：NULL=公共标签，非NULL=私有标签' AFTER deleted");
            int updated = jdbcTemplate.update("UPDATE tag SET owner_id = NULL");
            log.info("owner_id 列添加成功，已设置 {} 条历史标签为公共标签", updated);
        } catch (Exception e) {
            log.error("owner_id 迁移失败", e);
        }
    }

    private void migrateDropSort() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tag' AND COLUMN_NAME = 'sort'",
                    Integer.class
            );
            if (count != null && count > 0) {
                log.info("删除 tag.sort 列...");
                jdbcTemplate.execute("ALTER TABLE tag DROP COLUMN sort");
                log.info("tag.sort 列已删除");
            } else {
                log.info("tag.sort 列已不存在，跳过");
            }
        } catch (Exception e) {
            log.error("sort 列删除失败", e);
        }
    }

    private void migrateFollowTask() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.TABLES " +
                    "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'follow_task'",
                    Integer.class
            );
            if (count != null && count > 0) {
                log.info("follow_task 表已存在，跳过");
                return;
            }
            log.info("创建 follow_task 表...");
            jdbcTemplate.execute(
                "CREATE TABLE follow_task (" +
                "  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID'," +
                "  customer_id BIGINT NOT NULL COMMENT '关联客户ID'," +
                "  task_type VARCHAR(32) NOT NULL COMMENT '任务类型: FIRST_CONTACT/INTERVAL/LOW_INTIMACY'," +
                "  trigger_time DATETIME COMMENT '触发时间'," +
                "  status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING/OVERDUE/DONE'," +
                "  sop_template_id BIGINT COMMENT '关联SOP模板ID(可空)'," +
                "  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                "  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'," +
                "  create_by BIGINT COMMENT '创建人'," +
                "  update_by BIGINT COMMENT '更新人'," +
                "  deleted INT DEFAULT 0 COMMENT '逻辑删除: 0=未删除 1=已删除'," +
                "  INDEX idx_customer_id (customer_id)," +
                "  INDEX idx_status (status)," +
                "  INDEX idx_task_type (task_type)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跟进任务表'"
            );
            log.info("follow_task 表创建成功");
        } catch (Exception e) {
            log.error("follow_task 表创建失败", e);
        }
    }

    private void migrateCustomerTransactionFields() {
        String[] columns = {"deal_amount", "rebuy_count", "last_deal_time"};
        String[] defs = {
            "ALTER TABLE customer ADD COLUMN deal_amount DECIMAL(12,2) DEFAULT 0 COMMENT '累计成交金额' AFTER intimacy_score",
            "ALTER TABLE customer ADD COLUMN rebuy_count INT DEFAULT 0 COMMENT '复购次数' AFTER deal_amount",
            "ALTER TABLE customer ADD COLUMN last_deal_time DATETIME COMMENT '最近成交时间' AFTER rebuy_count"
        };
        for (int i = 0; i < columns.length; i++) {
            try {
                Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'customer' AND COLUMN_NAME = '" + columns[i] + "'",
                    Integer.class
                );
                if (count != null && count > 0) {
                    log.info("customer.{} 列已存在，跳过", columns[i]);
                    continue;
                }
                log.info("添加 customer.{} 列...", columns[i]);
                jdbcTemplate.execute(defs[i]);
                log.info("customer.{} 列添加成功", columns[i]);
            } catch (Exception e) {
                log.error("customer.{} 列添加失败", columns[i], e);
            }
        }
    }

    private void migrateCustomerRadarFields() {
        String[] columns = {"closing_probability", "ai_insight_summary", "recommended_product", "personalized_reminder", "last_ai_analysis_time", "analysis_tier"};
        String[] defs = {
            "ALTER TABLE customer ADD COLUMN closing_probability INT DEFAULT 0 COMMENT '成交概率(0-100)' AFTER last_deal_time",
            "ALTER TABLE customer ADD COLUMN ai_insight_summary TEXT COMMENT 'AI洞察摘要' AFTER closing_probability",
            "ALTER TABLE customer ADD COLUMN recommended_product VARCHAR(500) COMMENT 'AI推荐产品' AFTER ai_insight_summary",
            "ALTER TABLE customer ADD COLUMN personalized_reminder VARCHAR(1000) COMMENT '个性化提醒' AFTER recommended_product",
            "ALTER TABLE customer ADD COLUMN last_ai_analysis_time DATETIME COMMENT '最后AI分析时间' AFTER personalized_reminder",
            "ALTER TABLE customer ADD COLUMN analysis_tier INT DEFAULT 0 COMMENT '分析层级(1=深度/2=标准/3=轻量)' AFTER last_ai_analysis_time"
        };
        for (int i = 0; i < columns.length; i++) {
            try {
                Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'customer' AND COLUMN_NAME = '" + columns[i] + "'",
                    Integer.class
                );
                if (count != null && count > 0) {
                    log.info("customer.{} 列已存在，跳过", columns[i]);
                    continue;
                }
                log.info("添加 customer.{} 列...", columns[i]);
                jdbcTemplate.execute(defs[i]);
                log.info("customer.{} 列添加成功", columns[i]);
            } catch (Exception e) {
                log.error("customer.{} 列添加失败", columns[i], e);
            }
        }
    }

    private void migrateCustomerTrackTable() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'customer_track'",
                Integer.class
            );
            if (count != null && count > 0) {
                log.info("customer_track 表已存在，跳过");
                return;
            }
            log.info("创建 customer_track 表...");
            jdbcTemplate.execute(
                "CREATE TABLE customer_track (" +
                "  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID'," +
                "  customer_id BIGINT NOT NULL COMMENT '关联客户ID'," +
                "  action_type VARCHAR(32) NOT NULL COMMENT '行为类型: TAG_CHANGE/IMPORT_TRANSACTION/CONTACT/FOLLOW_UP'," +
                "  action_detail VARCHAR(500) COMMENT '行为详情(JSON格式)'," +
                "  operator_id BIGINT COMMENT '操作人ID'," +
                "  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                "  INDEX idx_customer_id (customer_id)," +
                "  INDEX idx_action_type (action_type)," +
                "  INDEX idx_create_time (create_time)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户行为轨迹表'"
            );
            log.info("customer_track 表创建成功");
        } catch (Exception e) {
            log.error("customer_track 表创建失败", e);
        }
    }

    private void migrateSopMessageTemplate() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sop_message_template'",
                Integer.class
            );
            if (count != null && count > 0) {
                log.info("sop_message_template 表已存在，跳过建表");
            } else {
                log.info("创建 sop_message_template 表...");
                jdbcTemplate.execute(
                    "CREATE TABLE sop_message_template (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID'," +
                    "  stage VARCHAR(32) NOT NULL COMMENT 'SOP 阶段'," +
                    "  step_title VARCHAR(64) NOT NULL COMMENT '步骤标题'," +
                    "  template_content VARCHAR(2000) NOT NULL COMMENT '默认话术，含 {name} 等占位符'," +
                    "  enabled TINYINT DEFAULT 1," +
                    "  create_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                    "  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                    "  deleted INT DEFAULT 0," +
                    "  UNIQUE KEY uk_stage_title (stage, step_title, deleted)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SOP 节点默认话术模板表'"
                );
                log.info("sop_message_template 表创建成功");
            }

            // 启动时若表为空，按 6 阶段 × 步骤数填充默认话术
            Integer rowCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sop_message_template WHERE deleted = 0", Integer.class);
            if (rowCount == null || rowCount == 0) {
                log.info("sop_message_template 表为空，开始填充默认话术...");
                seedDefaultTemplates();
            } else {
                // 检测是否上一版误填的 [内部动作] ... 数据（错误内容），如有则清空重置
                Integer badDataCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sop_message_template WHERE deleted = 0 AND template_content LIKE '[内部动作]%'",
                    Integer.class);
                if (badDataCount != null && badDataCount > 0) {
                    log.warn("检测到 {} 条旧版 [内部动作] 话术（错误数据），清空重置", badDataCount);
                    jdbcTemplate.update("UPDATE sop_message_template SET deleted = 1 WHERE template_content LIKE '[内部动作]%' AND deleted = 0");
                    seedDefaultTemplates();
                } else {
                    log.info("sop_message_template 已有 {} 条记录，跳过初始化", rowCount);
                }
            }
        } catch (Exception e) {
            log.error("sop_message_template 迁移失败", e);
        }
    }

    private void seedDefaultTemplates() {
        // [stage, stepTitle, templateContent]
        // 原则：
        // - MESSAGE 步骤：填真对外话术（"X 总您好..."），可发给客户
        // - CALL/MEETING/MILESTONE 步骤：template_content 留空（schema NOT NULL 约束，故用 ''）
        //   此类步骤不需要话术，只是销售要做的内部动作
        Object[][] seeds = new Object[][] {
            // ===== NEW_CUSTOMER (5) =====
            {"NEW_CUSTOMER", "发送欢迎信息",
                "亲爱的 {name}，欢迎咨询！我是您的专属顾问，后续我会持续为您推送专属产品资料和优惠活动。如有任何问题随时联系我～"},
            {"NEW_CUSTOMER", "48h 内确认需求",
                "{name} 您好，距离上次沟通已 2 天，想再次确认一下您的具体需求：希望了解哪类产品？预算范围是？方便的话请回复 1-2 个关键词，我为您精准推荐。"},
            {"NEW_CUSTOMER", "推送产品资料/Demo",
                "{name} 您好，根据您上次提到的需求，我整理了一份产品资料/Demo 链接，麻烦抽空看看：<链接>。看完有任何疑问都可以问我。"},
            {"NEW_CUSTOMER", "7 天评估回复率", ""},  // CALL
            {"NEW_CUSTOMER", "转入熟络 SOP", ""},     // MILESTONE

            // ===== ENGAGED (5) =====
            {"ENGAGED", "每周一次价值触达",
                "{name} 您好，本周行业有一则新动态：<摘要>。与我们之前沟通的 <需求点> 高度相关，分享给您参考。"},
            {"ENGAGED", "两周一次案例推送",
                "{name} 您好，分享一个与您情况类似的客户案例：<简介>。仅供您参考，看看是否有启发。"},
            {"ENGAGED", "每月一次需求回顾", ""},       // MEETING
            {"ENGAGED", "评估成交阶段",
                "{name} 您好，回顾我们的沟通，您当前是否考虑开始采购？如有任何决策上的顾虑告诉我，我们一起想办法解决。"},
            {"ENGAGED", "转入老客 SOP", ""},           // MILESTONE

            // ===== LOYAL_CUSTOMER (5) =====
            {"LOYAL_CUSTOMER", "季度价值复盘", ""},   // MEETING
            {"LOYAL_CUSTOMER", "新功能优先体验",
                "{name} 您好，您是我们尊贵的 VIP 用户，新功能 <功能名> 优先邀请您体验，体验期还享专属折扣。"},
            {"LOYAL_CUSTOMER", "节日关怀与生日礼",
                "{name} 您好，节日/生日到了！为您准备了一份专属小礼，请查收。"},
            {"LOYAL_CUSTOMER", "推荐复购/升级方案",
                "{name} 您好，根据您的使用情况，向您推荐 <产品/方案> 升级版，享受更高级别服务。"},
            {"LOYAL_CUSTOMER", "转介绍激励",
                "{name} 您好，若您身边有朋友也需要类似服务，推荐成功将获得 <激励>，期待您的推荐。"},

            // ===== DORMANT (5) =====
            {"DORMANT", "激活推送",
                "{name} 您好！好久没联系了，最近一切都好吧？为您准备了一张专属优惠券：<code>，有效期 7 天，欢迎回来看看～"},
            {"DORMANT", "14 天无回应降级", ""},       // MILESTONE
            {"DORMANT", "专属优惠唤醒",
                "{name} 您好，为了表达对您的重视，特别为您准备了一份 <金额/折扣> 的独家优惠，希望您还满意。"},
            {"DORMANT", "30 天评估激活效果", ""},     // MILESTONE
            {"DORMANT", "标记流失或继续激活", ""},   // MILESTONE

            // ===== PROSPECT (4) =====
            {"PROSPECT", "一周一次轻触达",
                "{name} 您好，本周有一个 <主题> 主题分享觉得您可能感兴趣，<简介>。希望对您有帮助。"},
            {"PROSPECT", "需求挖掘对话",
                "{name} 您好，最近您是否有遇到 <痛点> 的困扰？我整理了一些解决方案，方便的话我们可以聊聊。"},
            {"PROSPECT", "评估购买意向", ""},         // MILESTONE
            {"PROSPECT", "转入新客/熟络 SOP", ""},     // MILESTONE

            // ===== VIP (3) =====
            {"VIP", "专属客户经理", ""},               // MILESTONE
            {"VIP", "1v1 定制方案", ""},               // MEETING
            {"VIP", "季度高管回访", ""}                // MEETING
        };
        int inserted = 0;
        for (Object[] row : seeds) {
            try {
                jdbcTemplate.update(
                    "INSERT INTO sop_message_template (stage, step_title, template_content, enabled) VALUES (?, ?, ?, 1)",
                    row[0], row[1], row[2]
                );
                inserted++;
            } catch (Exception e) {
                log.warn("插入话术失败: stage={}, title={}, err={}", row[0], row[1], e.getMessage());
            }
        }
        log.info("sop_message_template 默认话术填充完成，共 {} 条", inserted);
    }

    private void migrateSopExecution() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sop_execution'",
                Integer.class
            );
            if (count != null && count > 0) {
                log.info("sop_execution 表已存在，检查 action_detail 列...");
                Integer adCol = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sop_execution' AND COLUMN_NAME = 'action_detail'",
                    Integer.class);
                if (adCol == null || adCol == 0) {
                    log.info("补充 sop_execution.action_detail 列...");
                    jdbcTemplate.execute("ALTER TABLE sop_execution ADD COLUMN action_detail VARCHAR(500) COMMENT '行为详情(电话/会议/里程碑备注)' AFTER message_content");
                }
                return;
            }
            log.info("创建 sop_execution 表...");
            jdbcTemplate.execute(
                "CREATE TABLE sop_execution (" +
                "  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID'," +
                "  follow_task_id BIGINT NOT NULL," +
                "  customer_id BIGINT NOT NULL," +
                "  stage VARCHAR(32) NOT NULL," +
                "  step_title VARCHAR(64) NOT NULL," +
                "  action_type VARCHAR(16) NOT NULL," +
                "  message_content VARCHAR(2000)," +
                "  action_detail VARCHAR(500) COMMENT '行为详情(电话/会议/里程碑备注)'," +
                "  wecom_msgid VARCHAR(64)," +
                "  wecom_response_code INT," +
                "  wecom_response_msg VARCHAR(200)," +
                "  status VARCHAR(16) NOT NULL DEFAULT 'SENT'," +
                "  executed_at DATETIME NOT NULL," +
                "  executed_by BIGINT," +
                "  verification_status VARCHAR(16) DEFAULT 'PENDING'," +
                "  verification_checked_at DATETIME," +
                "  verification_match_id BIGINT," +
                "  create_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "  INDEX idx_follow_task (follow_task_id)," +
                "  INDEX idx_customer (customer_id)," +
                "  INDEX idx_executed_at (executed_at)," +
                "  INDEX idx_verification (verification_status)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SOP 节点执行记录表'"
            );
            log.info("sop_execution 表创建成功");
        } catch (Exception e) {
            log.error("sop_execution 表创建失败", e);
        }
    }

    private void migrateSopStepTemplate() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sop_step_template'",
                Integer.class
            );
            if (count == null || count == 0) {
                log.info("创建 sop_step_template 表...");
                jdbcTemplate.execute(
                    "CREATE TABLE sop_step_template (" +
                    "  id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                    "  stage VARCHAR(50) NOT NULL," +
                    "  step_order INT NOT NULL," +
                    "  title VARCHAR(100) NOT NULL," +
                    "  description TEXT," +
                    "  action_type VARCHAR(50) NOT NULL," +
                    "  action_type_label VARCHAR(20)," +
                    "  priority VARCHAR(20) NOT NULL," +
                    "  priority_label VARCHAR(20)," +
                    "  due_days INT NOT NULL DEFAULT 0," +
                    "  enabled TINYINT NOT NULL DEFAULT 1," +
                    "  deleted TINYINT NOT NULL DEFAULT 0," +
                    "  create_time DATETIME DEFAULT CURRENT_TIMESTAMP," +
                    "  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                    "  UNIQUE KEY uk_stage_order (stage, step_order)," +
                    "  INDEX idx_stage_enabled (stage, enabled, deleted)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SOP步骤模板表'"
                );
                log.info("sop_step_template 表创建成功");
            } else {
                log.info("sop_step_template 表已存在，跳过建表");
            }

            Integer rowCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sop_step_template WHERE deleted = 0", Integer.class);
            if (rowCount == null || rowCount == 0) {
                log.info("sop_step_template 表为空，开始填充 27 条种子数据...");
                seedStepTemplates();
            } else {
                log.info("sop_step_template 已有 {} 条记录，跳过初始化", rowCount);
            }
        } catch (Exception e) {
            log.error("sop_step_template 迁移失败", e);
        }
    }

    private void seedStepTemplates() {
        Object[][] seeds = new Object[][] {
            // NEW_CUSTOMER (5)
            {"NEW_CUSTOMER", 1, "发送欢迎信息", "通过企业微信发送个性化的欢迎消息，介绍自己的身份与可提供的支持。", "MESSAGE", "消息", "HIGH", "高", 0},
            {"NEW_CUSTOMER", 2, "48h内确认需求", "主动询问客户背景、当前痛点与目标。", "MESSAGE", "消息", "HIGH", "高", 2},
            {"NEW_CUSTOMER", 3, "推送产品资料/Demo", "根据初步需求推送匹配的案例或试用入口。", "MESSAGE", "消息", "MEDIUM", "中", 3},
            {"NEW_CUSTOMER", 4, "7天评估回复率", "若3天内未回复则换电话/语音触达一次。", "CALL", "电话", "MEDIUM", "中", 7},
            {"NEW_CUSTOMER", 5, "转入熟络SOP", "一旦客户持续回复，转入ENGAGED阶段流程。", "MILESTONE", "里程碑", "LOW", "低", 14},
            // ENGAGED (5)
            {"ENGAGED", 1, "每周一次价值触达", "推送行业洞察/解决方案/客户成功故事。", "MESSAGE", "消息", "MEDIUM", "中", 3},
            {"ENGAGED", 2, "两周一次案例推送", "针对客户行业场景发送同类客户成功案例。", "MESSAGE", "消息", "MEDIUM", "中", 10},
            {"ENGAGED", 3, "每月一次需求回顾", "主动约15-30分钟电话或线上会，回顾需求进展。", "MEETING", "会议", "HIGH", "高", 15},
            {"ENGAGED", 4, "评估成交阶段", "若客户有明确预算/决策时间点，评估推进成交。", "MESSAGE", "消息", "HIGH", "高", 20},
            {"ENGAGED", 5, "转入老客SOP", "首次成交后切换至LOYAL_CUSTOMER阶段。", "MILESTONE", "里程碑", "LOW", "低", 30},
            // LOYAL_CUSTOMER (5)
            {"LOYAL_CUSTOMER", 1, "季度价值复盘", "每季度邀请客户复盘合作效果，呈现数据回报。", "MEETING", "会议", "HIGH", "高", 30},
            {"LOYAL_CUSTOMER", 2, "新功能优先体验", "新功能/新品上线优先邀请体验并收集反馈。", "MESSAGE", "消息", "MEDIUM", "中", 14},
            {"LOYAL_CUSTOMER", 3, "节日关怀与生日礼", "在客户生日/重要节日发送定制化祝福与小礼。", "MESSAGE", "消息", "LOW", "低", 7},
            {"LOYAL_CUSTOMER", 4, "推荐复购/升级方案", "基于使用情况推荐升级套餐或互补产品。", "MESSAGE", "消息", "MEDIUM", "中", 21},
            {"LOYAL_CUSTOMER", 5, "转介绍激励", "邀请客户参与转介绍计划，给予双方权益。", "MESSAGE", "消息", "LOW", "低", 60},
            // DORMANT (5)
            {"DORMANT", 1, "激活推送", "发送1条关怀型信息（如问候、节日、季节话题）。", "MESSAGE", "消息", "HIGH", "高", 0},
            {"DORMANT", 2, "14天无回应降级", "若客户14天内无任何回复，标记为低优先级。", "MILESTONE", "里程碑", "LOW", "低", 14},
            {"DORMANT", 3, "专属优惠唤醒", "提供限时折扣/试用延长/独家福利唤醒兴趣。", "MESSAGE", "消息", "MEDIUM", "中", 7},
            {"DORMANT", 4, "30天评估激活效果", "汇总激活触达次数与回应情况，决定是否继续或归档。", "MILESTONE", "里程碑", "LOW", "低", 30},
            {"DORMANT", 5, "标记流失或继续激活", "若仍无回应，转入低频维护；若有回应，重新评估阶段。", "MILESTONE", "里程碑", "LOW", "低", 45},
            // PROSPECT (4)
            {"PROSPECT", 1, "一周一次轻触达", "推送轻量内容（行业资讯/小贴士），避免过度打扰。", "MESSAGE", "消息", "LOW", "低", 5},
            {"PROSPECT", 2, "需求挖掘对话", "通过1-2个开放式问题引导客户说出具体场景。", "MESSAGE", "消息", "MEDIUM", "中", 10},
            {"PROSPECT", 3, "评估购买意向", "观察客户回复频率与内容深度，判断是否进入下一阶段。", "MILESTONE", "里程碑", "MEDIUM", "中", 20},
            {"PROSPECT", 4, "转入新客/熟络SOP", "若客户有明确意向，转入NEW_CUSTOMER或ENGAGED阶段。", "MILESTONE", "里程碑", "LOW", "低", 30},
            // VIP (3)
            {"VIP", 1, "专属客户经理", "指定一位资深经理全程对接，避免频繁换人。", "MILESTONE", "里程碑", "HIGH", "高", 0},
            {"VIP", 2, "1v1定制方案", "基于客户业务目标定制专属产品/服务组合方案。", "MEETING", "会议", "HIGH", "高", 7},
            {"VIP", 3, "季度高管回访", "每季度安排公司高管回访，强化关系。", "MEETING", "会议", "HIGH", "高", 30}
        };
        int inserted = 0;
        for (Object[] r : seeds) {
            try {
                jdbcTemplate.update(
                    "INSERT INTO sop_step_template (stage, step_order, title, description, action_type, action_type_label, priority, priority_label, due_days, enabled) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1)",
                    r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[7], r[8]
                );
                inserted++;
            } catch (Exception e) {
                log.warn("插入失败: stage={}, order={}, err={}", r[0], r[1], e.getMessage());
            }
        }
        log.info("sop_step_template 种子数据填充完成，共 {} 条", inserted);
    }
}
