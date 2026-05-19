package com.example.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.crm.entity.ChatRecord;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ChatRecordService extends IService<ChatRecord> {

    int importTxtFile(MultipartFile file, Long customerId, String wechatId);

    List<ChatRecord> getRecordsByWechatId(String wechatId);

    List<ChatRecord> getRecordsByCustomerId(Long customerId);

    void deleteByCustomerId(Long customerId);
}
