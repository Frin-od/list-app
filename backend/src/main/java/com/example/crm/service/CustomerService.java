package com.example.crm.service;

import java.util.List;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.crm.entity.Customer;

public interface CustomerService extends IService<Customer> {

    void tagCustomer(Long customerId, List<Long> tagIds, Long operatorId);

    /**
     * 增量打标：仅添加客户尚未关联的标签，不删除已有标签
     */
    void tagCustomerIncremental(Long customerId, List<Long> tagIds, Long operatorId);

    void batchTagCustomers(List<Long> customerIds, List<Long> tagIds, Long operatorId);

    List<Customer> getCustomersByTag(Long tagId);

    List<Customer> getCustomers();

    List<Customer> getCustomersForCurrentUser();

    List<Long> getCustomerTagIds(Long customerId);

    List<Customer> searchCustomers(String keyword);

    List<Customer> searchCustomersForCurrentUser(String keyword);

    /**
     * 导入交易数据 Excel，匹配已有客户并更新 dealAmount / rebuyCount / lastDealTime
     */
    Map<String, Object> importTransactionData(MultipartFile file, Long operatorId);
}
