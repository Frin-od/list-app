package com.example.crm.service.impl;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.FollowTaskMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.FollowTask;
import com.example.crm.service.FollowTaskService;

@Service
public class FollowTaskServiceImpl extends ServiceImpl<FollowTaskMapper, FollowTask> implements FollowTaskService {

    private static final Logger log = LoggerFactory.getLogger(FollowTaskServiceImpl.class);

    private final FollowTaskMapper followTaskMapper;
    private final CustomerMapper customerMapper;

    public FollowTaskServiceImpl(FollowTaskMapper followTaskMapper, CustomerMapper customerMapper) {
        this.followTaskMapper = followTaskMapper;
        this.customerMapper = customerMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generateTasks() {
        int totalCreated = 0;
        LocalDateTime now = LocalDateTime.now();

        // 批量预加载所有待处理任务，按 customerId+taskType 分组，避免 N+1 查询
        List<FollowTask> allPendingTasks = followTaskMapper.selectList(
                new QueryWrapper<FollowTask>()
                        .in("status", "PENDING", "OVERDUE")
                        .eq("deleted", 0));
        Map<String, Boolean> pendingTaskMap = new HashMap<>(allPendingTasks.size());
        for (FollowTask task : allPendingTasks) {
            pendingTaskMap.put(task.getCustomerId() + ":" + task.getTaskType(), true);
        }

        List<Customer> allCustomers = customerMapper.selectList(
                new QueryWrapper<Customer>().eq("deleted", 0));

        for (Customer customer : allCustomers) {
            totalCreated += checkAndCreateFirstContactTask(customer, now, pendingTaskMap);
            totalCreated += checkAndCreateIntervalTask(customer, now, pendingTaskMap);
            totalCreated += checkAndCreateLowIntimacyTask(customer, pendingTaskMap);
        }

        log.info("任务生成完成，共创建 {} 条跟进任务", totalCreated);
        return totalCreated;
    }

    private int checkAndCreateFirstContactTask(Customer customer, LocalDateTime now, Map<String, Boolean> pendingTaskMap) {
        if (customer.getCreateTime() == null) return 0;
        if (customer.getLastContactTime() != null) return 0;

        long hoursSinceCreate = java.time.Duration.between(customer.getCreateTime(), now).toHours();
        if (hoursSinceCreate <= 24) return 0;

        // 使用预加载的 Map 替代数据库查询
        if (pendingTaskMap.containsKey(customer.getId() + ":FIRST_CONTACT")) return 0;

        FollowTask task = new FollowTask();
        task.setCustomerId(customer.getId());
        task.setTaskType("FIRST_CONTACT");
        task.setTriggerTime(customer.getCreateTime().plusHours(24));
        task.setStatus("PENDING");
        baseMapper.insert(task);
        log.debug("创建 FIRST_CONTACT 任务：客户ID={}", customer.getId());
        return 1;
    }

    private int checkAndCreateIntervalTask(Customer customer, LocalDateTime now, Map<String, Boolean> pendingTaskMap) {
        if (customer.getLastContactTime() == null) return 0;

        long daysSinceLastContact = java.time.Duration.between(customer.getLastContactTime(), now).toDays();
        if (daysSinceLastContact < 7) return 0;

        // 使用预加载的 Map 替代数据库查询
        if (pendingTaskMap.containsKey(customer.getId() + ":INTERVAL")) return 0;

        FollowTask task = new FollowTask();
        task.setCustomerId(customer.getId());
        task.setTaskType("INTERVAL");
        task.setTriggerTime(customer.getLastContactTime().plusDays(7));
        task.setStatus("PENDING");
        baseMapper.insert(task);
        log.debug("创建 INTERVAL 任务：客户ID={}", customer.getId());
        return 1;
    }

    private int checkAndCreateLowIntimacyTask(Customer customer, Map<String, Boolean> pendingTaskMap) {
        if (customer.getIntimacyScore() == null) return 0;
        if (customer.getIntimacyScore() >= 30) return 0;

        // 使用预加载的 Map 替代数据库查询
        if (pendingTaskMap.containsKey(customer.getId() + ":LOW_INTIMACY")) return 0;

        FollowTask task = new FollowTask();
        task.setCustomerId(customer.getId());
        task.setTaskType("LOW_INTIMACY");
        task.setTriggerTime(LocalDateTime.now());
        task.setStatus("PENDING");
        baseMapper.insert(task);
        log.debug("创建 LOW_INTIMACY 任务：客户ID={}", customer.getId());
        return 1;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markDone(Long taskId) {
        FollowTask task = baseMapper.selectById(taskId);
        if (task == null) {
            log.warn("任务不存在：ID={}", taskId);
            return;
        }
        task.setStatus("DONE");
        baseMapper.updateById(task);
        log.info("任务已标记完成：ID={}", taskId);
    }

    @Override
    public List<FollowTask> getTasksByStatus(String status) {
        return followTaskMapper.selectByStatusWithCustomer(status);
    }

    @Override
    public List<FollowTask> getAllTasks() {
        return followTaskMapper.selectAllWithCustomer();
    }

    @Override
    public FollowTask getTaskDetail(Long taskId) {
        return followTaskMapper.selectByIdWithCustomer(taskId);
    }
}
