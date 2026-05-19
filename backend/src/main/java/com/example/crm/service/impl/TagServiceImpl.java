package com.example.crm.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.common.UserContext;
import com.example.crm.dao.TagMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Tag;
import com.example.crm.entity.User;
import com.example.crm.exception.BusinessException;
import com.example.crm.service.TagService;

@Service
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    private static final Logger logger = LoggerFactory.getLogger(TagServiceImpl.class);

    private final TagMapper tagMapper;
    private final UserMapper userMapper;

    public TagServiceImpl(TagMapper tagMapper, UserMapper userMapper) {
        this.tagMapper = tagMapper;
        this.userMapper = userMapper;
    }

    @Override
    public List<Tag> getTagsByCustomer(Long customerId) {
        return tagMapper.selectByCustomerId(customerId);
    }

    /**
     * 列表查询：公私分离
     * 管理员 -> 全量
     * 普通用户 -> 公共标签 (owner_id IS NULL) + 自己的私有标签
     */
    @Override
    public List<Tag> list() {
        Long userId = resolveUserIdForQuery();
        logger.debug("TagService.list() userId={} (null=admin/all)", userId);
        return tagMapper.selectVisible(userId);
    }

    /**
     * 创建标签：自动设置 ownerId = 当前用户（私有标签）
     */
    @Override
    public boolean save(Tag tag) {
        if (tag.getOwnerId() == null) {
            Long currentUserId = getCurrentUserId();

            // 防御性校验：非管理员必须可解析用户 ID
            if (currentUserId == null && !UserContext.isAdmin()) {
                throw new BusinessException(400, "用户信息缺失，无法创建标签，请重新登录");
            }
            tag.setOwnerId(currentUserId);
            logger.info("auto-set ownerId={} for tag: {}", currentUserId, tag.getName());
        }
        return super.save(tag);
    }

    /**
     * 删除标签（带权限校验）
     * - 公共标签 (ownerId=null) -> 仅管理员可删
     * - 私有标签 (ownerId!=null) -> 仅创建者可删
     */
    public boolean removeByIdWithAuth(Long id) {
        Tag tag = this.getById(id);
        if (tag == null) {
            throw new RuntimeException("标签不存在");
        }

        Long currentUserId = getCurrentUserId();
        boolean isAdmin = UserContext.isAdmin();

        if (tag.getOwnerId() == null) {
            if (!isAdmin) {
                throw new RuntimeException("公共标签 " + tag.getName() + " 仅管理员可删除");
            }
            logger.info("admin deleting public tag: {}", tag.getName());
        } else {
            if (!isAdmin && !tag.getOwnerId().equals(currentUserId)) {
                throw new RuntimeException("私有标签 " + tag.getName() + " 仅创建者可删除");
            }
            logger.info("deleting private tag: {} ownerId={}", tag.getName(), tag.getOwnerId());
        }

        return super.removeById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchDeleteWithAuth(List<Long> ids) {
        int successCount = 0;
        int failCount = 0;
        List<String> failReasons = new ArrayList<>();

        for (Long id : ids) {
            try {
                removeByIdWithAuth(id);
                successCount++;
            } catch (RuntimeException e) {
                failCount++;
                failReasons.add(e.getMessage());
            }
        }

        String message;
        if (failCount == 0) {
            message = "成功删除 " + successCount + " 个标签";
        } else {
            message = "成功删除 " + successCount + " 个，跳过 " + failCount + " 个（" + String.join("; ", failReasons) + "）";
        }

        Map<String, Object> result = new HashMap<>();
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("message", message);
        logger.info("批量删除完成：{}", message);
        return result;
    }

    // ================================================================
    //  helper
    // ================================================================

    private Long resolveUserIdForQuery() {
        if (UserContext.isAdmin()) {
            return null;
        }
        return getCurrentUserId();
    }

    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) {
            return null;
        }
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }
}
