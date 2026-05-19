package com.example.crm.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.service.WeChatMessageService;

@RestController
@RequestMapping("/api/v1/wechat")
public class WeChatMessageController {

    private final WeChatMessageService weChatMessageService;

    public WeChatMessageController(WeChatMessageService weChatMessageService) {
        this.weChatMessageService = weChatMessageService;
    }

    @PostMapping("/message")
    public Result<Map<String, Object>> receiveMessage(@RequestBody Map<String, String> request) {
        String wechatId = request.get("wechat_id");
        String messageText = request.get("message_text");
        String customerIdStr = request.get("customer_id");

        if (wechatId == null || messageText == null) {
            return Result.error(400, "wechat_id 和 message_text 不能为空");
        }

        if (customerIdStr != null) {
            try {
                Long customerId = Long.parseLong(customerIdStr);
                weChatMessageService.receiveAndStoreMessage(customerId, wechatId, messageText);
            } catch (NumberFormatException e) {
                return Result.error(400, "customer_id 格式错误");
            }
        } else {
            weChatMessageService.receiveAndStoreMessage(wechatId, messageText);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("success", true);
        data.put("wechat_id", wechatId);
        return Result.success(data);
    }
}
