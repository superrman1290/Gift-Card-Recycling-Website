package com.shouka.recoveryorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.recoveryorder.model.RiskReviewEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RiskReviewMapper extends BaseMapper<RiskReviewEntity> {
    @Select("SELECT * FROM risk_review WHERE id = #{reviewId} FOR UPDATE")
    RiskReviewEntity selectByIdForUpdate(@Param("reviewId") Long reviewId);
}
