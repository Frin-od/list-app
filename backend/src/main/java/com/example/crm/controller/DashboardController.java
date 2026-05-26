package com.example.crm.controller;

import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.crm.common.Result;
import com.example.crm.common.UserContext;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.TagMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Tag;
import com.example.crm.entity.User;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private static final Logger logger = LoggerFactory.getLogger(DashboardController.class);

    private final CustomerMapper customerMapper;
    private final UserMapper userMapper;
    private final TagMapper tagMapper;

    public DashboardController(CustomerMapper customerMapper,
                               UserMapper userMapper,
                               TagMapper tagMapper) {
        this.customerMapper = customerMapper;
        this.userMapper = userMapper;
        this.tagMapper = tagMapper;
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Long currentUserId = getCurrentUserId();
        boolean isAdmin = UserContext.isAdmin();
        logger.info("Dashboard stats requested: isAdmin={}, userId={}", isAdmin, currentUserId);

        Map<String, Object> stats = new HashMap<>();

        // ===== 客户总数 + 本月新增（合并为 1 次 SQL 查询）=====
        LocalDateTime startOfMonth = LocalDateTime.now().with(TemporalAdjusters.firstDayOfMonth()).toLocalDate().atStartOfDay();
        Long filterUserId = (!isAdmin && currentUserId != null) ? currentUserId : null;
        Map<String, Object> customerStats = customerMapper.countStats(filterUserId, startOfMonth);
        stats.put("customerCount", customerStats.getOrDefault("total", 0L));
        stats.put("thisMonthNew", customerStats.getOrDefault("monthNew", 0L));

        // ===== 标签数量（公私分离） =====
        LambdaQueryWrapper<Tag> tagQuery = new LambdaQueryWrapper<>();
        tagQuery.eq(Tag::getDeleted, 0);
        if (!isAdmin && currentUserId != null) {
            tagQuery.and(w -> w.isNull(Tag::getOwnerId).or().eq(Tag::getOwnerId, currentUserId));
        }
        long tagCount = tagMapper.selectCount(tagQuery);
        stats.put("tagCount", tagCount);

        // ===== VIP 客户数（单条 SQL 替代 3 次查询） =====
        long vipCount = customerMapper.countVipCustomers(filterUserId);
        stats.put("vipCount", vipCount);

        logger.info("Dashboard stats: {}", stats);
        return Result.success(stats);
    }

    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) return null;
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }
}
