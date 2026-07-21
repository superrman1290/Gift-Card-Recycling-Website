package com.shouka.settlement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.settlement.model.PaymentRequestEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PaymentRequestMapper extends BaseMapper<PaymentRequestEntity> {
    @Select("SELECT * FROM payment_request WHERE id = #{paymentRequestId} FOR UPDATE")
    PaymentRequestEntity selectByIdForUpdate(@Param("paymentRequestId") Long paymentRequestId);
}
