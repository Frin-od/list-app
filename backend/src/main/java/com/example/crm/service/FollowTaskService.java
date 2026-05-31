package com.example.crm.service;

import java.util.List;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.crm.entity.FollowTask;

public interface FollowTaskService extends IService<FollowTask> {

    int generateTasks();

    void markDone(Long taskId);

    List<FollowTask> getTasksByStatus(String status);

    List<FollowTask> getAllTasks();

    FollowTask getTaskDetail(Long taskId);
}
