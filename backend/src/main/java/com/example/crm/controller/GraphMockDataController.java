package com.example.crm.controller;

import com.example.crm.common.Result;
import com.example.crm.common.UserContext;
import com.example.crm.service.GraphRelationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/graph")
public class GraphMockDataController {

    private static final Logger logger = LoggerFactory.getLogger(GraphMockDataController.class);

    private final GraphRelationService graphRelationService;

    public GraphMockDataController(GraphRelationService graphRelationService) {
        this.graphRelationService = graphRelationService;
    }

    /**
     * 生成图谱演示数据（含数据隔离验证）
     *
     * 创建场景：
     * - 3 个客户：标签 [高净值]，lastContactTime = 23:00，owner = 当前登录用户
     * - 2 个客户：标签 [比价]，intimacyScore = 10，owner = 对方用户（manager）
     *
     * 数据隔离验证：
     * - 当前登录用户访问图谱 → 仅显示 3 个夜猫子高潜节点
     * - manager 用户登录 → 仅显示 2 个低效客户节点
     * - 管理员登录 → 显示全部 5 个节点
     */
    @PostMapping("/mock/seed")
    public Result<String> seedMockData() {
        String username = UserContext.getCurrentUsername().orElse("unknown");
        logger.info("用户 [{}] 发起图谱模拟数据注入请求", username);
        try {
            graphRelationService.seedMockData();
            return Result.success(String.format(
                    "演示数据注入成功！当前用户 [%s] 的 owner 拥有 3 个夜猫子高潜客户，" +
                    "如需验证数据隔离，请用 [manager] 账号登录，查看仅含 2 个低效客户的图谱。",
                    username
            ));
        } catch (Exception e) {
            logger.error("演示数据注入失败", e);
            return Result.error(500, "注入失败: " + e.getMessage());
        }
    }
}
