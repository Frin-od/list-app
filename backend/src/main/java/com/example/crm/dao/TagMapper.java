package com.example.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.Tag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {

    @Select("SELECT t.* FROM tag t " +
            "INNER JOIN customer_tag ct ON t.id = ct.tag_id " +
            "WHERE ct.customer_id = #{customerId} AND t.deleted = 0")
    List<Tag> selectByCustomerId(@Param("customerId") Long customerId);

    /**
     * 查询当前用户可见标签：
     * 公共标签 (owner_id IS NULL) + 自己的私有标签 (owner_id = userId)
     * 管理员传 null → 查全部
     */
    @Select("<script>" +
            "SELECT * FROM tag WHERE deleted = 0 " +
            "<if test='userId != null'>" +
            "AND (owner_id IS NULL OR owner_id = #{userId}) " +
            "</if>" +
            "ORDER BY create_time DESC" +
            "</script>")
    List<Tag> selectVisible(@Param("userId") Long userId);
}
