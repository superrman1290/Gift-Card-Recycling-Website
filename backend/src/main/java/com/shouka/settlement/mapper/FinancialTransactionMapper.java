package com.shouka.settlement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.settlement.model.FinancialTransactionEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FinancialTransactionMapper extends BaseMapper<FinancialTransactionEntity> {
}
