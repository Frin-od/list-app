package com.example.crm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.crm.entity.Tag;

import java.util.List;
import java.util.Map;

public interface TagService extends IService<Tag> {

    List<Tag> getTagsByCustomer(Long customerId);

    /** 带权限校验的删除 */
    boolean removeByIdWithAuth(Long id);

    /** 批量删除（逐条校验权限，返回结果统计） */
    Map<String, Object> batchDeleteWithAuth(List<Long> ids);
}
