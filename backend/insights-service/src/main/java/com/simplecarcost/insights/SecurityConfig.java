package com.simplecarcost.insights;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/// Accepts the sign-in cookie issued by cost-service, checked with that service's public key.
/// This service is read-only, so it keeps Spring's default CSRF protection and never needs a token.
@Configuration
class SecurityConfig {
    private static final String COOKIE = "scc_token";
    private static final String ISSUER = "simple-car-cost";

    @Bean
    JwtDecoder jwtDecoder(@Value("${app.jwt-jwks-url}") String jwksUrl) {
        var decoder = NimbusJwtDecoder.withJwkSetUri(jwksUrl).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, JwtDecoder decoder) throws Exception {
        return http
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(c -> c.disable())
                .httpBasic(c -> c.disable())
                .logout(c -> c.disable())
                .requestCache(c -> c.disable())
                .addFilterBefore(new JwtCookieFilter(decoder), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint((_, response, _) -> {
                    response.setStatus(401);
                    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                    response.getWriter().write("""
                            {"type":"about:blank","title":"Unauthorized","status":401,"detail":"Sign in to continue"}""");
                }))
                .build();
    }

    private static class JwtCookieFilter extends OncePerRequestFilter {
        private final JwtDecoder decoder;

        JwtCookieFilter(JwtDecoder decoder) {
            this.decoder = decoder;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            var cookie = WebUtils.getCookie(request, COOKIE);
            if (cookie != null) {
                try {
                    var context = SecurityContextHolder.createEmptyContext();
                    // The authorities argument matters: without it the token does not count as authenticated.
                    context.setAuthentication(new JwtAuthenticationToken(decoder.decode(cookie.getValue()), List.of()));
                    SecurityContextHolder.setContext(context);
                } catch (BadJwtException _) {
                    // Expired or invalid: the request continues signed out.
                } catch (JwtException ex) {
                    logger.warn("Could not check a sign-in cookie. Is cost-service reachable? " + ex.getMessage());
                }
            }
            chain.doFilter(request, response);
        }
    }
}
