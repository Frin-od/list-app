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
}
