package com.example.crm.controller;

import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.crm.common.Result;
import com.example.crm.common.UserContext;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.CustomerTagMapper;
import com.example.crm.dao.TagMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.CustomerTag;
import com.example.crm.entity.Tag;
import com.example.crm.entity.User;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private static final Logger logger = LoggerFactory.getLogger(DashboardController.class);

    private final CustomerTagMapper customerTagMapper;
    private final CustomerMapper customerMapper;
    private final UserMapper userMapper;
    private final TagMapper tagMapper;

    public DashboardController(CustomerTagMapper customerTagMapper,
                               CustomerMapper customerMapper,
                               UserMapper userMapper,
                               TagMapper tagMapper) {
        this.customerTagMapper = customerTagMapper;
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

        // ===== 客户总数（按 owner 过滤） =====
        LambdaQueryWrapper<Customer> customerQuery = new LambdaQueryWrapper<>();
        customerQuery.eq(Customer::getDeleted, 0);
        if (!isAdmin && currentUserId != null) {
            customerQuery.eq(Customer::getCreateBy, currentUserId);
        }
        long customerCount = customerMapper.selectCount(customerQuery);
        stats.put("customerCount", customerCount);

        // ===== 本月新增（按 owner + 本月 createTime 过滤） =====
        LocalDateTime startOfMonth = LocalDateTime.now().with(TemporalAdjusters.firstDayOfMonth()).toLocalDate().atStartOfDay();
        LambdaQueryWrapper<Customer> monthQuery = new LambdaQueryWrapper<>();
        monthQuery.eq(Customer::getDeleted, 0)
                  .ge(Customer::getCreateTime, startOfMonth);
        if (!isAdmin && currentUserId != null) {
            monthQuery.eq(Customer::getCreateBy, currentUserId);
        }
        long thisMonthNew = customerMapper.selectCount(monthQuery);
        stats.put("thisMonthNew", thisMonthNew);

        // ===== 标签数量（公私分离） =====
        LambdaQueryWrapper<Tag> tagQuery = new LambdaQueryWrapper<>();
        tagQuery.eq(Tag::getDeleted, 0);
        if (!isAdmin && currentUserId != null) {
            tagQuery.and(w -> w.isNull(Tag::getOwnerId).or().eq(Tag::getOwnerId, currentUserId));
        }
        long tagCount = tagMapper.selectCount(tagQuery);
        stats.put("tagCount", tagCount);

        // ===== VIP 客户数（按 owner 过滤） =====
        List<Tag> vipTags = tagMapper.selectList(
                new LambdaQueryWrapper<Tag>()
                        .like(Tag::getName, "VIP")
                        .eq(Tag::getDeleted, 0)
        );
        if (!vipTags.isEmpty()) {
            List<Long> vipTagIds = vipTags.stream().map(Tag::getId).collect(Collectors.toList());
            List<CustomerTag> customerTags = customerTagMapper.selectList(
                    new LambdaQueryWrapper<CustomerTag>().in(CustomerTag::getTagId, vipTagIds)
            );
            List<Long> vipCustomerIds = customerTags.stream()
                    .map(CustomerTag::getCustomerId)
                    .distinct()
                    .collect(Collectors.toList());

            if (!vipCustomerIds.isEmpty()) {
                LambdaQueryWrapper<Customer> vipQuery = new LambdaQueryWrapper<>();
                vipQuery.in(Customer::getId, vipCustomerIds).eq(Customer::getDeleted, 0);
                if (!isAdmin && currentUserId != null) {
                    vipQuery.eq(Customer::getCreateBy, currentUserId);
                }
                stats.put("vipCount", customerMapper.selectCount(vipQuery));
            } else {
                stats.put("vipCount", 0);
            }
        } else {
            stats.put("vipCount", 0);
        }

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
