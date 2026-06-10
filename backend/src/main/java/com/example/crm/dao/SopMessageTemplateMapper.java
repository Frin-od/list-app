package com.example.crm.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.SopMessageTemplate;

@Mapper
public interface SopMessageTemplateMapper extends BaseMapper<SopMessageTemplate> {

    @Select("SELECT * FROM sop_message_template " +
            "WHERE stage = #{stage} AND step_title = #{stepTitle} AND enabled = 1 AND deleted = 0 " +
            "LIMIT 1")
    SopMessageTemplate selectByStageAndTitle(@Param("stage") String stage,
                                              @Param("stepTitle") String stepTitle);
}
