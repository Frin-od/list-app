package com.example.crm.controller;

import com.example.crm.common.Result;
import com.example.crm.service.GraphRelationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/graph")
public class GraphController {

    private final GraphRelationService graphRelationService;

    public GraphController(GraphRelationService graphRelationService) {
        this.graphRelationService = graphRelationService;
    }

    /**
     * 原始端点：返回边列表（兼容旧调用方）
     */
    @GetMapping("/relations")
    public Result<List<Map<String, Object>>> getRelations() {
        return Result.success(graphRelationService.findRelations());
    }

    /**
     * 新端点：返回完整图谱数据（节点 + 边 + 图例 + 统计摘要）
     */
    @GetMapping("/analyze")
    public Result<Map<String, Object>> analyzeGraph() {
        return Result.success(graphRelationService.analyzeGraph());
    }
}
