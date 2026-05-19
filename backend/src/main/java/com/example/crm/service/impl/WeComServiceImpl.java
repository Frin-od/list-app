package com.example.crm.service.impl;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.example.crm.dto.WeComCustomerDTO;
import com.example.crm.entity.Customer;
import com.example.crm.service.CustomerService;
import com.example.crm.service.WeComService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@Service
public class WeComServiceImpl implements WeComService {

    private static final Logger logger = LoggerFactory.getLogger(WeComServiceImpl.class);

    @Value("${wechat-work.corp-id:}")
    private String corpId;

    @Value("${wechat-work.secret:}")
    private String secret;

    private final RestTemplate restTemplate;
    private final CustomerService customerService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private volatile String cachedAccessToken;
    private volatile long tokenExpireTime;

    public WeComServiceImpl(RestTemplate restTemplate, CustomerService customerService) {
        this.restTemplate = restTemplate;
        this.customerService = customerService;
    }

    @Override
    public String getAccessToken() {
        if (cachedAccessToken != null && System.currentTimeMillis() < tokenExpireTime) {
            return cachedAccessToken;
        }

        String url = String.format("https://qyapi.weixin.qq.com/cgi-bin/gettoken?corpid=%s&corpsecret=%s", corpId, secret);
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());

            if (root.has("errcode") && root.get("errcode").asInt() != 0) {
                throw new RuntimeException("获取企微 access_token 失败: " + root.get("errmsg").asText());
            }

            cachedAccessToken = root.get("access_token").asText();
            int expiresIn = root.get("expires_in").asInt();
            tokenExpireTime = System.currentTimeMillis() + (expiresIn - 300) * 1000L;

            logger.info("企微 access_token 获取成功");
            return cachedAccessToken;
        } catch (Exception e) {
            logger.error("获取企微 access_token 失败", e);
            throw new RuntimeException("获取企微 access_token 失败: " + e.getMessage(), e);
        }
    }

    @Override
    public List<String> getCustomerList(String cursor, Integer limit) {
        String accessToken = getAccessToken();
        String url = String.format("https://qyapi.weixin.qq.com/cgi-bin/externalcontact/list?access_token=%s", accessToken);

        List<String> externalUserIds = new ArrayList<>();
        String nextCursor = cursor;

        try {
            do {
                String requestUrl = url + (nextCursor != null ? "&cursor=" + nextCursor : "")
                        + "&limit=" + (limit != null ? limit : 100);

                ResponseEntity<String> response = restTemplate.getForEntity(requestUrl, String.class);
                JsonNode root = objectMapper.readTree(response.getBody());

                if (root.has("errcode") && root.get("errcode").asInt() != 0) {
                    logger.error("获取企微客户列表失败: {}", root.get("errmsg").asText());
                    break;
                }

                JsonNode externalContactList = root.get("external_contact_list");
                if (externalContactList != null && externalContactList.isArray()) {
                    for (JsonNode node : externalContactList) {
                        externalUserIds.add(node.get("external_contact").get("external_userid").asText());
                    }
                }

                nextCursor = root.has("next_cursor") && !root.get("next_cursor").isNull()
                        ? root.get("next_cursor").asText() : null;
            } while (nextCursor != null && !nextCursor.isEmpty());

            logger.info("获取到企微客户列表，共 {} 个客户", externalUserIds.size());
        } catch (Exception e) {
            logger.error("获取企微客户列表失败", e);
            throw new RuntimeException("获取企微客户列表失败: " + e.getMessage(), e);
        }

        return externalUserIds;
    }

    @Override
    public WeComCustomerDTO getCustomerDetail(String externalUserid) {
        String accessToken = getAccessToken();
        String url = String.format("https://qyapi.weixin.qq.com/cgi-bin/externalcontact/get?access_token=%s&external_userid=%s",
                accessToken, externalUserid);

        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());

            if (root.has("errcode") && root.get("errcode").asInt() != 0) {
                logger.error("获取客户详情失败: {}", root.get("errmsg").asText());
                return null;
            }

            return objectMapper.treeToValue(root.get("external_contact"), WeComCustomerDTO.class);
        } catch (Exception e) {
            logger.error("获取客户详情失败", e);
            throw new RuntimeException("获取客户详情失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void syncCustomerInfo() {
        logger.info("开始同步企微客户信息");

        List<String> externalUserIds = getCustomerList(null, null);

        for (String externalUserid : externalUserIds) {
            try {
                WeComCustomerDTO dto = getCustomerDetail(externalUserid);
                if (dto == null) {
                    continue;
                }

                Customer existingCustomer = findCustomerByExternalId(externalUserid);
                if (existingCustomer == null) {
                    existingCustomer = new Customer();
                    existingCustomer.setDeleted(0);
                    existingCustomer.setStatus(1);
                }

                mapDtoToCustomer(dto, existingCustomer);

                if (existingCustomer.getId() == null) {
                    customerService.save(existingCustomer);
                    logger.info("新增客户: {}", existingCustomer.getName());
                } else {
                    customerService.updateById(existingCustomer);
                    logger.info("更新客户: {}", existingCustomer.getName());
                }
            } catch (Exception e) {
                logger.error("同步客户 {} 信息失败", externalUserid, e);
            }
        }

        logger.info("企微客户信息同步完成");
    }

    private Customer findCustomerByExternalId(String externalUserid) {
        LambdaQueryWrapper<Customer> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Customer::getWechatId, externalUserid)
                .eq(Customer::getDeleted, 0)
                .last("LIMIT 1");
        return customerService.getOne(queryWrapper);
    }

    private void mapDtoToCustomer(WeComCustomerDTO dto, Customer customer) {
        if (dto.getName() != null) {
            customer.setName(dto.getName());
        }
        if (dto.getAvatar() != null) {
            customer.setAvatarUrl(dto.getAvatar());
        }
        if (dto.getGender() != null) {
            customer.setGender(dto.getGender());
        }
        if (dto.getWechat_account() != null) {
            customer.setWechatId(dto.getWechat_account());
        }
        if (dto.getFollow_user() != null && !dto.getFollow_user().isEmpty()) {
            WeComCustomerDTO.FollowUser followUser = dto.getFollow_user().get(0);
            if (followUser.getRemark() != null && !followUser.getRemark().isEmpty()) {
                customer.setRemark(followUser.getRemark());
            }
        }
        if (dto.getExternal_userid() != null) {
            customer.setUnionId(dto.getExternal_userid());
        }

        customer.setLastContactTime(LocalDateTime.now());
    }
}
