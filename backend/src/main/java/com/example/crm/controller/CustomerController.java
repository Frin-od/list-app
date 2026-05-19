package com.example.crm.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.common.UserContext;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.User;
import com.example.crm.service.CustomerService;
import com.example.crm.service.IntimacyCalculatorService;
import com.example.crm.service.SopExecutionService;

@RestController
@RequestMapping("/api/v1/customer")
public class CustomerController {

    private final CustomerService customerService;
    private final UserMapper userMapper;
    private final IntimacyCalculatorService intimacyCalculatorService;
    private final SopExecutionService sopExecutionService;

    public CustomerController(CustomerService customerService,
                              UserMapper userMapper,
                              IntimacyCalculatorService intimacyCalculatorService,
                              SopExecutionService sopExecutionService) {
        this.customerService = customerService;
        this.userMapper = userMapper;
        this.intimacyCalculatorService = intimacyCalculatorService;
        this.sopExecutionService = sopExecutionService;
    }

    @PostMapping("/tag")
    public Result<Void> tagCustomer(@RequestBody TagCustomerRequest request) {
        Long operatorId = getCurrentUserId();
        customerService.tagCustomer(request.getCustomerId(), request.getTagIds(), operatorId);
        return Result.success();
    }

    @PostMapping("/batch-tag")
    public Result<Void> batchTagCustomers(@RequestBody BatchTagRequest request) {
        Long operatorId = getCurrentUserId();
        customerService.batchTagCustomers(request.getCustomerIds(), request.getTagIds(), operatorId);
        return Result.success();
    }

    @GetMapping("/list")
    public Result<List<Customer>> list() {
        return Result.success(customerService.getCustomers());
    }

    @GetMapping("/customers")
    public Result<List<Customer>> getCustomers() {
        return Result.success(customerService.getCustomers());
    }

    @GetMapping("/tags/{customerId}")
    public Result<List<Long>> getCustomerTags(@PathVariable Long customerId) {
        return Result.success(customerService.getCustomerTagIds(customerId));
    }

    @PostMapping
    public Result<Void> add(@RequestBody Customer customer) {
        Long currentUserId = getCurrentUserId();
        customer.setCreateBy(currentUserId);
        customerService.save(customer);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody Customer customer) {
        customerService.updateById(customer);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        customerService.removeById(id);
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result<Customer> getById(@PathVariable Long id) {
        Customer customer = customerService.getById(id);
        if (customer == null) {
            return Result.error("客户不存在");
        }
        if (!UserContext.isAdmin()) {
            Long currentUserId = getCurrentUserId();
            if (!currentUserId.equals(customer.getCreateBy())) {
                return Result.error("无权访问此客户");
            }
        }
        return Result.success(customer);
    }

    @GetMapping("/search")
    public Result<List<Customer>> search(@RequestParam(required = false) String keyword) {
        return Result.success(customerService.searchCustomers(keyword));
    }

    // ===== 红绿灯风控系统 (The Guardian) =====

    @GetMapping("/check-action")
    public Result<Map<String, Object>> checkAction(@RequestParam Long customerId) {
        int score = intimacyCalculatorService.calculateScore(customerId);

        // 更新客户的亲密评分到数据库
        Customer customer = customerService.getById(customerId);
        if (customer != null) {
            customer.setIntimacyScore(score);
            customerService.updateById(customer);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("status", score >= 70 ? "ALLOWED" : "BLOCKED");
        result.put("score", score);
        return Result.success(result);
    }

    // ===== SOP 自动化 (The Doer) =====

    @PostMapping("/sop/coupon")
    public Result<Map<String, Object>> executeSopCoupon(@RequestParam Long customerId) {
        Long operatorId = getCurrentUserId();
        Map<String, Object> result = sopExecutionService.executeCouponDispatch(customerId, operatorId);
        return Result.success(result);
    }

    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) {
            return null;
        }
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }

    public static class TagCustomerRequest {

        private Long customerId;
        private List<Long> tagIds;

        public Long getCustomerId() {
            return customerId;
        }

        public void setCustomerId(Long customerId) {
            this.customerId = customerId;
        }

        public List<Long> getTagIds() {
            return tagIds;
        }

        public void setTagIds(List<Long> tagIds) {
            this.tagIds = tagIds;
        }
    }

    public static class BatchTagRequest {

        private List<Long> customerIds;
        private List<Long> tagIds;

        public List<Long> getCustomerIds() {
            return customerIds;
        }

        public void setCustomerIds(List<Long> customerIds) {
            this.customerIds = customerIds;
        }

        public List<Long> getTagIds() {
            return tagIds;
        }

        public void setTagIds(List<Long> tagIds) {
            this.tagIds = tagIds;
        }
    }
}
