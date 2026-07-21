package com.shouka.auth.config;

import com.shouka.common.config.AppProperties;
import com.shouka.common.util.Masking;
import com.shouka.user.model.SysUserEntity;
import com.shouka.user.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "app.bootstrap-admin", name = "enabled", havingValue = "true")
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminBootstrapRunner.class);
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final ZoneOffset BUSINESS_ZONE_OFFSET = ZoneOffset.ofHours(8);

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AdminBootstrapRunner(
            AppProperties properties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String mobile = properties.bootstrapAdmin().mobile();
        String password = properties.bootstrapAdmin().password();
        if (mobile == null || !MOBILE_PATTERN.matcher(mobile).matches() || password == null || password.length() < 8) {
            throw new IllegalStateException("Bootstrap admin credentials are incomplete");
        }
        SysUserEntity user = userRepository.findByMobile(mobile).orElseGet(() -> userRepository.createUser(
                mobile,
                "平台管理员",
                passwordEncoder.encode(password),
                LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE_OFFSET)));
        userRepository.assignRole(user.getId(), "PLATFORM_ADMIN");
        LOGGER.info("bootstrap_admin_ready mobile={}", Masking.mobile(mobile));
    }
}
