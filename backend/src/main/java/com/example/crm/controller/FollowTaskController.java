package com.example.crm.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.entity.FollowTask;
import com.example.crm.service.FollowTaskService;

@RestController
@RequestMapping("/api/v1/follow-task")
public class FollowTaskController {

    private final FollowTaskService followTaskService;

    public FollowTaskController(FollowTaskService followTaskService) {
        this.followTaskService = followTaskService;
    }

    @PostMapping("/generate")
    public Result<Integer> generate() {
        int count = followTaskService.generateTasks();
        return Result.success(count);
    }

    @GetMapping("/list")
    public Result<List<FollowTask>> list(@RequestParam(required = false) String status) {
        if (status != null && !status.isEmpty()) {
            return Result.success(followTaskService.getTasksByStatus(status));
        }
        return Result.success(followTaskService.getAllTasks());
    }

    @GetMapping("/{taskId}")
    public Result<FollowTask> detail(@PathVariable Long taskId) {
        FollowTask task = followTaskService.getTaskDetail(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }
        return Result.success(task);
    }

    @PutMapping("/{taskId}/done")
    public Result<Void> markDone(@PathVariable Long taskId) {
        followTaskService.markDone(taskId);
        return Result.success();
    }
}
