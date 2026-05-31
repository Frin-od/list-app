package com.example.crm.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.crm.dao.CustomerTrackMapper;
import com.example.crm.entity.CustomerTrack;
import com.example.crm.service.CustomerTrackService;

@Service
public class CustomerTrackServiceImpl extends ServiceImpl<CustomerTrackMapper, CustomerTrack>
        implements CustomerTrackService {

    private static final Logger log = LoggerFactory.getLogger(CustomerTrackServiceImpl.class);

    @Override
    public List<CustomerTrack> getByCustomerId(Long customerId) {
        return baseMapper.selectByCustomerId(customerId);
    }

    @Override
    public void record(Long customerId, String actionType, String actionDetail, Long operatorId) {
        CustomerTrack track = new CustomerTrack();
        track.setCustomerId(customerId);
        track.setActionType(actionType);
        track.setActionDetail(actionDetail);
        track.setOperatorId(operatorId);
        track.setCreateTime(LocalDateTime.now());
        save(track);
        log.info("记录行为轨迹: customer={}, type={}, detail={}", customerId, actionType, actionDetail);
    }
}
