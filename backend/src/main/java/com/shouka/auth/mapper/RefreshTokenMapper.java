package com.shouka.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shouka.auth.model.RefreshTokenEntity;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface RefreshTokenMapper extends BaseMapper<RefreshTokenEntity> {

    @Update("""
            UPDATE auth_refresh_token
            SET revoked_at = #{revokedAt}, replaced_by_token_hash = #{replacementHash}
            WHERE token_hash = #{tokenHash} AND revoked_at IS NULL
            """)
    int revokeIfActive(
            @Param("tokenHash") String tokenHash,
            @Param("revokedAt") LocalDateTime revokedAt,
            @Param("replacementHash") String replacementHash);

    @Update("""
            UPDATE auth_refresh_token
            SET revoked_at = #{revokedAt}
            WHERE token_hash = #{tokenHash} AND user_id = #{userId} AND revoked_at IS NULL
            """)
    int revokeForUser(
            @Param("tokenHash") String tokenHash,
            @Param("userId") Long userId,
            @Param("revokedAt") LocalDateTime revokedAt);
}
