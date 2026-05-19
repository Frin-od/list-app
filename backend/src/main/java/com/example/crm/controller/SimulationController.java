package com.example.crm.controller;

import com.example.crm.common.Result;
import com.example.crm.service.CustomerService;
import com.example.crm.service.SimulationService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/simulate")
public class SimulationController {

    private final SimulationService simulationService;
    private final CustomerService customerService;

    public SimulationController(SimulationService simulationService,
                                CustomerService customerService) {
        this.simulationService = simulationService;
        this.customerService = customerService;
    }

    @PostMapping("/send")
    public Result<Map<String, Object>> simulate(@RequestParam Long customerId,
                                                 @RequestParam String message) {
        if (customerService.getById(customerId) == null) {
            return Result.error("客户不存在");
        }
        return Result.success(simulationService.simulateSend(customerId, message));
    }
}
