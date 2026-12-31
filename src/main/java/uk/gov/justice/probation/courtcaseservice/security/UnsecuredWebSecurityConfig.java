package uk.gov.justice.probation.courtcaseservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Local-only security config that permits all requests without authentication.
 * Only active when the "unsecured" Spring profile is enabled (e.g. "local,unsecured"),
 * which is never set in any deployed environment (see helm_deploy/values-*.yaml).
 *
 * Explicit @Order(HIGHEST_PRECEDENCE) is required: the shared hmpps-kotlin-spring-boot-starter
 * library always registers its own JWT-requiring SecurityFilterChain
 * (HmppsResourceServerConfiguration#hmppsSecurityFilterChain) regardless of profile, since its
 * @ConditionalOnMissingFilterBean guard checks for a servlet Filter bean, not a SecurityFilterChain
 * bean. Without an explicit order, Spring Security may pick that chain over this one.
 */
@Configuration
@Profile("unsecured")
public class UnsecuredWebSecurityConfig {

    @SuppressWarnings("removal")
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf().disable()
                .sessionManagement()
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()
                    .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}
