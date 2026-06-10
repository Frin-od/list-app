package com.example.crm.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.SopExecution;

@Mapper
public interface SopExecutionMapper extends BaseMapper<SopExecution> {

    @Select("SELECT * FROM sop_execution WHERE follow_task_id = #{taskId} ORDER BY executed_at DESC")
    List<SopExecution> selectByFollowTaskId(@Param("taskId") Long taskId);

    @Select("SELECT * FROM sop_execution WHERE status = 'SENT' AND verification_status = 'PENDING' ORDER BY executed_at ASC")
    List<SopExecution> selectUnverified();

    @Update("UPDATE sop_execution SET " +
            "verification_status = #{status}, " +
            "verification_checked_at = #{checkedAt}, " +
            "verification_match_id = #{matchId} " +
            "WHERE id = #{id}")
    int updateVerification(@Param("id") Long id,
                           @Param("status") String status,
                           @Param("checkedAt") java.time.LocalDateTime checkedAt,
                           @Param("matchId") Long matchId);
}
