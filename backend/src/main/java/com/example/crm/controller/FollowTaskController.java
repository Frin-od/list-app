package com.example.crm.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;
import com.example.crm.common.UserContext;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.FollowTaskMapper;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.Customer;
import com.example.crm.entity.FollowTask;
import com.example.crm.entity.SopExecution;
import com.example.crm.entity.User;
import com.example.crm.exception.BusinessException;
import com.example.crm.service.FollowTaskService;
import com.example.crm.service.SopExecutionService;
import com.example.crm.service.SopMessageTemplateService;
import com.example.crm.service.SopService;
import com.example.crm.vo.SopPreviewVO;
import com.example.crm.vo.SopStepVO;

@RestController
@RequestMapping("/api/v1/follow-task")
public class FollowTaskController {

    private final FollowTaskService followTaskService;
    private final SopExecutionService sopExecutionService;
    private final SopMessageTemplateService sopMessageTemplateService;
    private final SopService sopService;
    private final FollowTaskMapper followTaskMapper;
    private final CustomerMapper customerMapper;
    private final UserMapper userMapper;

    public FollowTaskController(FollowTaskService followTaskService,
                                SopExecutionService sopExecutionService,
                                SopMessageTemplateService sopMessageTemplateService,
                                SopService sopService,
                                FollowTaskMapper followTaskMapper,
                                CustomerMapper customerMapper,
                                UserMapper userMapper) {
        this.followTaskService = followTaskService;
        this.sopExecutionService = sopExecutionService;
        this.sopMessageTemplateService = sopMessageTemplateService;
        this.sopService = sopService;
        this.followTaskMapper = followTaskMapper;
        this.customerMapper = customerMapper;
        this.userMapper = userMapper;
    }

    @PostMapping("/generate")
    public Result<Map<String, Object>> generate(@RequestBody(required = false) Map<String, Object> body) {
        List<Long> customerIds = null;
        if (body != null && body.containsKey("customerIds")) {
            @SuppressWarnings("unchecked")
            List<Long> ids = (List<Long>) body.get("customerIds");
            customerIds = ids;
        }
        Long userId = resolveCurrentUserId();
        boolean isAdmin = UserContext.isAdmin();
        Map<String, Object> result = followTaskService.generateTasks(userId, isAdmin, customerIds);
        return Result.success(result);
    }

    @GetMapping("/list")
    public Result<List<FollowTask>> list(@RequestParam(required = false) String status) {
        Long userId = resolveCurrentUserId();
        boolean isAdmin = UserContext.isAdmin();
        if (status != null && !status.isEmpty()) {
            return Result.success(followTaskService.getTasksByStatus(status, userId, isAdmin));
        }
        return Result.success(followTaskService.getAllTasks(userId, isAdmin));
    }

    /**
     * 查询建议任务
     */
    @GetMapping("/suggested")
    public Result<List<FollowTask>> suggested(@RequestParam Long customerId) {
        Long userId = resolveCurrentUserId();
        boolean isAdmin = UserContext.isAdmin();
        return Result.success(followTaskService.getSuggestedTasks(customerId, userId, isAdmin));
    }

    /**
     * 提升建议任务为主任务
     */
    @PostMapping("/{taskId}/promote")
    public Result<Void> promote(@PathVariable Long taskId) {
        Long userId = resolveCurrentUserId();
        boolean isAdmin = UserContext.isAdmin();
        boolean ok = followTaskService.promoteSuggestedTask(taskId, userId, isAdmin);
        return ok ? Result.success(null) : Result.error("无权操作或任务不存在");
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

    // ============== SOP 节点执行流程 ==============

    /**
     * 拿一条 FollowTask 的执行预览
     * GET /api/v1/follow-task/{taskId}/sop-preview
     * <p>
     * 返回：
     * <ul>
     *   <li>stepTitle + stepDescription = 指导方针（SOP 步骤本身，给销售看）</li>
     *   <li>actionType 决定 UI：MESSAGE 显示话术编辑器，其他只显示备注框</li>
     *   <li>systemMessageTemplate = 话术库里的"系统话术"，仅 MESSAGE 任务有值，**前端不能预填，只能由用户点击"使用系统话术"按钮拉取**</li>
     * </ul>
     */
    @GetMapping("/{taskId}/sop-preview")
    public Result<SopPreviewVO> sopPreview(@PathVariable Long taskId) {
        FollowTask task = followTaskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(404, "任务不存在");

        Customer customer = customerMapper.selectById(task.getCustomerId());
        if (customer == null) throw new BusinessException(404, "客户不存在");

        String[] decoded = decodeTaskType(task.getTaskType());
        String stage = decoded[0];
        String stepTitle = decoded[1];

        // 从 STEP_TEMPLATES 查这个 step 的 actionType / description / priority
        SopStepVO stepTpl = sopService.findStepTemplate(stage, stepTitle);
        String actionType = stepTpl != null ? stepTpl.getActionType() : "MESSAGE";
        String actionTypeLabel = stepTpl != null ? stepTpl.getActionTypeLabel() : "消息";
        String priority = stepTpl != null ? stepTpl.getPriority() : "MEDIUM";
        String priorityLabel = stepTpl != null ? stepTpl.getPriorityLabel() : "中";
        String stepDescription = stepTpl != null ? stepTpl.getDescription() : "";

        // 查话术模板（仅 MESSAGE 步骤有真话术）
        String systemMessageTemplate = null;
        if ("MESSAGE".equalsIgnoreCase(actionType)) {
            var tpl = sopMessageTemplateService.getTemplate(stage, stepTitle);
            if (tpl != null) {
                String raw = tpl.getTemplateContent();
                if (raw != null && !raw.trim().isEmpty()) {
                    String stageLabel = stageLabelOf(stage);
                    systemMessageTemplate = sopMessageTemplateService.fillPlaceholders(raw, customer, stageLabel);
                }
            }
        }

        // 动态 actionHint（按 actionType 给销售看的提示）
        String actionHint = actionHintOf(actionType);

        SopPreviewVO vo = new SopPreviewVO();
        vo.setTask(task);
        vo.setCustomer(customer);
        vo.setStage(stage);
        vo.setStageLabel(stageLabelOf(stage));
        vo.setStepTitle(stepTitle);
        vo.setStepDescription(stepDescription);
        vo.setActionType(actionType);
        vo.setActionTypeLabel(actionTypeLabel);
        vo.setPriority(priority);
        vo.setPriorityLabel(priorityLabel);
        vo.setSystemMessageTemplate(systemMessageTemplate);
        vo.setActionHint(actionHint);
        vo.setExternalUserid(customer.getWechatId());
        vo.setNow(LocalDateTime.now());
        return Result.success(vo);
    }

    /**
     * 调 WeCom 创建群发任务（mock），写 sop_execution，标 FollowTask DONE
     * POST /api/v1/follow-task/{taskId}/send-message
     * body: {"messageContent": "..."}
     * <p>
     * 仅供 MESSAGE 类型 SOP 节点使用
     */
    @PostMapping("/{taskId}/send-message")
    public Result<SopExecution> sendMessage(@PathVariable Long taskId,
                                            @RequestBody Map<String, String> body) {
        String messageContent = body == null ? null : body.get("messageContent");
        Long operatorId = resolveCurrentUserId();
        SopExecution exec = sopExecutionService.executeSopStep(taskId, messageContent, operatorId);
        return Result.success(exec);
    }

    /**
     * 标记非 MESSAGE 类 SOP 节点为已完成（不调 WeCom）
     * POST /api/v1/follow-task/{taskId}/mark-action-done
     * body: {"actionType": "CALL", "note": "已电话沟通，客户对 X 感兴趣"}
     */
    @PostMapping("/{taskId}/mark-action-done")
    public Result<SopExecution> markActionDone(@PathVariable Long taskId,
                                               @RequestBody Map<String, String> body) {
        String actionType = body == null ? null : body.get("actionType");
        String note = body == null ? null : body.get("note");
        Long operatorId = resolveCurrentUserId();
        SopExecution exec = sopExecutionService.markActionDone(taskId, actionType, note, operatorId);
        return Result.success(exec);
    }

    /**
     * 核验一条 SOP 执行记录
     * POST /api/v1/follow-task/execution/{executionId}/verify
     */
    @PostMapping("/execution/{executionId}/verify")
    public Result<Map<String, Object>> verifyExecution(@PathVariable Long executionId) {
        SopExecution exec = sopExecutionService.verifyExecution(executionId);
        Map<String, Object> result = new HashMap<>();
        result.put("id", exec.getId());
        result.put("verificationStatus", exec.getVerificationStatus());
        result.put("matchedChatRecordId", exec.getVerificationMatchId());
        result.put("checkedAt", exec.getVerificationCheckedAt());
        result.put("note", "VERIFIED".equals(exec.getVerificationStatus())
                ? "已匹配到客户回复，可作为 KPI 完成证据"
                : "未找到匹配的聊天记录。请确认客户是否真的回复，或先注入聊天记录再核验。");
        return Result.success(result);
    }

    // ============== 工具 ==============

    private Long resolveCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) return null;
        User user = userMapper.selectByUsername(username);
        return user != null ? user.getId() : null;
    }

    private String[] decodeTaskType(String taskType) {
        if (taskType == null) return new String[]{"UNKNOWN", ""};
        int idx = taskType.indexOf(':');
        if (idx <= 0 || idx >= taskType.length() - 1) {
            return new String[]{"UNKNOWN", taskType};
        }
        return new String[]{taskType.substring(0, idx), taskType.substring(idx + 1)};
    }

    private String stageLabelOf(String stage) {
        if (stage == null) return "";
        switch (stage) {
            case "NEW_CUSTOMER": return "新客户";
            case "ENGAGED": return "熟络客户";
            case "PROSPECT": return "潜在客户";
            case "LOYAL_CUSTOMER": return "老客户";
            case "VIP": return "VIP 客户";
            case "DORMANT": return "沉睡客户";
            default: return stage;
        }
    }

    private String actionHintOf(String actionType) {
        if (actionType == null) return "";
        switch (actionType.toUpperCase()) {
            case "MESSAGE": return "建议向客户发送一条关怀消息（可使用系统话术或自行编辑）";
            case "CALL": return "请通过电话联系客户，记录沟通要点";
            case "MEETING": return "请安排与客户的会议（线上/线下均可），记录会议时间地点";
            case "MILESTONE": return "请确认客户已达成此阶段条件，标记阶段推进";
            default: return "请按 SOP 流程完成此节点";
        }
    }
}
