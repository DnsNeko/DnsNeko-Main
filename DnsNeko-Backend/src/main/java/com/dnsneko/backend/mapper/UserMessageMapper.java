package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.UserMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户消息关联Mapper接口
 */
@Mapper
public interface UserMessageMapper extends BaseMapper<UserMessage> {

    @Insert("""
            <script>
            INSERT INTO user_message (
                id, user_id, message_id, is_read, read_time, created_at
            ) VALUES
            <foreach collection='items' item='item' separator=','>
                (
                    #{item.id}, #{item.userId}, #{item.messageId}, #{item.isRead}, #{item.readTime}, #{item.createdAt}
                )
            </foreach>
            </script>
            """)
    int insertBatch(@Param("items") List<UserMessage> items);
}
