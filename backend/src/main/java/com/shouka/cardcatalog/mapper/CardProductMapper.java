package com.shouka.cardcatalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.cardcatalog.model.CardProductEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CardProductMapper extends BaseMapper<CardProductEntity> {
}
