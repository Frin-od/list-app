package com.example.crm.service;

import java.util.List;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.crm.entity.CustomerTrack;

public interface CustomerTrackService extends IService<CustomerTrack> {

    List<CustomerTrack> getByCustomerId(Long customerId);

    void record(Long customerId, String actionType, String actionDetail, Long operatorId);
}
