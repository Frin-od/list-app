package com.example.crm.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.common.UserContext;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.CustomerTagMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.CustomerTag;
import com.example.crm.service.CustomerService;

@Service
public class CustomerServiceImpl extends ServiceImpl<CustomerMapper, Customer> implements CustomerService {

    private static final Logger logger = LoggerFactory.getLogger(CustomerServiceImpl.class);

    private final CustomerMapper customerMapper;
    private final CustomerTagMapper customerTagMapper;
    private final UserMapper userMapper;

    public CustomerServiceImpl(CustomerMapper customerMapper, CustomerTagMapper customerTagMapper, UserMapper userMapper) {
        this.customerMapper = customerMapper;
        this.customerTagMapper = customerTagMapper;
        this.userMapper = userMapper;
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
            logger.info("增量打标完成，客户ID: {}，新增标签IDs: {}，跳过已有关联: {}",
                    customerId, toAdd, existingIds.size());
        } else {
            logger.info("增量打标跳过，客户ID: {} 已拥有所有目标标签", customerId);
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
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Customer>()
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

    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) {
            return null;
        }
        com.example.crm.entity.User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }
}
