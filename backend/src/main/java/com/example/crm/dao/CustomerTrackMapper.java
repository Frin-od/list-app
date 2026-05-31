package com.example.crm.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.CustomerTrack;

public interface CustomerTrackMapper extends BaseMapper<CustomerTrack> {

    @Select("SELECT * FROM customer_track WHERE customer_id = #{customerId} ORDER BY create_time DESC")
    List<CustomerTrack> selectByCustomerId(@Param("customerId") Long customerId);
}
