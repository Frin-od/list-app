package com.example.crm.vo;

import java.time.LocalDateTime;

import com.example.crm.entity.Customer;
import com.example.crm.entity.FollowTask;

/**
 * SOP 节点执行预览 — 前端弹窗一次性拿到所有展示信息
 * <p>
 * 关键字段语义：
 * <ul>
 *   <li>{@code stepTitle} + {@code stepDescription} = 给销售看的"指导方针"，SOP 步骤本身</li>
 *   <li>{@code actionHint} = 基于 actionType 动态拼的"销售提示语"（如"请电话联系客户"）</li>
 *   <li>{@code systemMessageTemplate} = 话术库里的"系统话术"，仅 MESSAGE 步骤填值</li>
 *   <li>前端的 textarea 必须默认空，{@code systemMessageTemplate} 只能由用户主动点击"使用系统话术"按钮才填入</li>
 * </ul>
 */
public class SopPreviewVO {

    private FollowTask task;
    private Customer customer;
    private String stage;
    private String stageLabel;
    private String stepTitle;             // 指导方针 (来自 SopStepVO.title)
    private String stepDescription;       // 指导方针详情 (来自 SopStepVO.description)
    private String actionType;            // MESSAGE / CALL / MEETING / MILESTONE
    private String actionTypeLabel;       // 消息 / 电话 / 会议 / 里程碑
    private String priority;
    private String priorityLabel;
    private String systemMessageTemplate; // 系统话术 (仅 MESSAGE 任务填; 其他为 null)
    private String actionHint;            // 给销售看的提示语 (按 actionType 动态生成)
    private String externalUserid;
    private LocalDateTime now;

    public FollowTask getTask() { return task; }
    public void setTask(FollowTask task) { this.task = task; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }
    public String getStageLabel() { return stageLabel; }
    public void setStageLabel(String stageLabel) { this.stageLabel = stageLabel; }
    public String getStepTitle() { return stepTitle; }
    public void setStepTitle(String stepTitle) { this.stepTitle = stepTitle; }
    public String getStepDescription() { return stepDescription; }
    public void setStepDescription(String stepDescription) { this.stepDescription = stepDescription; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getActionTypeLabel() { return actionTypeLabel; }
    public void setActionTypeLabel(String actionTypeLabel) { this.actionTypeLabel = actionTypeLabel; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getPriorityLabel() { return priorityLabel; }
    public void setPriorityLabel(String priorityLabel) { this.priorityLabel = priorityLabel; }
    public String getSystemMessageTemplate() { return systemMessageTemplate; }
    public void setSystemMessageTemplate(String systemMessageTemplate) { this.systemMessageTemplate = systemMessageTemplate; }
    public String getActionHint() { return actionHint; }
    public void setActionHint(String actionHint) { this.actionHint = actionHint; }
    public String getExternalUserid() { return externalUserid; }
    public void setExternalUserid(String externalUserid) { this.externalUserid = externalUserid; }
    public LocalDateTime getNow() { return now; }
    public void setNow(LocalDateTime now) { this.now = now; }
}
