package com.example.crm.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.crm.entity.ChatRecord;
import com.example.crm.entity.Customer;
import com.example.crm.service.ChatRecordService;
import com.example.crm.service.CustomerService;
import com.example.crm.service.WeChatMessageService;

@Service
public class WeChatMessageServiceImpl implements WeChatMessageService {

    private final ChatRecordService chatRecordService;
    private final CustomerService customerService;

    public WeChatMessageServiceImpl(ChatRecordService chatRecordService, CustomerService customerService) {
        this.chatRecordService = chatRecordService;
        this.customerService = customerService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receiveAndStoreMessage(String wechatId, String messageText) {
        Customer customer = findOrCreateCustomerByWechatId(wechatId);
        saveChatRecord(customer.getId(), wechatId, messageText);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receiveAndStoreMessage(Long customerId, String wechatId, String messageText) {
        saveChatRecord(customerId, wechatId, messageText);
    }

    private Customer findOrCreateCustomerByWechatId(String wechatId) {
        LambdaQueryWrapper<Customer> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Customer::getWechatId, wechatId);
        Customer customer = customerService.getOne(queryWrapper);

        if (customer == null) {
            customer = new Customer();
            customer.setWechatId(wechatId);
            customer.setWechatNickname(wechatId);
            customer.setName(wechatId);
            customer.setSource("企微API");
            customer.setStatus(1);
            customer.setDeleted(0);
            customerService.save(customer);
        }

        return customer;
    }

    private void saveChatRecord(Long customerId, String wechatId, String messageText) {
        ChatRecord record = new ChatRecord();
        record.setCustomerId(customerId);
        record.setWechatId(wechatId);
        record.setContent(messageText);
        record.setCreateTime(LocalDateTime.now());
        record.setDeleted(0);
        chatRecordService.save(record);
    }
}
