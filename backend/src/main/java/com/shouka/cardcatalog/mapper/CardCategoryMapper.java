package com.shouka.cardcatalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.cardcatalog.model.CardCategoryEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CardCategoryMapper extends BaseMapper<CardCategoryEntity> {
}
