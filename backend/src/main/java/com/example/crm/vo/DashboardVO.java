package com.example.crm.vo;

import java.util.List;
import java.util.Map;

/**
 * 仪表盘数据 VO
 */
public class DashboardVO {

    /** 近30天新增客户趋势 [日期, 数量] */
    private List<Map<String, Object>> monthlyTrend;

    /** 客户标签分布 [标签名, 数量] */
    private List<Map<String, Object>> tagDistribution;

    /** 客户总数 */
    private Long totalCustomers;

    /** 本月新增客户数 */
    private Long monthlyNewCustomers;

    /** 累计成交金额 */
    private String totalDealAmount;

    /** 平均亲密度评分 */
    private Double avgIntimacyScore;

    public List<Map<String, Object>> getMonthlyTrend() {
        return monthlyTrend;
    }

    public void setMonthlyTrend(List<Map<String, Object>> monthlyTrend) {
        this.monthlyTrend = monthlyTrend;
    }

    public List<Map<String, Object>> getTagDistribution() {
        return tagDistribution;
    }

    public void setTagDistribution(List<Map<String, Object>> tagDistribution) {
        this.tagDistribution = tagDistribution;
    }

    public Long getTotalCustomers() {
        return totalCustomers;
    }

    public void setTotalCustomers(Long totalCustomers) {
        this.totalCustomers = totalCustomers;
    }

    public Long getMonthlyNewCustomers() {
        return monthlyNewCustomers;
    }

    public void setMonthlyNewCustomers(Long monthlyNewCustomers) {
        this.monthlyNewCustomers = monthlyNewCustomers;
    }

    public String getTotalDealAmount() {
        return totalDealAmount;
    }

    public void setTotalDealAmount(String totalDealAmount) {
        this.totalDealAmount = totalDealAmount;
    }

    public Double getAvgIntimacyScore() {
        return avgIntimacyScore;
    }

    public void setAvgIntimacyScore(Double avgIntimacyScore) {
        this.avgIntimacyScore = avgIntimacyScore;
    }
}
