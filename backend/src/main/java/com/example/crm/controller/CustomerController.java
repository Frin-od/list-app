package com.example.crm.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletResponse;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.alibaba.excel.EasyExcel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.example.crm.common.Result;
import com.example.crm.common.UserContext;
import com.example.crm.dao.UserMapper;
import com.example.crm.dto.CustomerExportDTO;
import com.example.crm.entity.Customer;
import com.example.crm.entity.CustomerTrack;
import com.example.crm.entity.User;
import com.example.crm.service.CustomerService;
import com.example.crm.service.CustomerTrackService;
import com.example.crm.service.IntimacyCalculatorService;
import com.example.crm.service.SopExecutionService;

@RestController
@RequestMapping("/api/v1/customer")
public class CustomerController {

    private static final Logger log = LoggerFactory.getLogger(CustomerController.class);

    private final CustomerService customerService;
    private final CustomerTrackService trackService;
    private final UserMapper userMapper;
    private final IntimacyCalculatorService intimacyCalculatorService;
    private final SopExecutionService sopExecutionService;

    public CustomerController(CustomerService customerService,
                              CustomerTrackService trackService,
                              UserMapper userMapper,
                              IntimacyCalculatorService intimacyCalculatorService,
                              SopExecutionService sopExecutionService) {
        this.customerService = customerService;
        this.trackService = trackService;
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
            if (currentUserId == null || !currentUserId.equals(customer.getCreateBy())) {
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
    //
    // 状态：2026-06-03 决定，前端 SOP 入口（按钮 + 弹窗）暂时下线。
    // 本接口及 SopExecutionService.executeCouponDispatch(...) 保持可用，
    // 如未来需要重新启用，只需在前端 CustomerList.vue 的 customer-actions
    // 区域恢复按钮并 import { executeSopCoupon } from '../api/sop.js' 即可，
    // 无需重启后端或重新部署服务。

    @PostMapping("/sop/coupon")
    public Result<Map<String, Object>> executeSopCoupon(@RequestParam Long customerId) {
        Long operatorId = getCurrentUserId();
        Map<String, Object> result = sopExecutionService.executeCouponDispatch(customerId, operatorId);
        return Result.success(result);
    }

    // ===== 交易数据导入 =====

    @PostMapping("/import-excel")
    public Result<Map<String, Object>> importTransactionData(@RequestParam("file") MultipartFile file) {
        Long operatorId = getCurrentUserId();
        Map<String, Object> result = customerService.importTransactionData(file, operatorId);
        return Result.success(result);
    }

    // ===== 行为轨迹查询 =====

    @GetMapping("/{id}/tracks")
    public Result<List<CustomerTrack>> getCustomerTracks(@PathVariable Long id) {
        return Result.success(trackService.getByCustomerId(id));
    }

    // ===== Excel 导出 =====

    /**
     * 导出客户数据为 Excel
     *
     * @param keyword 可选 — 若传入则按 search 逻辑过滤；否则导出当前用户可见的全部客户
     *                （管理员看全量，普通用户看自己 createBy 的）
     */
    @GetMapping("/export")
    public void exportExcel(@RequestParam(required = false) String keyword,
                            HttpServletResponse response) throws java.io.IOException {
        // 1. 先把 header 写好（在 OutputStream 写入之前）
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String fileName = java.net.URLEncoder.encode("客户数据", "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");

        // 2. 拉数据（保留数据隔离：admin 看全量，普通用户仅自己）
        List<Customer> customers = (keyword != null && !keyword.trim().isEmpty())
                ? customerService.searchCustomers(keyword.trim())
                : customerService.getCustomers();

        // 3. 转 DTO（@ExcelProperty 注解让表头是中文而不是 Java 字段名）
        List<CustomerExportDTO> rows = new java.util.ArrayList<>(customers.size());
        for (Customer c : customers) {
            rows.add(CustomerExportDTO.from(c));
        }

        // 4. 写入流（一次写完；如未来表 >1万行可改为分批 ExcelWriter.write）
        try {
            EasyExcel.write(response.getOutputStream(), CustomerExportDTO.class)
                    .sheet("客户数据")
                    .doWrite(rows);
            log.info("Excel export: operatorId={}, count={}, keyword={}",
                    getCurrentUserId(), rows.size(), keyword);
        } catch (java.io.IOException e) {
            // OutputStream 已部分写入，无法 reset；只能重新打日志并放弃
            log.error("Excel 导出写入失败", e);
            throw e;
        }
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
