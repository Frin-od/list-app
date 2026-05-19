package com.example.crm.service;

public interface WeChatMessageService {

    void receiveAndStoreMessage(String wechatId, String messageText);

    void receiveAndStoreMessage(Long customerId, String wechatId, String messageText);
}
