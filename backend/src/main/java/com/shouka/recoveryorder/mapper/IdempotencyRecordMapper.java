package com.shouka.recoveryorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.recoveryorder.model.IdempotencyRecordEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface IdempotencyRecordMapper extends BaseMapper<IdempotencyRecordEntity> {
}
