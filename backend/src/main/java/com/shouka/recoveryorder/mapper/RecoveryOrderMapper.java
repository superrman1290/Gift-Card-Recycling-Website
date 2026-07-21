package com.shouka.recoveryorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.recoveryorder.model.RecoveryOrderEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RecoveryOrderMapper extends BaseMapper<RecoveryOrderEntity> {
    @Select("SELECT * FROM recovery_order WHERE id = #{orderId} AND deleted = 0 FOR UPDATE")
    RecoveryOrderEntity selectByIdForUpdate(@Param("orderId") Long orderId);
}
