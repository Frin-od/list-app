package com.example.crm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.crm.dao.ChatRecordMapper;
import com.example.crm.entity.ChatRecord;
import com.example.crm.service.IntimacyCalculatorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class IntimacyCalculatorServiceImpl implements IntimacyCalculatorService {

    private static final Logger log = LoggerFactory.getLogger(IntimacyCalculatorServiceImpl.class);

    private final ChatRecordMapper chatRecordMapper;

    public IntimacyCalculatorServiceImpl(ChatRecordMapper chatRecordMapper) {
        this.chatRecordMapper = chatRecordMapper;
    }

    @Override
    public int calculateScore(Long customerId) {
        // 1. 获取该客户的所有未删除聊天记录
        LambdaQueryWrapper<ChatRecord> query = new LambdaQueryWrapper<>();
        query.eq(ChatRecord::getCustomerId, customerId)
                .eq(ChatRecord::getDeleted, 0);
        List<ChatRecord> records = chatRecordMapper.selectList(query);

        if (records == null || records.isEmpty()) {
            log.info("客户 {} 无聊天记录，亲密评分为 0", customerId);
            return 0;
        }

        // 2. 统计聊天条数
        int count = records.size();

        // 3. 统计包含"谢谢"的记录条数
        long thanksCount = records.stream()
                .filter(r -> r.getContent() != null && r.getContent().contains("谢谢"))
                .count();

        // 4. 计算公式：条数 * 10 + 感谢次数 * 50，上限 100
        int raw = (int) (count * 10 + thanksCount * 50);
        int score = Math.min(raw, 100);

        log.info("客户 {} 亲密评分计算完成：{} (聊天条数={}, 感谢次数={})", customerId, score, count, thanksCount);
        return score;
    }
}
