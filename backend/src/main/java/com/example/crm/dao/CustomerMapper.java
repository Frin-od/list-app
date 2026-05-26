package com.example.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.Customer;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface CustomerMapper extends BaseMapper<Customer> {

    @Select("SELECT c.* FROM customer c " +
            "INNER JOIN customer_tag ct ON c.id = ct.customer_id " +
            "WHERE ct.tag_id = #{tagId} AND c.deleted = 0")
    List<Customer> selectByTagId(@Param("tagId") Long tagId);

    @Select("<script>" +
            "SELECT * FROM customer WHERE deleted = 0 " +
            "<if test='keyword != null and keyword.trim() != \"\"'>" +
            "AND (name LIKE CONCAT('%', #{keyword}, '%') " +
            "OR email LIKE CONCAT('%', #{keyword}, '%') " +
            "OR phone LIKE CONCAT('%', #{keyword}, '%') " +
            "OR wechat_id LIKE CONCAT('%', #{keyword}, '%'))" +
            "</if>" +
            "</script>")
    List<Customer> searchByKeyword(@Param("keyword") String keyword);

    @Select("<script>" +
            "SELECT * FROM customer WHERE deleted = 0 AND create_by = #{createBy} " +
            "<if test='keyword != null and keyword.trim() != \"\"'>" +
            "AND (name LIKE CONCAT('%', #{keyword}, '%') " +
            "OR email LIKE CONCAT('%', #{keyword}, '%') " +
            "OR phone LIKE CONCAT('%', #{keyword}, '%') " +
            "OR wechat_id LIKE CONCAT('%', #{keyword}, '%'))" +
            "</if>" +
            "</script>")
    List<Customer> searchByKeywordAndCreateBy(@Param("keyword") String keyword, @Param("createBy") Long createBy);

    /** 合并查询：客户总数 + 本月新增（一次 SQL 替代两次 selectCount） */
    @Select("<script>" +
            "SELECT COUNT(*) AS total, " +
            "COALESCE(SUM(CASE WHEN create_time >= #{startOfMonth} THEN 1 ELSE 0 END), 0) AS monthNew " +
            "FROM customer WHERE deleted = 0 " +
            "<if test='userId != null'>AND create_by = #{userId}</if>" +
            "</script>")
    Map<String, Object> countStats(@Param("userId") Long userId, @Param("startOfMonth") LocalDateTime startOfMonth);

    /** 一条 SQL 统计 VIP 客户数：JOIN 三表 + 按 owner 过滤 */
    @Select("<script>" +
            "SELECT COUNT(DISTINCT ct.customer_id) FROM customer_tag ct " +
            "INNER JOIN tag t ON ct.tag_id = t.id " +
            "INNER JOIN customer c ON ct.customer_id = c.id " +
            "WHERE t.name LIKE CONCAT('%', 'VIP', '%') AND t.deleted = 0 " +
            "AND c.deleted = 0 " +
            "<if test='userId != null'>AND c.create_by = #{userId}</if>" +
            "</script>")
    long countVipCustomers(@Param("userId") Long userId);
}