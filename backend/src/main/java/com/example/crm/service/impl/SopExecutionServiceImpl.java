package com.example.crm.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.dao.ChatRecordMapper;
import com.example.crm.dao.CustomerMapper;
import com.example.crm.dao.FollowTaskMapper;
import com.example.crm.dao.SopExecutionMapper;
import com.example.crm.entity.ChatRecord;
import com.example.crm.entity.Customer;
import com.example.crm.entity.FollowTask;
import com.example.crm.entity.SopExecution;
import com.example.crm.exception.BusinessException;
import com.example.crm.service.SopExecutionService;
import com.example.crm.service.SopService;
import com.example.crm.service.WeComGroupMessageService;
import com.example.crm.vo.SopStepVO;

@Service
public class SopExecutionServiceImpl
        extends ServiceImpl<SopExecutionMapper, SopExecution>
        implements SopExecutionService {

    private static final Logger log = LoggerFactory.getLogger(SopExecutionServiceImpl.class);

    /** 核验关键字长度（用 messageContent 前 N 字符去 ChatRecord 模糊匹配） */
    private static final int VERIFY_KEYWORD_LEN = 20;
    /** WeCom text.content 上限（按接口规范） */
    private static final int MAX_TEXT_BYTES = 4000;

    private final FollowTaskMapper followTaskMapper;
    private final CustomerMapper customerMapper;
    private final ChatRecordMapper chatRecordMapper;
    private final WeComGroupMessageService weComGroupMessageService;
    private final SopService sopService;

    public SopExecutionServiceImpl(FollowTaskMapper followTaskMapper,
                                   CustomerMapper customerMapper,
                                   ChatRecordMapper chatRecordMapper,
                                   WeComGroupMessageService weComGroupMessageService,
                                   SopService sopService) {
        this.followTaskMapper = followTaskMapper;
        this.customerMapper = customerMapper;
        this.chatRecordMapper = chatRecordMapper;
        this.weComGroupMessageService = weComGroupMessageService;
        this.sopService = sopService;
    }

    // ============== 老接口：模拟优惠券分发（保留） ==============

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> executeCouponDispatch(Long customerId, Long operatorId) {
        List<Map<String, Object>> steps = new ArrayList<>();
        steps.add(step("GENERATE_QR", "生成优惠券二维码", "ok", null));
        sleep(50);
        steps.add(step("SEND_MESSAGE", "发送优惠券消息", "ok", "msgid:mock_coupon_001"));
        sleep(50);
        steps.add(step("UPDATE_TAG", "更新客户标签", "ok", "已打『已发券』标签"));

        Map<String, Object> result = new HashMap<>();
        result.put("steps", steps);
        result.put("totalDuration", 120);
        return result;
    }

    private Map<String, Object> step(String name, String message, String status, String detail) {
        Map<String, Object> m = new HashMap<>();
        m.put("step", name);
        m.put("stepName", name);
        m.put("message", message);
        m.put("status", status);
        m.put("detail", detail);
        return m;
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    // ============== 新流程：执行 SOP 节点 ==============

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SopExecution executeSopStep(Long taskId, String messageContent, Long operatorId) {
        if (taskId == null) throw new BusinessException(400, "taskId 不能为空");
        if (messageContent == null || messageContent.trim().isEmpty()) {
            throw new BusinessException(400, "话术内容不能为空");
        }
        if (messageContent.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_TEXT_BYTES) {
            throw new BusinessException(400, "话术超过 " + MAX_TEXT_BYTES + " 字节限制");
        }

        FollowTask task = followTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(404, "FollowTask 不存在");
        }

        Customer customer = customerMapper.selectById(task.getCustomerId());
        if (customer == null) {
            throw new BusinessException(404, "客户不存在");
        }

        // 解码 taskType "STAGE:title" → 拿到 stage + stepTitle
        String[] decoded = decodeTaskType(task.getTaskType());
        String stage = decoded[0];
        String stepTitle = decoded[1];

        // 校验步骤 actionType：仅 MESSAGE 可走 send-message 端点
        SopStepVO stepTpl = sopService.findStepTemplate(stage, stepTitle);
        if (stepTpl != null && !"MESSAGE".equalsIgnoreCase(stepTpl.getActionType())) {
            throw new BusinessException(400, "该步骤为 " + stepTpl.getActionTypeLabel() + " 类型，请使用 mark-action-done 端点");
        }

        // 校验客户 wechatId
        String externalUserid = customer.getWechatId();
        if (externalUserid == null || externalUserid.trim().isEmpty()) {
            throw new BusinessException(400, "该客户未关联企业微信 external_userid，请先完善客户档案");
        }

        // 调 WeCom（mock）创建群发任务
        Map<String, Object> wcResp = weComGroupMessageService.addMsgTemplate(
                externalUserid, null, messageContent, true);
        Integer errcode = (Integer) wcResp.get("errcode");
        String errmsg = (String) wcResp.get("errmsg");
        String wecomMsgid = (String) wcResp.get("msgid");

        // 写 sop_execution 记录
        SopExecution exec = new SopExecution();
        exec.setFollowTaskId(taskId);
        exec.setCustomerId(customer.getId());
        exec.setStage(stage);
        exec.setStepTitle(stepTitle);
        exec.setActionType("MESSAGE");
        exec.setMessageContent(messageContent);
        exec.setWecomMsgid(wecomMsgid);
        exec.setWecomResponseCode(errcode);
        exec.setWecomResponseMsg(errmsg);
        exec.setStatus(errcode != null && errcode == 0 ? "SENT" : "FAILED");
        exec.setExecutedAt(LocalDateTime.now());
        exec.setExecutedBy(operatorId);
        exec.setVerificationStatus("PENDING");
        save(exec);

        // 标 FollowTask DONE
        task.setStatus("DONE");
        followTaskMapper.updateById(task);

        log.info("SOP 节点执行完成: taskId={}, executionId={}, wecomMsgid={}, errcode={}",
                taskId, exec.getId(), wecomMsgid, errcode);
        return exec;
    }

    // ============== 核验 ==============

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SopExecution verifyExecution(Long executionId) {
        SopExecution exec = baseMapper.selectById(executionId);
        if (exec == null) {
            throw new BusinessException(404, "执行记录不存在");
        }
        if (!"SENT".equals(exec.getStatus())) {
            throw new BusinessException(400, "该执行未成功发送，无法核验");
        }
        if ("VERIFIED".equals(exec.getVerificationStatus()) || "UNVERIFIED".equals(exec.getVerificationStatus())) {
            log.info("execution {} 已核验过，结果={}", executionId, exec.getVerificationStatus());
            return exec;
        }

        // 取 messageContent 前 VERIFY_KEYWORD_LEN 字符作关键字
        String keyword = exec.getMessageContent() == null
                ? ""
                : exec.getMessageContent().substring(
                        0, Math.min(VERIFY_KEYWORD_LEN, exec.getMessageContent().length()));
        if (keyword.trim().isEmpty()) {
            exec.setVerificationStatus("UNVERIFIED");
            exec.setVerificationCheckedAt(LocalDateTime.now());
            baseMapper.updateById(exec);
            return exec;
        }

        // 检索 executed_at 之后该客户的第一条匹配聊天
        ChatRecord match = chatRecordMapper.findFirstMatchingAfter(
                exec.getCustomerId(), exec.getExecutedAt(), keyword);

        LocalDateTime now = LocalDateTime.now();
        if (match != null) {
            baseMapper.updateVerification(exec.getId(), "VERIFIED", now, match.getId());
            exec.setVerificationStatus("VERIFIED");
            exec.setVerificationMatchId(match.getId());
            log.info("SOP 核验通过: executionId={}, matchChatId={}", executionId, match.getId());
        } else {
            baseMapper.updateVerification(exec.getId(), "UNVERIFIED", now, null);
            exec.setVerificationStatus("UNVERIFIED");
            log.info("SOP 核验未通过: executionId={}, keyword={}", executionId, keyword);
        }
        exec.setVerificationCheckedAt(now);
        return exec;
    }

    @Override
    public List<SopExecution> listByFollowTaskId(Long followTaskId) {
        return baseMapper.selectByFollowTaskId(followTaskId);
    }

    // ============== 工具 ==============

    /**
     * 把 "STAGE:title" 解码为 [stage, title]
     * 老格式（无冒号）当作 stage="UNKNOWN", title=原字符串
     */
    private String[] decodeTaskType(String taskType) {
        if (taskType == null) return new String[]{"UNKNOWN", ""};
        int idx = taskType.indexOf(':');
        if (idx <= 0 || idx >= taskType.length() - 1) {
            return new String[]{"UNKNOWN", taskType};
        }
        return new String[]{taskType.substring(0, idx), taskType.substring(idx + 1)};
    }

    // ============== 非 MESSAGE 类型的"标记完成" ==============

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SopExecution markActionDone(Long taskId, String actionType, String note, Long operatorId) {
        if (taskId == null) throw new BusinessException(400, "taskId 不能为空");
        if (actionType == null || actionType.trim().isEmpty()) {
            throw new BusinessException(400, "actionType 不能为空");
        }

        FollowTask task = followTaskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(404, "FollowTask 不存在");

        String[] decoded = decodeTaskType(task.getTaskType());
        String stage = decoded[0];
        String stepTitle = decoded[1];

        // 不调 WeCom，直接写执行记录 + 标 FollowTask DONE
        SopExecution exec = new SopExecution();
        exec.setFollowTaskId(taskId);
        exec.setCustomerId(task.getCustomerId());
        exec.setStage(stage);
        exec.setStepTitle(stepTitle);
        exec.setActionType(actionType.toUpperCase());
        exec.setActionDetail(note);
        exec.setMessageContent(null);
        exec.setWecomMsgid(null);
        exec.setWecomResponseCode(null);
        exec.setWecomResponseMsg(null);
        exec.setStatus("SENT");  // 内部动作"我做了"=SENT
        exec.setExecutedAt(LocalDateTime.now());
        exec.setExecutedBy(operatorId);
        exec.setVerificationStatus("SKIPPED");  // 非 MESSAGE 不做核验
        save(exec);

        task.setStatus("DONE");
        followTaskMapper.updateById(task);

        log.info("非消息 SOP 节点标记完成: taskId={}, actionType={}, executionId={}, note={}",
                taskId, actionType, exec.getId(), note);
        return exec;
    }
}
