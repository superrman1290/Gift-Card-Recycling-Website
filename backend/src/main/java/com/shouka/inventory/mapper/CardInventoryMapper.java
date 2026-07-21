package com.shouka.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.inventory.model.CardInventoryEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CardInventoryMapper extends BaseMapper<CardInventoryEntity> {
    @Select("SELECT * FROM card_inventory WHERE id = #{inventoryId} FOR UPDATE")
    CardInventoryEntity selectByIdForUpdate(@Param("inventoryId") Long inventoryId);
}
