package com.shouka.auth.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shouka.auth.mapper.RefreshTokenMapper;
import com.shouka.auth.model.RefreshTokenEntity;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class RefreshTokenRepository {

    private final RefreshTokenMapper mapper;

    public RefreshTokenRepository(RefreshTokenMapper mapper) {
        this.mapper = mapper;
    }

    public void save(Long userId, String tokenHash, LocalDateTime expiresAt) {
        RefreshTokenEntity entity = new RefreshTokenEntity();
        entity.setUserId(userId);
        entity.setTokenHash(tokenHash);
        entity.setExpiresAt(expiresAt);
        mapper.insert(entity);
    }

    public Optional<RefreshTokenEntity> findByHash(String tokenHash) {
        return Optional.ofNullable(mapper.selectOne(new LambdaQueryWrapper<RefreshTokenEntity>()
                .eq(RefreshTokenEntity::getTokenHash, tokenHash)));
    }

    public boolean rotate(String tokenHash, String replacementHash, LocalDateTime revokedAt) {
        return mapper.revokeIfActive(tokenHash, revokedAt, replacementHash) == 1;
    }

    public void revokeForUser(String tokenHash, Long userId, LocalDateTime revokedAt) {
        mapper.revokeForUser(tokenHash, userId, revokedAt);
    }
}
