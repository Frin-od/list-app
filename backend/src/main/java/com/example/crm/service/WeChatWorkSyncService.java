package com.example.crm.service;

/**
 * 企业微信同步服务接口
 */
public interface WeChatWorkSyncService {

    /**
     * 同步企业微信外部联系人
     * @return 同步成功的数量
     */
    int syncExternalContacts();

    /**
     * 获取企业微信访问令牌
     * @return 访问令牌
     */
    String getAccessToken();
}
