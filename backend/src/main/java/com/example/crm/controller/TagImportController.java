package com.example.crm.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.crm.common.Result;
import com.example.crm.service.TagImportService;

@RestController
@RequestMapping("/api/v1/tag")
public class TagImportController {

    private static final Logger log = LoggerFactory.getLogger(TagImportController.class);

    private final TagImportService tagImportService;

    public TagImportController(TagImportService tagImportService) {
        this.tagImportService = tagImportService;
    }

    @PostMapping("/import")
    public Result<Map<String, Object>> importTags(@RequestParam("file") MultipartFile file) {
        log.info("标签导入请求: filename={}, size={}", file.getOriginalFilename(), file.getSize());
        Map<String, Object> result = tagImportService.importExcel(file);
        return Result.success(result);
    }

    @GetMapping("/import/template")
    public ResponseEntity<byte[]> downloadTemplate() {
        byte[] data = tagImportService.generateTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDispositionFormData("attachment", "tag_import_template.xlsx");
        return ResponseEntity.ok().headers(headers).body(data);
    }
}
