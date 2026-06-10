package com.example.crm.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.exception.BusinessException;
import com.example.crm.service.WeComGroupMessageService;

/**
 * 模拟企业微信群发接口 — 严格按 docs/企业微信群发信息接口规范.md §5 实现
 * <p>
 * 真实环境: POST /cgi-bin/externalcontact/add_msg_template?access_token=...
 * Mock 环境: POST /api/v1/mock-wecom/add-msg-template
 * </p>
 */
@RestController
@RequestMapping("/api/v1/mock-wecom")
public class MockWeComController {

    private static final Logger log = LoggerFactory.getLogger(MockWeComController.class);

    @Value("${wecom.mock.enabled:true}")
    private boolean mockEnabled;

    private final WeComGroupMessageService weComGroupMessageService;

    public MockWeComController(WeComGroupMessageService weComGroupMessageService) {
        this.weComGroupMessageService = weComGroupMessageService;
    }

    /**
     * 创建企业群发（mock 入口）
     */
    @PostMapping("/add-msg-template")
    public Result<Map<String, Object>> addMsgTemplate(@RequestBody Map<String, Object> body) {
        if (!mockEnabled) {
            throw new BusinessException(403, "Mock WeCom 接口未启用");
        }
        if (body == null) {
            throw new BusinessException(400, "请求体不能为空");
        }
        // 按规范 §3.2 / §3.3 校验
        String chatType = (String) body.getOrDefault("chat_type", "single");
        @SuppressWarnings("unchecked")
        List<String> externalUserids = (List<String>) body.get("external_userid");
        String sender = (String) body.get("sender");
        Boolean allowSelect = (Boolean) body.getOrDefault("allow_select", true);

        @SuppressWarnings("unchecked")
        Map<String, Object> text = (Map<String, Object>) body.get("text");
        String content = text == null ? null : (String) text.get("content");

        if (externalUserids == null || externalUserids.isEmpty()) {
            return Result.error(40003, "不合法的 UserID：external_userid 不能为空");
        }
        // single 类型只取第一个
        String externalUserid = "group".equals(chatType) ? null : externalUserids.get(0);

        Map<String, Object> result = weComGroupMessageService.addMsgTemplate(
                externalUserid, sender, content, allowSelect != null && allowSelect);
        Integer errcode = (Integer) result.get("errcode");
        if (errcode != null && errcode != 0) {
            return Result.error(errcode, (String) result.get("errmsg"));
        }
        return Result.success(result);
    }

    /**
     * 查询群发任务状态（mock 进度）
     */
    @GetMapping("/task-status/{msgid}")
    public Result<Map<String, Object>> taskStatus(@PathVariable String msgid) {
        if (!mockEnabled) {
            throw new BusinessException(403, "Mock WeCom 接口未启用");
        }
        Map<String, Object> result = weComGroupMessageService.getTaskStatus(msgid);
        Integer errcode = (Integer) result.get("errcode");
        if (errcode != null && errcode != 0) {
            Map<String, Object> errBody = new HashMap<>();
            errBody.put("msgid", msgid);
            errBody.put("error", result.get("errmsg"));
            return Result.error(errcode, (String) result.get("errmsg"));
        }
        return Result.success(result);
    }
}
