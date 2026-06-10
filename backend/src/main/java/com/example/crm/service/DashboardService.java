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
     * @param filterUserId 非空 = 仅看该用户 (按 customer.create_by 过滤)；null = 看全量 (管理员)
     */
    public DashboardVO getDashboardData(Long filterUserId) {
        DashboardVO vo = new DashboardVO();

        // 1. 近30天新增客户趋势
        vo.setMonthlyTrend(getMonthlyTrend(filterUserId));

        // 2. 标签分布
        vo.setTagDistribution(getTagDistribution(filterUserId));

        // 3. 统计数据
        vo.setTotalCustomers(getTotalCustomers(filterUserId));
        vo.setMonthlyNewCustomers(getMonthlyNewCustomers(filterUserId));
        vo.setTotalDealAmount(getTotalDealAmount(filterUserId));
        vo.setAvgIntimacyScore(getAvgIntimacyScore(filterUserId));

        return vo;
    }

    /**
     * 近30天新增客户趋势
     */
    private List<Map<String, Object>> getMonthlyTrend(Long filterUserId) {
        List<Map<String, Object>> trend = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int i = 29; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            String dateStr = date.format(formatter);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.plusDays(1).atStartOfDay();

            StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) FROM customer WHERE create_time >= ? AND create_time < ? AND deleted = 0");
            Object[] params;
            if (filterUserId != null) {
                sql.append(" AND create_by = ?");
                params = new Object[]{start, end, filterUserId};
            } else {
                params = new Object[]{start, end};
            }
            Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params);

            Map<String, Object> item = new HashMap<>();
            item.put("date", dateStr);
            item.put("count", count != null ? count : 0);
            trend.add(item);
        }

        return trend;
    }

    /**
     * 客户标签分布
     * - 非空 filterUserId: 仅统计可见标签 (owner_id IS NULL OR owner_id = ?) × 仅自己客户 (c.create_by = ?)
     * - null filterUserId: 全量
     */
    private List<Map<String, Object>> getTagDistribution(Long filterUserId) {
        StringBuilder sql = new StringBuilder(
            "SELECT t.name, COUNT(ct.customer_id) as count " +
            "FROM tag t LEFT JOIN customer_tag ct ON t.id = ct.tag_id " +
            "LEFT JOIN customer c ON ct.customer_id = c.id AND c.deleted = 0 " +
            "WHERE t.deleted = 0");
        List<Object> params = new ArrayList<>();
        if (filterUserId != null) {
            sql.append(" AND (t.owner_id IS NULL OR t.owner_id = ?)");
            params.add(filterUserId);
            sql.append(" AND (c.create_by = ? OR ct.customer_id IS NULL)");
            params.add(filterUserId);
        }
        sql.append(" GROUP BY t.id, t.name ORDER BY count DESC LIMIT 10");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("name", rs.getString("name"));
            item.put("count", rs.getLong("count"));
            return item;
        }, params.toArray());
    }

    /**
     * 客户总数
     */
    private Long getTotalCustomers(Long filterUserId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM customer WHERE deleted = 0");
        Object[] params;
        if (filterUserId != null) {
            sql.append(" AND create_by = ?");
            params = new Object[]{filterUserId};
        } else {
            params = new Object[0];
        }
        return jdbcTemplate.queryForObject(sql.toString(), Long.class, params);
    }

    /**
     * 本月新增客户数
     */
    private Long getMonthlyNewCustomers(Long filterUserId) {
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM customer WHERE create_time >= ? AND deleted = 0");
        Object[] params;
        if (filterUserId != null) {
            sql.append(" AND create_by = ?");
            params = new Object[]{monthStart, filterUserId};
        } else {
            params = new Object[]{monthStart};
        }
        return jdbcTemplate.queryForObject(sql.toString(), Long.class, params);
    }

    /**
     * 累计成交金额
     */
    private String getTotalDealAmount(Long filterUserId) {
        StringBuilder sql = new StringBuilder("SELECT COALESCE(SUM(deal_amount), 0) FROM customer WHERE deleted = 0");
        Object[] params;
        if (filterUserId != null) {
            sql.append(" AND create_by = ?");
            params = new Object[]{filterUserId};
        } else {
            params = new Object[0];
        }
        BigDecimal total = jdbcTemplate.queryForObject(sql.toString(), BigDecimal.class, params);
        return total != null ? total.toPlainString() : "0";
    }

    /**
     * 平均亲密度评分
     */
    private Double getAvgIntimacyScore(Long filterUserId) {
        StringBuilder sql = new StringBuilder(
            "SELECT COALESCE(AVG(intimacy_score), 0) FROM customer WHERE deleted = 0 AND intimacy_score IS NOT NULL");
        Object[] params;
        if (filterUserId != null) {
            sql.append(" AND create_by = ?");
            params = new Object[]{filterUserId};
        } else {
            params = new Object[0];
        }
        Double avg = jdbcTemplate.queryForObject(sql.toString(), Double.class, params);
        return avg != null ? Math.round(avg * 10) / 10.0 : 0.0;
    }
}
