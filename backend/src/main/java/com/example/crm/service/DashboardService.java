package com.example.crm.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.example.crm.vo.DashboardVO;

/**
 * 仪表盘数据服务
 */
@Service
public class DashboardService {

    private final JdbcTemplate jdbcTemplate;

    public DashboardService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 获取仪表盘数据
     */
    public DashboardVO getDashboardData() {
        DashboardVO vo = new DashboardVO();

        // 1. 近30天新增客户趋势
        vo.setMonthlyTrend(getMonthlyTrend());

        // 2. 标签分布
        vo.setTagDistribution(getTagDistribution());

        // 3. 统计数据
        vo.setTotalCustomers(getTotalCustomers());
        vo.setMonthlyNewCustomers(getMonthlyNewCustomers());
        vo.setTotalDealAmount(getTotalDealAmount());
        vo.setAvgIntimacyScore(getAvgIntimacyScore());

        return vo;
    }

    /**
     * 近30天新增客户趋势
     */
    private List<Map<String, Object>> getMonthlyTrend() {
        List<Map<String, Object>> trend = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int i = 29; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            String dateStr = date.format(formatter);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.plusDays(1).atStartOfDay();

            String sql = "SELECT COUNT(*) FROM customer WHERE create_time >= ? AND create_time < ? AND deleted = 0";
            Long count = jdbcTemplate.queryForObject(sql, Long.class, start, end);

            Map<String, Object> item = new HashMap<>();
            item.put("date", dateStr);
            item.put("count", count != null ? count : 0);
            trend.add(item);
        }

        return trend;
    }

    /**
     * 客户标签分布
     */
    private List<Map<String, Object>> getTagDistribution() {
        String sql = "SELECT t.name, COUNT(ct.customer_id) as count " +
                "FROM tag t LEFT JOIN customer_tag ct ON t.id = ct.tag_id " +
                "WHERE t.deleted = 0 " +
                "GROUP BY t.id, t.name " +
                "ORDER BY count DESC " +
                "LIMIT 10";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("name", rs.getString("name"));
            item.put("count", rs.getLong("count"));
            return item;
        });
    }

    /**
     * 客户总数
     */
    private Long getTotalCustomers() {
        String sql = "SELECT COUNT(*) FROM customer WHERE deleted = 0";
        return jdbcTemplate.queryForObject(sql, Long.class);
    }

    /**
     * 本月新增客户数
     */
    private Long getMonthlyNewCustomers() {
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        String sql = "SELECT COUNT(*) FROM customer WHERE create_time >= ? AND deleted = 0";
        return jdbcTemplate.queryForObject(sql, Long.class, monthStart);
    }

    /**
     * 累计成交金额
     */
    private String getTotalDealAmount() {
        String sql = "SELECT COALESCE(SUM(deal_amount), 0) FROM customer WHERE deleted = 0";
        BigDecimal total = jdbcTemplate.queryForObject(sql, BigDecimal.class);
        return total != null ? total.toPlainString() : "0";
    }

    /**
     * 平均亲密度评分
     */
    private Double getAvgIntimacyScore() {
        String sql = "SELECT COALESCE(AVG(intimacy_score), 0) FROM customer WHERE deleted = 0 AND intimacy_score IS NOT NULL";
        Double avg = jdbcTemplate.queryForObject(sql, Double.class);
        return avg != null ? Math.round(avg * 10) / 10.0 : 0.0;
    }
}
