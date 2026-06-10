package com.example.crm.service;

import java.util.Map;

/**
 * 企业微信「创建企业群发」服务 — 真实场景需员工在客户端确认发送
 * <p>
 * 当前默认 mock 模式：返回 {errcode:0, msgid:"mock_..."}；不真正调企业微信 API。
 * 切真实模式：把 wecom.mock.enabled 设为 false 并配齐 corpId/secret/agentId。
 * </p>
 */
public interface WeComGroupMessageService {

    /**
     * 调用 add_msg_template 创建企业群发任务
     *
     * @param externalUserid 客户 external_userid（来自 customer.wechatId）
     * @param sender         发送成员 userid
     * @param textContent    文本消息内容
     * @param allowSelect    是否允许员工在客户端选择客户
     * @return Map 至少含 {errcode, errmsg, msgid}（mock 模式 msgid="mock_..."）
     */
    Map<String, Object> addMsgTemplate(String externalUserid,
                                       String sender,
                                       String textContent,
                                       boolean allowSelect);

    /**
     * 查询群发任务状态（mock 进度查询）
     */
    Map<String, Object> getTaskStatus(String msgid);
}
