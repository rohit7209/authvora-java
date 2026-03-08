package com.authvora.sdk.filter;

import com.authvora.sdk.model.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Base64;
import java.util.Map;

/**
 * Servlet filter that validates JWT tokens from the Authorization header.
 * Decodes claims and attaches user info as request attributes.
 *
 * <pre>{@code
 * // In Spring Boot:
 * @Bean
 * public FilterRegistrationBean<AuthvoraFilter> authvoraFilter() {
 *     FilterRegistrationBean<AuthvoraFilter> bean = new FilterRegistrationBean<>();
 *     bean.setFilter(new AuthvoraFilter());
 *     bean.addUrlPatterns("/api/*");
 *     return bean;
 * }
 * }</pre>
 */
public class AuthvoraFilter implements Filter {

    public static final String ATTR_USER = "authvora.user";
    public static final String ATTR_TOKEN = "authvora.token";
    public static final String ATTR_TENANT_ID = "authvora.tenantId";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeError(response, 401, "TOKEN_MISSING", "Authorization header required");
            return;
        }

        String token = authHeader.substring(7);
        try {
            Map<String, Object> claims = decodeJwtPayload(token);

            if (claims == null || !claims.containsKey("sub") || !claims.containsKey("tid")) {
                writeError(response, 401, "TOKEN_INVALID", "Invalid token claims");
                return;
            }

            if (claims.containsKey("exp")) {
                long exp = ((Number) claims.get("exp")).longValue();
                if (exp < System.currentTimeMillis() / 1000) {
                    writeError(response, 401, "TOKEN_EXPIRED", "Access token expired");
                    return;
                }
            }

            User user = new User();
            user.setId(String.valueOf(claims.get("sub")));
            user.setEmail(claims.getOrDefault("email", "").toString());
            user.setName(claims.containsKey("name") ? claims.get("name").toString() : null);
            user.setEmailVerified(Boolean.TRUE.equals(claims.get("email_verified")));

            request.setAttribute(ATTR_USER, user);
            request.setAttribute(ATTR_TOKEN, token);
            request.setAttribute(ATTR_TENANT_ID, String.valueOf(claims.get("tid")));

            chain.doFilter(request, response);
        } catch (Exception e) {
            writeError(response, 401, "TOKEN_INVALID", "Invalid access token");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> decodeJwtPayload(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) return null;
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            return MAPPER.readValue(decoded, Map.class);
        } catch (Exception e) {
            return null;
        }
    }

    private void writeError(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        String json = String.format(
                "{\"error\":{\"code\":\"%s\",\"message\":\"%s\",\"status\":%d}}",
                code, message, status
        );
        response.getWriter().write(json);
    }
}
