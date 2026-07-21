package com.shouka.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.user.model.SysUserEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUserEntity> {

    @Select("""
            SELECT role.code
            FROM sys_role role
            JOIN sys_user_role user_role ON user_role.role_id = role.id
            WHERE user_role.user_id = #{userId}
              AND role.enabled = 1
              AND role.deleted = 0
            ORDER BY role.code
            """)
    List<String> selectRoleCodes(@Param("userId") Long userId);
}
