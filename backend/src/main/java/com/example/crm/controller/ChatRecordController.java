package com.example.crm.controller;

import com.example.crm.common.Result;
import com.example.crm.entity.ChatRecord;
import com.example.crm.service.ChatRecordService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatRecordController {

    private final ChatRecordService chatRecordService;

    public ChatRecordController(ChatRecordService chatRecordService) {
        this.chatRecordService = chatRecordService;
    }

    @PostMapping("/import-txt")
    public Result<Map<String, Object>> importTxt(
            @RequestParam("file") MultipartFile file,
            @RequestParam("customerId") Long customerId,
            @RequestParam("wechatId") String wechatId) {

        if (file.isEmpty()) {
            return Result.error(400, "文件不能为空");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".txt")) {
            return Result.error(400, "仅支持TXT格式文件");
        }

        int count = chatRecordService.importTxtFile(file, customerId, wechatId);

        Map<String, Object> data = new HashMap<>();
        data.put("importCount", count);
        data.put("customerId", customerId);
        data.put("wechatId", wechatId);
        return Result.success(data);
    }

    @GetMapping("/records")
    public Result<List<ChatRecord>> getRecords(@RequestParam("wechatId") String wechatId) {
        List<ChatRecord> records = chatRecordService.getRecordsByWechatId(wechatId);
        return Result.success(records);
    }

    @GetMapping("/list")
    public Result<List<ChatRecord>> getRecordsByCustomerId(@RequestParam("customerId") Long customerId) {
        List<ChatRecord> records = chatRecordService.getRecordsByCustomerId(customerId);
        return Result.success(records);
    }

    @DeleteMapping("/list")
    public Result<String> deleteByCustomerId(@RequestParam("customerId") Long customerId) {
        chatRecordService.deleteByCustomerId(customerId);
        return Result.success("删除成功");
    }
}
