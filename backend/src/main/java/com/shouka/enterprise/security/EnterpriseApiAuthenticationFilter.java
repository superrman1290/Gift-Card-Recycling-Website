package com.shouka.enterprise.security;

import com.shouka.common.exception.BusinessException;
import com.shouka.common.exception.ErrorCode;
import com.shouka.common.security.SecurityErrorWriter;
import com.shouka.enterprise.service.ApiRequestLogService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class EnterpriseApiAuthenticationFilter extends OncePerRequestFilter {
    private static final String PREFIX = "/api/v1/open/enterprise/";
    private final EnterpriseApiAuthenticationService authenticationService;
    private final ApiRequestLogService logService;
    private final SecurityErrorWriter errorWriter;

    public EnterpriseApiAuthenticationFilter(
            EnterpriseApiAuthenticationService authenticationService,
            ApiRequestLogService logService, SecurityErrorWriter errorWriter) {
        this.authenticationService = authenticationService;
        this.logService = logService;
        this.errorWriter = errorWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        long started = System.nanoTime();
        String appKey = request.getHeader("X-App-Key");
        EnterpriseApiPrincipal principal = null;
        String result = "SUCCESS";
        CachedBodyHttpServletRequest wrapped = new CachedBodyHttpServletRequest(request);
        try {
            if (wrapped.body().length > 2_000_000) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "请求体不能超过 2MB");
            }
            principal = authenticationService.authenticate(
                    appKey, request.getHeader("X-Timestamp"), request.getHeader("X-Nonce"),
                    request.getHeader("X-Signature"), request.getMethod(), request.getRequestURI(),
                    request.getRemoteAddr(), wrapped.body());
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_ENTERPRISE_API")));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(wrapped, response);
        } catch (BusinessException exception) {
            result = exception.getErrorCode().name();
            SecurityContextHolder.clearContext();
            errorWriter.write(response, exception.getErrorCode());
        } finally {
            long durationMs = (System.nanoTime() - started) / 1_000_000;
            logService.record(principal, appKey, request.getMethod(), request.getRequestURI(),
                    request.getRemoteAddr(), response.getStatus(), result, durationMs);
        }
    }
}
