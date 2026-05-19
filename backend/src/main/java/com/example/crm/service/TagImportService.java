package com.example.crm.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface TagImportService {

    Map<String, Object> importExcel(MultipartFile file);

    byte[] generateTemplate();
}
