package com.shouka.settlement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.settlement.model.SettlementOrderEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SettlementOrderMapper extends BaseMapper<SettlementOrderEntity> {
    @Select("SELECT * FROM settlement_order WHERE id = #{settlementId} FOR UPDATE")
    SettlementOrderEntity selectByIdForUpdate(@Param("settlementId") Long settlementId);
}
