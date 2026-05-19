package com.example.crm.service;

public interface IntimacyCalculatorService {

    /**
     * 计算指定客户的亲密关系评分。
     * 规则：intimacyScore = Math.min(聊天记录数 * 10 + 感谢次数 * 50, 100)
     * 其中"感谢次数"是聊天内容包含"谢谢"的记录条数
     * @param customerId 客户ID
     * @return 0-100 范围的整数分数
     */
    int calculateScore(Long customerId);
}
