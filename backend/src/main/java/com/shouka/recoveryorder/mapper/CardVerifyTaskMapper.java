package com.shouka.recoveryorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.recoveryorder.model.CardVerifyTaskEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CardVerifyTaskMapper extends BaseMapper<CardVerifyTaskEntity> {
    @Select("SELECT * FROM card_verify_task WHERE message_id = #{messageId} FOR UPDATE")
    CardVerifyTaskEntity selectByMessageIdForUpdate(@Param("messageId") String messageId);
}
