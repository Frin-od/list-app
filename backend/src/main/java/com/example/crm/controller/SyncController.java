package com.example.crm.controller;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.service.WeChatWorkSyncService;

/**
 * 同步控制器
 */
@RestController
@RequestMapping("/api/v1/sync")
public class SyncController {

    @Resource
    private WeChatWorkSyncService weChatWorkSyncService;

    /**
     * 同步企业微信外部联系人
     *
     * @return 同步结果
     */
    @PostMapping("/wechat")
    public Result<Map<String, Object>> syncWeChat() {
        int count = weChatWorkSyncService.syncExternalContacts();
        Map<String, Object> result = Map.of(
                "success", true,
                "count", count
        );
        return Result.success(result);
    }
}
