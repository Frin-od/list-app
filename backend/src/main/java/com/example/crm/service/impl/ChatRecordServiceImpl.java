package com.example.crm.service.impl;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.dao.ChatRecordMapper;
import com.example.crm.entity.ChatRecord;
import com.example.crm.service.ChatRecordService;

@Service
public class ChatRecordServiceImpl extends ServiceImpl<ChatRecordMapper, ChatRecord> implements ChatRecordService {

    private final ChatRecordMapper chatRecordMapper;

    public ChatRecordServiceImpl(ChatRecordMapper chatRecordMapper) {
        this.chatRecordMapper = chatRecordMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importTxtFile(MultipartFile file, Long customerId, String wechatId) {
        List<ChatRecord> records = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            StringBuilder contentBuffer = new StringBuilder();

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    if (contentBuffer.length() > 0) {
                        ChatRecord record = new ChatRecord();
                        record.setCustomerId(customerId);
                        record.setWechatId(wechatId);
                        record.setContent(contentBuffer.toString());
                        record.setCreateTime(LocalDateTime.now());
                        record.setDeleted(0);
                        records.add(record);
                        contentBuffer.setLength(0);
                    }
                    continue;
                }
                if (contentBuffer.length() > 0) {
                    contentBuffer.append("\n");
                }
                contentBuffer.append(line);
            }

            if (contentBuffer.length() > 0) {
                ChatRecord record = new ChatRecord();
                record.setCustomerId(customerId);
                record.setWechatId(wechatId);
                record.setContent(contentBuffer.toString());
                record.setCreateTime(LocalDateTime.now());
                record.setDeleted(0);
                records.add(record);
            }
        } catch (Exception e) {
            throw new RuntimeException("读取TXT文件失败: " + e.getMessage(), e);
        }

        if (records.isEmpty()) {
            return 0;
        }

        return chatRecordMapper.batchInsert(records);
    }

    @Override
    public List<ChatRecord> getRecordsByWechatId(String wechatId) {
        LambdaQueryWrapper<ChatRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ChatRecord::getWechatId, wechatId).eq(ChatRecord::getDeleted, 0).orderByAsc(ChatRecord::getCreateTime);
        return chatRecordMapper.selectList(queryWrapper);
    }

    @Override
    public List<ChatRecord> getRecordsByCustomerId(Long customerId) {
        LambdaQueryWrapper<ChatRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ChatRecord::getCustomerId, customerId).eq(ChatRecord::getDeleted, 0).orderByAsc(ChatRecord::getCreateTime);
        return chatRecordMapper.selectList(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByCustomerId(Long customerId) {
        LambdaUpdateWrapper<ChatRecord> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(ChatRecord::getCustomerId, customerId).set(ChatRecord::getDeleted, 1);
        this.update(updateWrapper);
    }
}
