package com.example.crm.service;

import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.crm.entity.FollowTask;

public interface FollowTaskService extends IService<FollowTask> {

    // ========== V2.3 兼容方法 ==========

    /** 旧接口（无参数） */
    int generateTasks();

    void markDone(Long taskId);

    List<FollowTask> getTasksByStatus(String status);

    List<FollowTask> getAllTasks();

    FollowTask getTaskDetail(Long taskId);

    // ========== V2.4 新方法 ==========

    /**
     * 生成任务（支持数据隔离 + 选择式生成）
     *
     * @param operatorId   当前用户 ID
     * @param isAdmin      是否为管理员
     * @param customerIds   指定客户 ID 列表（可空）
     * @return 统计信息 {created, skipped, suggestedHidden, processedCustomerIds}
     */
    Map<String, Object> generateTasks(Long operatorId, boolean isAdmin, List<Long> customerIds);

    /**
     * 查询待处理任务（带用户隔离）
     */
    List<FollowTask> getTasksByStatus(String status, Long operatorId, boolean isAdmin);

    /**
     * 查询全部任务（带用户隔离）
     */
    List<FollowTask> getAllTasks(Long operatorId, boolean isAdmin);

    /**
     * 查询建议任务（hidden=1）
     */
    List<FollowTask> getSuggestedTasks(Long customerId, Long operatorId, boolean isAdmin);

    /**
     * 提升建议任务为主任务
     */
    boolean promoteSuggestedTask(Long taskId, Long operatorId, boolean isAdmin);
}
