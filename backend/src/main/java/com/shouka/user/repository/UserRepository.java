package com.shouka.user.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.shouka.user.mapper.SysRoleMapper;
import com.shouka.user.mapper.SysUserMapper;
import com.shouka.user.mapper.SysUserRoleMapper;
import com.shouka.user.model.SysRoleEntity;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.model.SysUserRoleEntity;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public UserRepository(
            SysUserMapper userMapper,
            SysRoleMapper roleMapper,
            SysUserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    public Optional<SysUserEntity> findByMobile(String mobile) {
        return Optional.ofNullable(userMapper.selectOne(new LambdaQueryWrapper<SysUserEntity>()
                .eq(SysUserEntity::getMobile, mobile)));
    }

    public Optional<SysUserEntity> findById(Long userId) {
        return Optional.ofNullable(userMapper.selectById(userId));
    }

    public SysUserEntity createUser(String mobile, String nickname, String passwordHash, LocalDateTime now) {
        SysUserEntity user = new SysUserEntity();
        user.setMobile(mobile);
        user.setNickname(nickname);
        user.setPasswordHash(passwordHash);
        user.setStatus("ACTIVE");
        user.setPasswordUpdatedAt(now);
        userMapper.insert(user);
        return user;
    }

    public void assignRole(Long userId, String roleCode) {
        SysRoleEntity role = roleMapper.selectOne(new LambdaQueryWrapper<SysRoleEntity>()
                .eq(SysRoleEntity::getCode, roleCode)
                .eq(SysRoleEntity::getEnabled, 1));
        if (role == null) {
            throw new IllegalStateException("Role does not exist: " + roleCode);
        }
        Long existing = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRoleEntity>()
                .eq(SysUserRoleEntity::getUserId, userId)
                .eq(SysUserRoleEntity::getRoleId, role.getId()));
        if (existing == 0) {
            SysUserRoleEntity relation = new SysUserRoleEntity();
            relation.setUserId(userId);
            relation.setRoleId(role.getId());
            userRoleMapper.insert(relation);
        }
    }

    public Set<String> findRoleCodes(Long userId) {
        return new LinkedHashSet<>(userMapper.selectRoleCodes(userId));
    }

    public void updateLastLogin(Long userId, LocalDateTime now) {
        userMapper.update(null, new LambdaUpdateWrapper<SysUserEntity>()
                .eq(SysUserEntity::getId, userId)
                .set(SysUserEntity::getLastLoginAt, now)
                .set(SysUserEntity::getUpdatedAt, now));
    }
}
