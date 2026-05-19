package com.example.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.CustomerTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CustomerTagMapper extends BaseMapper<CustomerTag> {

    int deleteByCustomerId(@Param("customerId") Long customerId);

    int batchInsert(@Param("list") List<CustomerTag> list);

    /**
     * INSERT IGNORE 批量插入，自动跳过因唯一键冲突而重复的记录
     */
    int insertIgnoreBatch(@Param("list") List<CustomerTag> list);

    List<Long> selectTagIdsByCustomerId(@Param("customerId") Long customerId);
}
