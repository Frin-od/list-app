package com.example.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.Customer;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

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
}