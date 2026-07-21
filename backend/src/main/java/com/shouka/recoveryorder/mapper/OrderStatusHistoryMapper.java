package com.shouka.recoveryorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.recoveryorder.model.OrderStatusHistoryEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderStatusHistoryMapper extends BaseMapper<OrderStatusHistoryEntity> {
}
