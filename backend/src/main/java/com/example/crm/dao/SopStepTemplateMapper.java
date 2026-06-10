package com.example.crm.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.SopStepTemplate;

/**
 * SOP 步骤模板 Mapper
 */
@Mapper
public interface SopStepTemplateMapper extends BaseMapper<SopStepTemplate> {

    /**
     * 查询指定阶段的步骤模板列表（按步骤序号升序）
     *
     * @param stage 阶段代码
     * @return 步骤模板列表
     */
    @Select("SELECT * FROM sop_step_template " +
            "WHERE stage = #{stage} AND enabled = 1 AND deleted = 0 " +
            "ORDER BY step_order ASC")
    List<SopStepTemplate> selectByStageOrderAsc(@Param("stage") String stage);

    /**
     * 根据阶段和步骤标题查询单个模板
     *
     * @param stage 阶段代码
     * @param title 步骤标题
     * @return 步骤模板
     */
    @Select("SELECT * FROM sop_step_template " +
            "WHERE stage = #{stage} AND title = #{title} AND enabled = 1 AND deleted = 0 " +
            "LIMIT 1")
    SopStepTemplate selectByStageAndTitle(@Param("stage") String stage, @Param("title") String title);
}
