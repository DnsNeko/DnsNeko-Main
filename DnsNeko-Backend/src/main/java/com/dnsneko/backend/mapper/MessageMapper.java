package com.dnsneko.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dnsneko.backend.entity.Message;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 站内消息Mapper接口
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {

    @Insert("""
            <script>
            INSERT INTO message (
                id, title, content, type, tags, target_type, send_email, publish_time, created_at, updated_at
            ) VALUES
            <foreach collection='items' item='item' separator=','>
                (
                    #{item.id}, #{item.title}, #{item.content}, #{item.type}, #{item.tags}, #{item.targetType}, #{item.sendEmail}, #{item.publishTime}, #{item.createdAt}, #{item.updatedAt}
                )
            </foreach>
            </script>
            """)
    int insertBatch(@Param("items") List<Message> items);
}
