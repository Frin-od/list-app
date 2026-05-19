package com.example.crm.service.impl;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.crm.common.UserContext;
import com.example.crm.dao.TagMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Tag;
import com.example.crm.entity.User;
import com.example.crm.service.TagImportService;

@Service
public class TagImportServiceImpl implements TagImportService {

    private static final Logger log = LoggerFactory.getLogger(TagImportServiceImpl.class);
    private static final String[] COLORS = {
        "#409EFF", "#67C23A", "#E6A23C", "#F56C6C", "#909399",
        "#B37FEB", "#36CFC9", "#F2A900", "#E85C5C", "#79BBFF"
    };
    private static final Random RANDOM = new Random();

    private final TagMapper tagMapper;
    private final UserMapper userMapper;

    public TagImportServiceImpl(TagMapper tagMapper, UserMapper userMapper) {
        this.tagMapper = tagMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importExcel(MultipartFile file) {
        Long currentUserId = getCurrentUserId();
        log.info("用户ID={} 开始导入标签", currentUserId);

        Map<String, Object> result = new HashMap<>();
        List<String> success = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            // 从第 2 行开始（跳过标题行）
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String raw = getCellString(row.getCell(0));
                if (raw == null || raw.trim().isEmpty()) {
                    continue; // 跳过空行
                }
                String name = raw.trim();

                // 读取颜色（选填）
                String colorRaw = getCellString(row.getCell(1));
                String color;
                if (colorRaw != null && colorRaw.matches("^#[0-9A-Fa-f]{6}$")) {
                    color = colorRaw.toUpperCase();
                } else {
                    color = COLORS[RANDOM.nextInt(COLORS.length)];
                }

                // 查重
                List<Tag> existing = tagMapper.selectVisible(currentUserId);
                boolean dup = existing.stream().anyMatch(t -> name.equals(t.getName()));
                if (dup) {
                    errors.add("「" + name + "」已存在，跳过");
                    continue;
                }

                // 创建标签（私有标签）
                Tag tag = new Tag();
                tag.setName(name);
                tag.setColor(color);
                tag.setOwnerId(currentUserId);
                tag.setCreateTime(LocalDateTime.now());
                tag.setUpdateTime(LocalDateTime.now());
                tag.setDeleted(0);
                tagMapper.insert(tag);
                success.add(name);
            }
        } catch (Exception e) {
            log.error("Excel 导入失败", e);
            throw new RuntimeException("导入失败: " + e.getMessage());
        }

        result.put("total", success.size() + errors.size());
        result.put("successCount", success.size());
        result.put("errorCount", errors.size());
        result.put("errors", errors);
        log.info("导入完成：成功 {} 条，失败 {} 条", success.size(), errors.size());
        return result;
    }

    @Override
    public byte[] generateTemplate() {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("标签导入模板");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("标签名");
            header.createCell(1).setCellValue("色号（选填，如 #FF5733）");
            // 示例行
            Row example = sheet.createRow(1);
            example.createCell(0).setCellValue("示例标签");
            example.createCell(1).setCellValue("#E6A23C");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("生成模板失败", e);
        }
    }

    private String getCellString(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            default -> null;
        };
    }

    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) return null;
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }
}
