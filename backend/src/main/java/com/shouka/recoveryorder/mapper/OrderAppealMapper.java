package com.shouka.recoveryorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.recoveryorder.model.OrderAppealEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderAppealMapper extends BaseMapper<OrderAppealEntity> {
    @Select("SELECT * FROM order_appeal WHERE id = #{appealId} FOR UPDATE")
    OrderAppealEntity selectByIdForUpdate(@Param("appealId") Long appealId);
}
