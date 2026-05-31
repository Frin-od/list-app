package com.example.crm.config;

import java.time.LocalDateTime;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import com.example.crm.common.TrackAction;
import com.example.crm.common.UserContext;
import com.example.crm.dao.UserMapper;
import com.example.crm.entity.CustomerTrack;
import com.example.crm.entity.User;
import com.example.crm.service.CustomerTrackService;

@Aspect
@Component
public class TrackAspect {

    private static final Logger log = LoggerFactory.getLogger(TrackAspect.class);
    private static final ExpressionParser parser = new SpelExpressionParser();

    private final CustomerTrackService trackService;
    private final UserMapper userMapper;

    public TrackAspect(CustomerTrackService trackService, UserMapper userMapper) {
        this.trackService = trackService;
        this.userMapper = userMapper;
    }

    @Around("@annotation(trackAction)")
    public Object around(ProceedingJoinPoint pjp, TrackAction trackAction) throws Throwable {
        Object result = pjp.proceed();

        try {
            MethodSignature sig = (MethodSignature) pjp.getSignature();
            String[] paramNames = sig.getParameterNames();
            Object[] args = pjp.getArgs();

            EvaluationContext ctx = new StandardEvaluationContext();
            for (int i = 0; i < paramNames.length; i++) {
                ctx.setVariable(paramNames[i], args[i]);
            }

            // 解析 customerId
            Long customerId = null;
            Expression customerExpr = parser.parseExpression(trackAction.customerId());
            Object customerVal = customerExpr.getValue(ctx);
            if (customerVal instanceof Long) {
                customerId = (Long) customerVal;
            } else if (customerVal instanceof Number) {
                customerId = ((Number) customerVal).longValue();
            }

            // 解析 detail
            String detail = "";
            if (!trackAction.detail().isEmpty()) {
                Expression detailExpr = parser.parseExpression(trackAction.detail());
                Object detailVal = detailExpr.getValue(ctx);
                detail = detailVal != null ? detailVal.toString() : "";
            }

            // 获取操作人 ID
            Long operatorId = null;
            String username = UserContext.getCurrentUsername().orElse(null);
            if (username != null) {
                User user = userMapper.selectByUsername(username);
                if (user != null) {
                    operatorId = user.getId();
                }
            }

            // 异步记录（同步写入，后续可改为异步）
            trackService.record(customerId, trackAction.actionType(), detail, operatorId);
        } catch (Exception e) {
            log.error("记录行为轨迹失败", e);
        }

        return result;
    }
}
