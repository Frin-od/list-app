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
import com.example.crm.service.DashboardService;
import com.example.crm.vo.DashboardVO;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);

    private final CustomerMapper customerMapper;
    private final UserMapper userMapper;
    private final TagMapper tagMapper;
    private final DashboardService dashboardService;

    public DashboardController(CustomerMapper customerMapper,
                               UserMapper userMapper,
                               TagMapper tagMapper,
                               DashboardService dashboardService) {
        this.customerMapper = customerMapper;
        this.userMapper = userMapper;
        this.tagMapper = tagMapper;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Long currentUserId = getCurrentUserId();
        boolean isAdmin = UserContext.isAdmin();
        log.info("Dashboard stats requested: isAdmin={}, userId={}", isAdmin, currentUserId);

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

        log.info("Dashboard stats: {}", stats);
        return Result.success(stats);
    }

    @GetMapping("/charts")
    public Result<DashboardVO> getDashboardCharts() {
        Long currentUserId = getCurrentUserId();
        boolean isAdmin = UserContext.isAdmin();
        Long filterUserId = (!isAdmin && currentUserId != null) ? currentUserId : null;
        log.info("Dashboard charts requested: isAdmin={}, userId={}", isAdmin, currentUserId);
        return Result.success(dashboardService.getDashboardData(filterUserId));
    }

    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) return null;
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }
}
