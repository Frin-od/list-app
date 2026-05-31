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
}
