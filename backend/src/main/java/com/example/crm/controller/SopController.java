package com.example.crm.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.common.UserContext;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.User;
import com.example.crm.service.SopService;
import com.example.crm.vo.SopSuggestionVO;

/**
 * SOP 客户运营建议接口
 * <p>
 * 阶段判定纯本地计算；AI 复核仅对高价值客户触发，遵守 token 限流。
 * 权限沿用 CustomerController.getById 的模式：非 admin 只能看自己 createBy 的客户。
 * </p>
 */
@RestController
@RequestMapping("/api/v1/sop")
public class SopController {

    private static final Logger log = LoggerFactory.getLogger(SopController.class);

    private final SopService sopService;
    private final CustomerMapper customerMapper;
    private final UserMapper userMapper;

    public SopController(SopService sopService, CustomerMapper customerMapper, UserMapper userMapper) {
        this.sopService = sopService;
        this.customerMapper = customerMapper;
        this.userMapper = userMapper;
    }

    /**
     * 获取指定客户的 SOP 运营建议
     * <p>
     * 阶段判定纯本地；AI 复核仅对高价值客户触发（亲密分≥70 或 成交概率≥80），
     * 且距上次 AI 分析 ≥ 7 天、聊天记录 ≤ 1500 字时调用。
     * </p>
     */
    @GetMapping("/customer/{customerId}")
    public Result<SopSuggestionVO> getCustomerSop(@PathVariable Long customerId) {
        Customer customer = customerMapper.selectById(customerId);
        if (customer == null) {
            return Result.error("客户不存在");
        }

        // 权限校验：非 admin 只能看自己 createBy 的客户
        if (!UserContext.isAdmin()) {
            Long currentUserId = getCurrentUserId();
            if (currentUserId == null || !currentUserId.equals(customer.getCreateBy())) {
                return Result.error("无权访问此客户");
            }
        }

        SopSuggestionVO vo = sopService.generateSop(customer);
        log.info("SOP 建议生成: customerId={}, stage={}, aiCalled={}",
                customerId, vo.getStage(), vo.getAiCalled());
        return Result.success(vo);
    }

    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) {
            return null;
        }
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }
}
