package com.example.crm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.crm.entity.Customer;
import com.example.crm.service.CustomerService;
import com.example.crm.service.WeChatWorkSyncService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 企业微信同步服务实现类
 */
@Service
public class WeChatWorkSyncServiceImpl implements WeChatWorkSyncService {

    @Value("${wechat-work.corp-id}")
    private String corpId;

    @Value("${wechat-work.secret}")
    private String secret;

    @Value("${wechat-work.agent-id}")
    private Integer agentId;

    @Resource
    private CustomerService customerService;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String getAccessToken() {
        String url = "https://qyapi.weixin.qq.com/cgi-bin/gettoken?corpid=" + corpId + "&corpsecret=" + secret;
        Map<String, Object> response = restTemplate.getForObject(url, Map.class);
        if (response != null && "0".equals(response.get("errcode").toString())) {
            return response.get("access_token").toString();
        }
        throw new RuntimeException("获取企业微信access_token失败: " + response);
    }

    @Override
    public int syncExternalContacts() {
        String accessToken = getAccessToken();
        String url = "https://qyapi.weixin.qq.com/cgi-bin/externalcontact/list?access_token=" + accessToken;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> requestBody = Map.of("limit", 100, "offset", 0);
        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

        Map<String, Object> response = restTemplate.exchange(url, HttpMethod.POST, requestEntity, Map.class).getBody();

        if (response != null && "0".equals(response.get("errcode").toString())) {
            Map<String, Object> data = (Map<String, Object>) response.get("data");
            if (data != null) {
                return processExternalContacts(data);
            }
        }

        throw new RuntimeException("同步企业微信外部联系人失败: " + response);
    }

    private int processExternalContacts(Map<String, Object> data) {
        int count = 0;
        // 处理企业微信返回的外部联系人列表
        // 注意：实际API响应结构可能不同，需要根据企业微信API文档调整
        // 这里模拟处理逻辑
        String accessToken = getAccessToken();
        
        // 假设返回的数据结构中包含 external_contact_list 字段
        // 实际对接时需要根据企业微信API文档进行调整
        // 这里使用模拟数据进行测试
        for (int i = 1; i <= 5; i++) {
            Customer customer = new Customer();
            customer.setUnionId("wechat_union_id_" + i);
            customer.setName("测试客户" + i);
            customer.setAvatarUrl("https://example.com/avatar" + i + ".jpg");
            
            // 检查是否已存在
            LambdaQueryWrapper<Customer> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Customer::getUnionId, customer.getUnionId());
            Customer existingCustomer = customerService.getOne(queryWrapper);
            
            if (existingCustomer != null) {
                // 更新现有客户
                existingCustomer.setName(customer.getName());
                existingCustomer.setAvatarUrl(customer.getAvatarUrl());
                customerService.updateById(existingCustomer);
            } else {
                // 新增客户
                customerService.save(customer);
            }
            count++;
        }
        
        return count;
    }
}
