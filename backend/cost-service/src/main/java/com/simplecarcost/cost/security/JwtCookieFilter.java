package com.simplecarcost.cost.security;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/// Authenticates a request from the sign-in cookie.
///
/// Spring's `oauth2ResourceServer()` is not used on purpose: it turns CSRF protection off for any request
/// that carries a token, which is only safe when the token is in a header. A browser sends cookies by itself.
class JwtCookieFilter extends OncePerRequestFilter {
    private final JwtDecoder decoder;

    JwtCookieFilter(JwtDecoder decoder) {
        this.decoder = decoder;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var cookie = WebUtils.getCookie(request, SessionCookie.NAME);
        if (cookie != null) {
            try {
                var context = SecurityContextHolder.createEmptyContext();
                // The authorities argument matters: without it the token does not count as authenticated.
                context.setAuthentication(new JwtAuthenticationToken(decoder.decode(cookie.getValue()), List.of()));
                SecurityContextHolder.setContext(context);
            } catch (JwtException _) {
                // Expired or invalid: carry on signed out, so public pages and login still work.
            }
        }
        chain.doFilter(request, response);
    }
}
