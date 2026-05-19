package com.example.crm.config;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 关系图谱规则引擎
 * 定义节点分类规则和连线规则
 */
public class GraphRuleEngine {

    /** 节点分类类型 */
    public enum NodeCategory {
        /** 普通客户 — 默认蓝色 */
        NORMAL("普通客户"),
        /** 夜猫子高潜 — 金色，连线加粗 */
        NIGHT_OWL("夜猫子高潜"),
        /** 低效客户 — 灰色 */
        LOW_EFFICIENCY("低效客户");

        private final String label;

        NodeCategory(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    /** 关系类型 */
    public enum RelationType {
        /** 普通隐性关系 — 蓝色虚线 */
        SUSPECTED_COLLEAGUE("疑似同事"),
        /** 夜猫子群体 — 金色连线 */
        NIGHT_OWL_GROUP("同夜群体"),
        /** 低效客户标记 */
        LOW_EFFICIENCY("低效客户");

        private final String label;

        RelationType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    /**
     * 节点分类：判断客户属于哪个分类
     */
    public static NodeCategory classifyNode(
            List<String> tagNames,
            LocalDateTime lastContactTime,
            Integer intimacyScore) {

        // 规则1：比价标签 + 亲密度低于30 → 低效客户
        boolean hasPriceCompare = tagNames.stream()
                .anyMatch(t -> t.contains("比价") || t.contains("价格敏感"));
        if (hasPriceCompare && intimacyScore != null && intimacyScore < 30) {
            return NodeCategory.LOW_EFFICIENCY;
        }

        // 规则2：高净值标签 + 活跃时间在22点后 → 夜猫子高潜
        boolean hasHighNet = tagNames.stream()
                .anyMatch(t -> t.contains("高净值") || t.contains("VIP"));
        if (hasHighNet && lastContactTime != null) {
            int hour = lastContactTime.getHour();
            if (hour >= 22 || hour <= 4) {
                return NodeCategory.NIGHT_OWL;
            }
        }

        return NodeCategory.NORMAL;
    }

    /**
     * 获取节点颜色
     */
    public static String getNodeColor(NodeCategory category) {
        return switch (category) {
            case NORMAL -> "#409eff";        // 蓝色
            case NIGHT_OWL -> "#FFD700";     // 金色
            case LOW_EFFICIENCY -> "#909399"; // 灰色
        };
    }

    /**
     * 获取连线颜色
     */
    public static String getEdgeColor(RelationType type) {
        return switch (type) {
            case SUSPECTED_COLLEAGUE -> "#67C23A";  // 绿色
            case NIGHT_OWL_GROUP -> "#FFD700";        // 金色
            case LOW_EFFICIENCY -> "#909399";         // 灰色
        };
    }

    /**
     * 获取连线宽度
     */
    public static double getEdgeWidth(RelationType type) {
        return switch (type) {
            case NIGHT_OWL_GROUP -> 4.0;   // 金色连线加粗
            default -> 2.0;
        };
    }

    /**
     * 判断两个"夜猫子高潜"节点是否应该连线（同夜群体）
     */
    public static boolean shouldLinkNightOwl(NodeCategory a, NodeCategory b) {
        return a == NodeCategory.NIGHT_OWL && b == NodeCategory.NIGHT_OWL;
    }

    /**
     * 从标签名中提取"高净值"关键词
     */
    public static Set<String> extractHighNetTags(List<String> tagNames) {
        Set<String> result = new HashSet<>();
        for (String t : tagNames) {
            if (t.contains("高净值") || t.contains("VIP") || t.contains("富裕")) {
                result.add(t);
            }
        }
        return result;
    }

    /**
     * 从标签名中提取"比价"关键词
     */
    public static Set<String> extractPriceCompareTags(List<String> tagNames) {
        Set<String> result = new HashSet<>();
        for (String t : tagNames) {
            if (t.contains("比价") || t.contains("价格敏感") || t.contains("促销目标")) {
                result.add(t);
            }
        }
        return result;
    }
}
