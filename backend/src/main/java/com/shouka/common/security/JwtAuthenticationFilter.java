package com.shouka.common.security;

import com.shouka.auth.service.AuthStateStore;
import com.shouka.auth.service.JwtTokenService;
import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenService tokenService;
    private final AuthStateStore authStateStore;
    private final UserRepository userRepository;
    private final SecurityErrorWriter errorWriter;

    public JwtAuthenticationFilter(
            JwtTokenService tokenService,
            AuthStateStore authStateStore,
            UserRepository userRepository,
            SecurityErrorWriter errorWriter) {
        this.tokenService = tokenService;
        this.authStateStore = authStateStore;
        this.userRepository = userRepository;
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            JwtTokenService.ParsedAccessToken token = tokenService.parse(
                    authorization.substring(BEARER_PREFIX.length()).trim());
            if (authStateStore.isAccessTokenBlacklisted(token.tokenId())) {
                throw new BusinessException(ErrorCode.TOKEN_INVALID);
            }
            SysUserEntity user = userRepository.findById(token.userId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.TOKEN_INVALID));
            if (!"ACTIVE".equals(user.getStatus())) {
                throw new BusinessException(ErrorCode.USER_DISABLED);
            }
            Set<String> roles = userRepository.findRoleCodes(user.getId());
            AuthenticatedUser principal = new AuthenticatedUser(
                    user.getId(), user.getMobile(), roles, token.tokenId(), token.expiresAt());
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (BusinessException exception) {
            SecurityContextHolder.clearContext();
            errorWriter.write(response, exception.getErrorCode());
        }
    }
}
