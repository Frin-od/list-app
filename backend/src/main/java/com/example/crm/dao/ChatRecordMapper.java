package com.example.crm.dao;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.crm.entity.ChatRecord;

@Mapper
public interface ChatRecordMapper extends BaseMapper<ChatRecord> {

    List<ChatRecord> selectByWechatId(@Param("wechatId") String wechatId);

    int batchInsert(@Param("list") List<ChatRecord> list);

    /**
     * 核验 SOP 节点是否真的执行：在指定时间之后，从该客户的聊天记录里找一条
     * content 包含关键字（messageContent 前缀）的最早消息。
     */
    @Select("SELECT * FROM chat_record " +
            "WHERE customer_id = #{customerId} " +
            "AND create_time >= #{afterTime} " +
            "AND content LIKE CONCAT('%', #{keyword}, '%') " +
            "AND deleted = 0 " +
            "ORDER BY create_time ASC LIMIT 1")
    ChatRecord findFirstMatchingAfter(@Param("customerId") Long customerId,
                                      @Param("afterTime") LocalDateTime afterTime,
                                      @Param("keyword") String keyword);
}
