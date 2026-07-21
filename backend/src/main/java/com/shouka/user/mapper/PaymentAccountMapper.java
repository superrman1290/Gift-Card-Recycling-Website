package com.shouka.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.user.model.PaymentAccountEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PaymentAccountMapper extends BaseMapper<PaymentAccountEntity> {
    @Select("SELECT * FROM user_payment_account WHERE id = #{accountId}")
    PaymentAccountEntity selectByIdIncludingDeleted(@Param("accountId") Long accountId);
}
