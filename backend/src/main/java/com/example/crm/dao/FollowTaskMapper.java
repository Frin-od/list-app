package com.example.crm.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.FollowTask;

public interface FollowTaskMapper extends BaseMapper<FollowTask> {

    @Select("SELECT ft.*, c.name AS customer_name, c.phone AS customer_phone, " +
            "c.last_contact_time AS customer_last_contact_time, " +
            "c.intimacy_score AS customer_intimacy_score " +
            "FROM follow_task ft LEFT JOIN customer c ON ft.customer_id = c.id " +
            "WHERE ft.status = #{status} AND ft.deleted = 0 " +
            "ORDER BY ft.trigger_time DESC")
    List<FollowTask> selectByStatusWithCustomer(@Param("status") String status);

    @Select("SELECT ft.*, c.name AS customer_name, c.phone AS customer_phone, " +
            "c.last_contact_time AS customer_last_contact_time, " +
            "c.intimacy_score AS customer_intimacy_score " +
            "FROM follow_task ft LEFT JOIN customer c ON ft.customer_id = c.id " +
            "WHERE ft.deleted = 0 " +
            "ORDER BY ft.trigger_time DESC")
    List<FollowTask> selectAllWithCustomer();

    @Select("SELECT ft.*, c.name AS customer_name, c.phone AS customer_phone, " +
            "c.last_contact_time AS customer_last_contact_time, " +
            "c.intimacy_score AS customer_intimacy_score " +
            "FROM follow_task ft LEFT JOIN customer c ON ft.customer_id = c.id " +
            "WHERE ft.id = #{id} AND ft.deleted = 0")
    FollowTask selectByIdWithCustomer(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM follow_task " +
            "WHERE customer_id = #{customerId} AND task_type = #{taskType} " +
            "AND status IN ('PENDING', 'OVERDUE') AND deleted = 0")
    int countPendingByCustomerAndType(@Param("customerId") Long customerId,
                                      @Param("taskType") String taskType);

    // ========== V2.4 数据隔离查询 ==========

    /**
     * 按状态查询任务（带用户隔离）
     * admin: ownerUserId=-1 时返回全量
     * 普通用户: 仅返回该用户客户的 hidden=0 任务
     */
    @Select("SELECT ft.*, c.name AS customer_name, c.phone AS customer_phone, " +
            "c.last_contact_time AS customer_last_contact_time, " +
            "c.intimacy_score AS customer_intimacy_score " +
            "FROM follow_task ft LEFT JOIN customer c ON ft.customer_id = c.id " +
            "WHERE ft.status = #{status} AND ft.deleted = 0 AND ft.hidden = 0 " +
            "AND (#{ownerUserId} = -1 OR c.create_by = #{ownerUserId}) " +
            "ORDER BY ft.trigger_time DESC")
    List<FollowTask> selectByStatusWithOwner(@Param("status") String status,
                                             @Param("ownerUserId") Long ownerUserId);

    /**
     * 查询全部任务（带用户隔离）
     * admin: ownerUserId=-1 时返回全量
     * 普通用户: 仅返回该用户客户的 hidden=0 任务
     */
    @Select("SELECT ft.*, c.name AS customer_name, c.phone AS customer_phone, " +
            "c.last_contact_time AS customer_last_contact_time, " +
            "c.intimacy_score AS customer_intimacy_score " +
            "FROM follow_task ft LEFT JOIN customer c ON ft.customer_id = c.id " +
            "WHERE ft.deleted = 0 AND ft.hidden = 0 " +
            "AND (#{ownerUserId} = -1 OR c.create_by = #{ownerUserId}) " +
            "ORDER BY ft.trigger_time DESC")
    List<FollowTask> selectAllWithOwner(@Param("ownerUserId") Long ownerUserId);

    /**
     * 查询建议任务（hidden=1，带用户隔离）
     */
    @Select("SELECT ft.*, c.name AS customer_name, c.phone AS customer_phone " +
            "FROM follow_task ft LEFT JOIN customer c ON ft.customer_id = c.id " +
            "WHERE ft.customer_id = #{customerId} AND ft.deleted = 0 AND ft.hidden = 1 " +
            "AND (#{ownerUserId} = -1 OR c.create_by = #{ownerUserId}) " +
            "ORDER BY ft.priority DESC, ft.trigger_time ASC")
    List<FollowTask> selectSuggestedByCustomer(@Param("customerId") Long customerId,
                                               @Param("ownerUserId") Long ownerUserId);
}
