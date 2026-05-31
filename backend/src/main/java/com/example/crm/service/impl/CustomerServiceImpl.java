package com.example.crm.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.common.UserContext;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.CustomerTagMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.dto.CustomerImportDTO;
import com.example.crm.entity.Customer;
import com.example.crm.entity.CustomerTag;
import com.example.crm.service.CustomerService;
import com.example.crm.service.CustomerTrackService;

@Service
public class CustomerServiceImpl extends ServiceImpl<CustomerMapper, Customer> implements CustomerService {

    private static final Logger log = LoggerFactory.getLogger(CustomerServiceImpl.class);

    private final CustomerMapper customerMapper;
    private final CustomerTagMapper customerTagMapper;
    private final UserMapper userMapper;
    private final CustomerTrackService trackService;

    public CustomerServiceImpl(CustomerMapper customerMapper, CustomerTagMapper customerTagMapper,
                               UserMapper userMapper, CustomerTrackService trackService) {
        this.customerMapper = customerMapper;
        this.customerTagMapper = customerTagMapper;
        this.userMapper = userMapper;
        this.trackService = trackService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void tagCustomer(Long customerId, List<Long> tagIds, Long operatorId) {
        customerTagMapper.deleteByCustomerId(customerId);

        if (tagIds != null && !tagIds.isEmpty()) {
            List<CustomerTag> list = new ArrayList<>();
            for (Long tagId : tagIds) {
                CustomerTag ct = new CustomerTag();
                ct.setCustomerId(customerId);
                ct.setTagId(tagId);
                ct.setCreateTime(LocalDateTime.now());
                ct.setCreateBy(operatorId);
                list.add(ct);
            }
            customerTagMapper.batchInsert(list);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void tagCustomerIncremental(Long customerId, List<Long> tagIds, Long operatorId) {
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        // 查询客户已有的标签 ID
        List<Long> existingIds = customerTagMapper.selectTagIdsByCustomerId(customerId);

        // 仅筛选出尚未关联的标签
        List<Long> toAdd = tagIds.stream()
                .filter(id -> !existingIds.contains(id))
                .collect(java.util.stream.Collectors.toList());

        if (!toAdd.isEmpty()) {
            List<CustomerTag> list = new ArrayList<>();
            for (Long tagId : toAdd) {
                CustomerTag ct = new CustomerTag();
                ct.setCustomerId(customerId);
                ct.setTagId(tagId);
                ct.setCreateTime(LocalDateTime.now());
                ct.setCreateBy(operatorId);
                list.add(ct);
            }
            customerTagMapper.insertIgnoreBatch(list);
            log.info("增量打标完成，客户ID: {}，新增标签IDs: {}，跳过已有关联: {}",
                    customerId, toAdd, existingIds.size());
        } else {
            log.info("增量打标跳过，客户ID: {} 已拥有所有目标标签", customerId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchTagCustomers(List<Long> customerIds, List<Long> tagIds, Long operatorId) {
        for (Long customerId : customerIds) {
            tagCustomer(customerId, tagIds, operatorId);
        }
    }

    @Override
    public List<Customer> getCustomersByTag(Long tagId) {
        if (UserContext.isAdmin()) {
            return customerMapper.selectByTagId(tagId);
        }
        Long currentUserId = getCurrentUserId();
        return customerMapper.selectList(
                new QueryWrapper<Customer>()
                        .eq("create_by", currentUserId)
                        .inSql("id", "SELECT customer_id FROM customer_tag WHERE tag_id = " + tagId)
        );
    }

    @Override
    public List<Customer> getCustomers() {
        if (UserContext.isAdmin()) {
            return super.list();
        }
        return getCustomersForCurrentUser();
    }

    @Override
    public List<Customer> getCustomersForCurrentUser() {
        Long currentUserId = getCurrentUserId();
        return customerMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Customer>()
                        .eq("create_by", currentUserId)
        );
    }

    @Override
    public List<Long> getCustomerTagIds(Long customerId) {
        return customerTagMapper.selectTagIdsByCustomerId(customerId);
    }

    @Override
    public List<Customer> searchCustomers(String keyword) {
        if (UserContext.isAdmin()) {
            return customerMapper.searchByKeyword(keyword);
        }
        return searchCustomersForCurrentUser(keyword);
    }

    @Override
    public List<Customer> searchCustomersForCurrentUser(String keyword) {
        Long currentUserId = getCurrentUserId();
        return customerMapper.searchByKeywordAndCreateBy(keyword, currentUserId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importTransactionData(MultipartFile file, Long operatorId) {
        List<String> success = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try {
            EasyExcel.read(file.getInputStream(), CustomerImportDTO.class, new ReadListener<CustomerImportDTO>() {
                @Override
                public void invoke(CustomerImportDTO dto, AnalysisContext context) {
                    if (dto.getName() == null || dto.getName().trim().isEmpty()) {
                        return;
                    }
                    String name = dto.getName().trim();
                    String phone = dto.getPhone() != null ? dto.getPhone().trim() : null;

                    // 按姓名 + 手机号匹配已有客户
                    QueryWrapper<Customer> qw = new QueryWrapper<>();
                    qw.eq("name", name);
                    if (phone != null && !phone.isEmpty()) {
                        qw.eq("phone", phone);
                    }
                    Customer customer = getOne(qw);

                    if (customer == null) {
                        errors.add(name + ": 未找到匹配客户，跳过");
                        return;
                    }

                    // 累加成交金额和复购次数
                    BigDecimal newAmount = customer.getDealAmount() != null
                            ? customer.getDealAmount().add(dto.getDealAmount() != null ? dto.getDealAmount() : BigDecimal.ZERO)
                            : (dto.getDealAmount() != null ? dto.getDealAmount() : BigDecimal.ZERO);
                    int newCount = (customer.getRebuyCount() != null ? customer.getRebuyCount() : 0)
                            + (dto.getRebuyCount() != null ? dto.getRebuyCount() : 0);

                    customer.setDealAmount(newAmount);
                    customer.setRebuyCount(newCount);
                    // 优先使用 Excel 中的时间，若为空则取当前时间
                    customer.setLastDealTime(dto.getLastDealTime() != null ? dto.getLastDealTime() : LocalDateTime.now());
                    updateById(customer);

                    // 记录行为轨迹
                    String detail = String.format("导入交易: 金额=%s, 复购=%d, 累计金额=%s",
                            dto.getDealAmount() != null ? dto.getDealAmount().toPlainString() : "0",
                            dto.getRebuyCount() != null ? dto.getRebuyCount() : 0,
                            customer.getDealAmount() != null ? customer.getDealAmount().toPlainString() : "0");
                    trackService.record(customer.getId(), "IMPORT_TRANSACTION", detail, operatorId);

                    success.add(name);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                    // 全部读取完成
                }
            }).sheet().doRead();
        } catch (Exception e) {
            log.error("交易数据导入失败", e);
            throw new RuntimeException("导入失败: " + e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("total", success.size() + errors.size());
        result.put("successCount", success.size());
        result.put("errorCount", errors.size());
        result.put("errors", errors);
        log.info("交易数据导入完成：成功 {} 条，失败 {} 条", success.size(), errors.size());
        return result;
    }

    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) {
            return null;
        }
        com.example.crm.entity.User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }
}
