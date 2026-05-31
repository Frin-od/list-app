package com.example.crm.controller;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.crm.common.Result;

/**
 * 用户行为埋点接口
 */
@RestController
@RequestMapping("/api/v1/behavior")
public class BehaviorController {

    private static final Logger log = LoggerFactory.getLogger(BehaviorController.class);

    /**
     * 记录用户行为
     */
    @PostMapping("/log")
    public Result<String> logBehavior(@RequestBody Map<String, Object> data) {
        log.info("用户行为埋点: {}", data);
        return Result.success("ok");
    }
}
