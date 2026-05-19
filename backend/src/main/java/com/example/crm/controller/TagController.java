package com.example.crm.controller;

import com.example.crm.common.Result;
import com.example.crm.entity.Tag;
import com.example.crm.service.TagService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tag")
public class TagController {

    private static final Logger logger = LoggerFactory.getLogger(TagController.class);

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping("/list")
    public Result<List<Tag>> list() {
        return Result.success(tagService.list());
    }

    @GetMapping("/customer/{customerId}")
    public Result<List<Tag>> getTagsByCustomer(@PathVariable Long customerId) {
        return Result.success(tagService.getTagsByCustomer(customerId));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Tag tag) {
        tagService.save(tag);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Tag tag) {
        tag.setId(id);
        tagService.updateById(tag);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        try {
            tagService.removeByIdWithAuth(id);
            return Result.success("删除成功");
        } catch (RuntimeException e) {
            logger.warn("标签删除被拒绝: {}", e.getMessage());
            return Result.error(403, e.getMessage());
        }
    }

    @PostMapping("/batch-delete")
    public Result<Map<String, Object>> batchDelete(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.error(400, "请选择至少一个标签");
        }
        Map<String, Object> result = tagService.batchDeleteWithAuth(ids);
        return Result.success(result);
    }
}
