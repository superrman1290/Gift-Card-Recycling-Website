package com.shouka.enterprise.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.enterprise.model.ApiRequestLogEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ApiRequestLogMapper extends BaseMapper<ApiRequestLogEntity> { }
