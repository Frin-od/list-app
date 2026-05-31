package com.example.crm.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 行为轨迹注解 — 标注在 Service 方法上，AOP 自动记录到 customer_track 表
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TrackAction {

    /** 行为类型 */
    String actionType();

    /** SpEL 表达式，用于从方法参数中提取 customerId，如 "#customerId" 或 "#args[0]" */
    String customerId() default "#customerId";

    /** SpEL 表达式，用于生成 actionDetail 描述，如 "'批量导入交易数据，共' + #count + '条'" */
    String detail() default "";
}
