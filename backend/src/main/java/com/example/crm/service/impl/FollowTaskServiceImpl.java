package com.example.crm.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
import com.example.crm.service.SopService;
import com.example.crm.vo.SopStepVO;
import com.example.crm.vo.SopSuggestionVO;

/**
 * FollowTask 跟进任务服务实现
 * <p>
 * V2.4 改进：
 * - 数据隔离：基于 customer.create_by 按用户隔离
 * - 任务合并：每客户每阶段仅 1 条主任务 + N 条隐藏建议任务
 * - 选择式生成：支持指定 customerIds 生成
 * </p>
 */
@Service
public class FollowTaskServiceImpl extends ServiceImpl<FollowTaskMapper, FollowTask> implements FollowTaskService {

    private static final Logger log = LoggerFactory.getLogger(FollowTaskServiceImpl.class);

    /** follow_task.task_type 列是 VARCHAR(32)，超长 step.title 截断防 SQL 异常 */
    private static final int TASK_TYPE_MAX_LEN = 32;

    /** admin 的 ownerUserId 标识（传递给 Mapper 用 -1 表示查全量） */
    private static final Long ADMIN_OWNER_ID = -1L;

    private final CustomerMapper customerMapper;
    private final SopService sopService;

    public FollowTaskServiceImpl(CustomerMapper customerMapper, SopService sopService) {
        this.customerMapper = customerMapper;
        this.sopService = sopService;
    }

    // ========== V2.4 新方法 ==========

    /**
     * 生成任务（支持数据隔离 + 选择式生成）
     *
     * @param operatorId   当前用户 ID
     * @param isAdmin      是否为管理员
     * @param customerIds   指定客户 ID 列表（可空，为空则按权限筛选全部客户）
     * @return 统计信息 {created, skipped, suggestedHidden, processedCustomerIds}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> generateTasks(Long operatorId, boolean isAdmin, List<Long> customerIds) {
        Map<String, Object> result = new HashMap<>();
        int totalCreated = 0, totalSkipped = 0, totalSuggestedHidden = 0;
        List<Long> processedCustomerIds = new ArrayList<>();

        LocalDateTime now = LocalDateTime.now();

        // 1. 构建客户查询条件
        List<Customer> customers = loadCustomersForGeneration(operatorId, isAdmin, customerIds);
        if (customers.isEmpty()) {
            log.info("无可生成任务的客户，operatorId={}, isAdmin={}", operatorId, isAdmin);
            result.put("created", 0);
            result.put("skipped", 0);
            result.put("suggestedHidden", 0);
            result.put("processedCustomerIds", processedCustomerIds);
            return result;
        }

        // 2. 批量预加载所有待处理任务（按 customerId+taskType 分组）
        Map<String, Boolean> pendingTaskMap = buildPendingTaskMap();

        // 3. 遍历客户生成任务
        for (Customer customer : customers) {
            Map<String, Object> stats = generateTasksForCustomerV2(customer, now, pendingTaskMap);
            if (stats != null) {
                totalCreated += (Integer) stats.get("created");
                totalSkipped += (Integer) stats.get("skipped");
                totalSuggestedHidden += (Integer) stats.get("suggestedHidden");
                if ((Integer) stats.get("created") > 0 || (Integer) stats.get("skipped") > 0) {
                    processedCustomerIds.add(customer.getId());
                }
            }
        }

        log.info("SOP 跟进任务生成完成，共创建 {} 条，忽略 {} 条，建议任务 {} 条，处理客户 {} 个",
                totalCreated, totalSkipped, totalSuggestedHidden, processedCustomerIds.size());

        result.put("created", totalCreated);
        result.put("skipped", totalSkipped);
        result.put("suggestedHidden", totalSuggestedHidden);
        result.put("processedCustomerIds", processedCustomerIds);
        return result;
    }

    /**
     * 查询待处理任务（带用户隔离）
     */
    @Override
    public List<FollowTask> getTasksByStatus(String status, Long operatorId, boolean isAdmin) {
        Long ownerId = isAdmin ? ADMIN_OWNER_ID : operatorId;
        return baseMapper.selectByStatusWithOwner(status, ownerId);
    }

    /**
     * 查询全部任务（带用户隔离）
     */
    @Override
    public List<FollowTask> getAllTasks(Long operatorId, boolean isAdmin) {
        Long ownerId = isAdmin ? ADMIN_OWNER_ID : operatorId;
        return baseMapper.selectAllWithOwner(ownerId);
    }

    /**
     * 查询建议任务（hidden=1）
     */
    @Override
    public List<FollowTask> getSuggestedTasks(Long customerId, Long operatorId, boolean isAdmin) {
        Long ownerId = isAdmin ? ADMIN_OWNER_ID : operatorId;
        return baseMapper.selectSuggestedByCustomer(customerId, ownerId);
    }

    /**
     * 提升建议任务为主任务
     *
     * @param taskId      建议任务 ID
     * @param operatorId  当前用户 ID
     * @param isAdmin     是否为管理员
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean promoteSuggestedTask(Long taskId, Long operatorId, boolean isAdmin) {
        FollowTask task = baseMapper.selectById(taskId);
        if (task == null || task.getHidden() == null || task.getHidden() != 1) {
            log.warn("promote 失败：任务不存在或不是建议任务，taskId={}", taskId);
            return false;
        }

        // 权限校验
        Customer customer = customerMapper.selectById(task.getCustomerId());
        if (customer == null) {
            return false;
        }
        if (!isAdmin && !operatorId.equals(customer.getCreateBy())) {
            log.warn("promote 越权：operatorId={} 无权操作 customerId={}", operatorId, customer.getId());
            return false;
        }

        // 解析 stage 从 taskType
        String stage = parseStageFromTaskType(task.getTaskType());

        // 找当前主任务
        List<FollowTask> mainTasks = baseMapper.selectList(
                new QueryWrapper<FollowTask>()
                        .eq("customer_id", task.getCustomerId())
                        .eq("hidden", 0)
                        .eq("deleted", 0)
                        .ne("id", taskId)  // 排除自己
        );
        // 匹配同 stage 的主任务
        FollowTask mainTask = mainTasks.stream()
                .filter(t -> parseStageFromTaskType(t.getTaskType()).equals(stage))
                .findFirst()
                .orElse(null);

        // 降级原主任务
        if (mainTask != null) {
            mainTask.setHidden(1);
            baseMapper.updateById(mainTask);
            log.debug("降级原主任务：taskId={}", mainTask.getId());
        }

        // 提升当前任务
        task.setHidden(0);
        task.setPriority("HIGH");  // 用户主动选择，设为高优先级
        baseMapper.updateById(task);
        log.info("提升建议任务为主任务：taskId={}, stage={}", taskId, stage);

        return true;
    }

    // ========== V2.4 兼容性方法（保留旧签名，内部调用新方法） ==========

    /**
     * 兼容 V2.3 旧接口
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generateTasks() {
        Map<String, Object> result = generateTasks(null, true, null);
        return (Integer) result.get("created");
    }

    @Override
    public List<FollowTask> getTasksByStatus(String status) {
        return baseMapper.selectByStatusWithCustomer(status);
    }

    @Override
    public List<FollowTask> getAllTasks() {
        return baseMapper.selectAllWithCustomer();
    }

    @Override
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
    public FollowTask getTaskDetail(Long taskId) {
        return baseMapper.selectByIdWithCustomer(taskId);
    }

    // ========== 私有辅助方法 ==========

    /**
     * 根据权限加载客户列表
     */
    private List<Customer> loadCustomersForGeneration(Long operatorId, boolean isAdmin, List<Long> customerIds) {
        if (customerIds != null && !customerIds.isEmpty()) {
            // 指定客户列表模式
            List<Customer> specified = customerMapper.selectBatchIds(customerIds);
            if (isAdmin) {
                // admin 跳过 create_by 校验
                return specified.stream()
                        .filter(c -> c.getDeleted() == null || c.getDeleted() == 0)
                        .collect(Collectors.toList());
            } else {
                // 普通用户过滤越权客户（静默跳过）
                return specified.stream()
                        .filter(c -> c.getDeleted() == null || c.getDeleted() == 0)
                        .filter(c -> operatorId.equals(c.getCreateBy()))
                        .collect(Collectors.toList());
            }
        }

        // 全量模式
        QueryWrapper<Customer> q = new QueryWrapper<Customer>().eq("deleted", 0);
        if (!isAdmin && operatorId != null) {
            q.eq("create_by", operatorId);
        }
        return customerMapper.selectList(q);
    }

    /**
     * 构建 pending 任务 Map（用于去重）
     */
    private Map<String, Boolean> buildPendingTaskMap() {
        List<FollowTask> allPendingTasks = baseMapper.selectList(
                new QueryWrapper<FollowTask>()
                        .in("status", "PENDING", "OVERDUE")
                        .eq("deleted", 0));
        Map<String, Boolean> map = new HashMap<>(allPendingTasks.size());
        for (FollowTask task : allPendingTasks) {
            map.put(task.getCustomerId() + ":" + task.getTaskType(), true);
        }
        return map;
    }

    /**
     * V2.4 任务生成逻辑：按 stage 分组，每组只生成 1 条主任务 + N 条隐藏建议任务
     */
    private Map<String, Object> generateTasksForCustomerV2(Customer customer, LocalDateTime now,
                                                          Map<String, Boolean> pendingTaskMap) {
        SopSuggestionVO sop;
        try {
            sop = sopService.generateSop(customer, false);
        } catch (Exception e) {
            log.warn("客户 {} SOP 评估失败，跳过: {}", customer.getId(), e.getMessage());
            return null;
        }
        if (sop == null || sop.getSteps() == null || sop.getSteps().isEmpty()) {
            return null;
        }

        Map<String, Object> stats = new HashMap<>();
        int created = 0, skipped = 0, suggestedHidden = 0;

        // 按 stage 分组
        Map<String, List<SopStepVO>> byStage = new LinkedHashMap<>();
        for (SopStepVO step : sop.getSteps()) {
            if (step.getTitle() == null) continue;
            byStage.computeIfAbsent(sop.getStage(), k -> new ArrayList<>()).add(step);
        }

        // 每阶段只生成 1 条主任务
        for (Map.Entry<String, List<SopStepVO>> entry : byStage.entrySet()) {
            String stage = entry.getKey();
            List<SopStepVO> steps = entry.getValue();

            // 按优先级排序（HIGH > MEDIUM > LOW，同优先级按 stepOrder 升序）
            steps.sort((a, b) -> {
                int pa = priorityOrder(a.getPriority()), pb = priorityOrder(b.getPriority());
                return pa != pb ? pa - pb : Integer.compare(a.getOrder(), b.getOrder());
            });

            SopStepVO mainStep = steps.get(0);
            String dedupKey = customer.getId() + ":" + buildTaskType(stage, mainStep.getTitle());

            if (pendingTaskMap.containsKey(dedupKey)) {
                skipped++;
            } else {
                FollowTask task = new FollowTask();
                task.setCustomerId(customer.getId());
                task.setTaskType(buildTaskType(stage, mainStep.getTitle()));
                task.setTriggerTime(computeTriggerTime(now, mainStep.getDueDays()));
                task.setStatus("PENDING");
                task.setPriority(mainStep.getPriority());
                task.setHidden(0);  // 主任务
                baseMapper.insert(task);
                pendingTaskMap.put(dedupKey, true);
                created++;
                log.debug("创建主任务: customerId={}, stage={}, title={}", customer.getId(), stage, mainStep.getTitle());
            }

            // 其余步骤生成隐藏建议任务
            for (int i = 1; i < steps.size(); i++) {
                SopStepVO step = steps.get(i);
                String subKey = customer.getId() + ":" + buildTaskType(stage, step.getTitle());
                if (pendingTaskMap.containsKey(subKey)) continue;

                FollowTask hiddenTask = new FollowTask();
                hiddenTask.setCustomerId(customer.getId());
                hiddenTask.setTaskType(buildTaskType(stage, step.getTitle()));
                // 建议任务触发时间比主任务晚 1 天
                hiddenTask.setTriggerTime(computeTriggerTime(now, mainStep.getDueDays()).plusDays(1));
                hiddenTask.setStatus("PENDING");
                hiddenTask.setPriority(step.getPriority());
                hiddenTask.setHidden(1);  // 建议任务
                baseMapper.insert(hiddenTask);
                pendingTaskMap.put(subKey, true);
                suggestedHidden++;
            }
        }

        stats.put("created", created);
        stats.put("skipped", skipped);
        stats.put("suggestedHidden", suggestedHidden);
        return stats;
    }

    /**
     * 优先级排序：HIGH=0, MEDIUM=1, LOW=2
     */
    private int priorityOrder(String p) {
        if (p == null) return 1;
        return switch (p.toUpperCase()) {
            case "HIGH" -> 0;
            case "MEDIUM" -> 1;
            default -> 2;  // LOW 或其他
        };
    }

    /**
     * 从 taskType 解析 stage
     */
    private String parseStageFromTaskType(String taskType) {
        if (taskType == null) return "";
        int idx = taskType.indexOf(':');
        return idx > 0 ? taskType.substring(0, idx) : taskType;
    }

    /**
     * 拼接 taskType：规范化 title 去除多余空格
     */
    private String buildTaskType(String stage, String title) {
        if (title == null) title = "";
        // 规范化：去除所有空白字符（全角/半角空格、制表符等）
        String normalizedTitle = title.replaceAll("[\\s　]+", " ").trim();
        String combined = (stage == null ? "SOP" : stage) + ":" + normalizedTitle;
        if (combined.length() > TASK_TYPE_MAX_LEN) {
            combined = combined.substring(0, TASK_TYPE_MAX_LEN);
        }
        return combined;
    }

    private LocalDateTime computeTriggerTime(LocalDateTime now, Integer dueDays) {
        if (dueDays == null || dueDays <= 0) {
            return now;
        }
        return now.plusDays(dueDays);
    }
}
