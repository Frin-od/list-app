package com.example.crm.service.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.crm.service.WeComGroupMessageService;

/**
 * 企业微信群发 — Mock 实现
 * <p>
 * 严格按 docs/企业微信群发信息接口规范.md §5 实现：
 * - 路径：/api/v1/mock-wecom/add-msg-template
 * - 入参校验：external_userid 非空、text.content ≤ 4000 字节
 * - 出参：{errcode, errmsg, msgid}
 * </p>
 */
@Service
public class WeComGroupMessageServiceImpl implements WeComGroupMessageService {

    private static final Logger log = LoggerFactory.getLogger(WeComGroupMessageServiceImpl.class);

    private static final int MAX_TEXT_BYTES = 4000;

    @Value("${wecom.mock.enabled:true}")
    private boolean mockMode;

    private final AtomicLong msgSeq = new AtomicLong(0);
    private final Map<String, MockTaskStatus> taskStore = new ConcurrentHashMap<>();

    @Override
    public Map<String, Object> addMsgTemplate(String externalUserid,
                                              String sender,
                                              String textContent,
                                              boolean allowSelect) {
        Map<String, Object> result = new HashMap<>();

        // 入参校验（按企业微信接口规范）
        if (externalUserid == null || externalUserid.trim().isEmpty()) {
            result.put("errcode", 40003);
            result.put("errmsg", "不合法的 UserID：external_userid 不能为空");
            return result;
        }
        if (textContent == null || textContent.isEmpty()) {
            result.put("errcode", 40004);
            result.put("errmsg", "消息内容不能为空");
            return result;
        }
        if (textContent.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_TEXT_BYTES) {
            result.put("errcode", 40005);
            result.put("errmsg", "text.content 超过 " + MAX_TEXT_BYTES + " 字节限制");
            return result;
        }

        String mockMsgid = buildMockMsgid();

        if (mockMode) {
            // mock 模式：仅记录 + 模拟任务状态；不真正调企业微信
            log.info("[MOCK-WeCom] add_msg_template: externalUserid={}, sender={}, allowSelect={}, bytes={}",
                    externalUserid, sender, allowSelect, textContent.getBytes().length);
            taskStore.put(mockMsgid, new MockTaskStatus(externalUserid, 1, 1, 0, 0));
            result.put("errcode", 0);
            result.put("errmsg", "ok");
            result.put("msgid", mockMsgid);
            return result;
        }

        // 真实模式留作 follow-up：构造请求体 + 调 add_msg_template + 处理 40003/40014 等错误码
        log.warn("真实 WeCom 模式尚未实现，返回 mock 结果");
        result.put("errcode", 0);
        result.put("errmsg", "ok (real mode not implemented, mock fallback)");
        result.put("msgid", mockMsgid);
        return result;
    }

    @Override
    public Map<String, Object> getTaskStatus(String msgid) {
        Map<String, Object> result = new HashMap<>();
        MockTaskStatus t = taskStore.get(msgid);
        if (t == null) {
            result.put("errcode", 40004);
            result.put("errmsg", "msgid 不存在");
            return result;
        }
        Map<String, Object> taskStatus = new HashMap<>();
        taskStatus.put("msgid", msgid);
        taskStatus.put("total", t.total);
        taskStatus.put("pending_confirm", t.pendingConfirm);
        taskStatus.put("sent_success", t.sentSuccess);
        taskStatus.put("sent_fail", t.sentFail);
        result.put("errcode", 0);
        result.put("errmsg", "ok");
        result.put("task_status", taskStatus);
        return result;
    }

    private String buildMockMsgid() {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return "mock_" + stamp + "_" + (msgSeq.incrementAndGet());
    }

    private static class MockTaskStatus {
        final String externalUserid;
        final int total;
        final int pendingConfirm;
        final int sentSuccess;
        final int sentFail;

        MockTaskStatus(String externalUserid, int total, int pendingConfirm, int sentSuccess, int sentFail) {
            this.externalUserid = externalUserid;
            this.total = total;
            this.pendingConfirm = pendingConfirm;
            this.sentSuccess = sentSuccess;
            this.sentFail = sentFail;
        }
    }
}
