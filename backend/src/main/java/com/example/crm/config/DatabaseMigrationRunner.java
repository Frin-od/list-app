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
}
