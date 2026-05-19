package com.example.crm.service;

import java.util.List;
import java.util.Map;

public interface GraphRelationService {

    /**
     * 原始方法：返回边列表（兼容旧调用方）
     * @return [{source, sourceName, target, targetName, label}]
     */
    List<Map<String, Object>> findRelations();

    /**
     * 新方法：返回完整图谱数据（节点 + 边），支持分类和连线规则
     * @return {nodes: [...], edges: [...], legend: {...}}
     */
    Map<String, Object> analyzeGraph();

    /**
     * 生成图谱模拟数据（演示用）
     * 创建 3 个高净值夜猫子客户 + 2 个比价低效客户
     */
    void seedMockData();
}
