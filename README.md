# authvora-java

Official Java SDK for [Authvora](https://github.com/rohit7209/authvora) — authentication, token management, and servlet filter for Java applications.

## Requirements

- Java 11+
- Jackson Databind (included as dependency)
- Jakarta Servlet API 6.0+ (optional, for the auth filter)

## Install

### Maven

```xml
<dependency>
    <groupId>com.authvora</groupId>
    <artifactId>authvora-java</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Gradle

```groovy
implementation 'com.authvora:authvora-java:1.0.0'
```

## Quick Start

```java
import com.authvora.sdk.*;
import com.authvora.sdk.model.*;

Authvora authvora = new Authvora(
    AuthvoraConfig.builder("your-tenant-id").build()
);
```

For self-hosted deployments:

```java
Authvora authvora = new Authvora(
    AuthvoraConfig.builder("your-tenant-id")
        .baseUrl("https://auth.mycompany.com")
        .build()
);
```

## Register

```java
AuthResponse response = authvora.auth().register("alice@example.com", "securepassword123", "Alice Smith");
System.out.println(response.getUser().getId());
System.out.println(response.getAccessToken());
```

## Login

```java
LoginResult result = authvora.auth().login("alice@example.com", "securepassword123");

if (result.isMfaRequired()) {
    String mfaToken = result.getMfaRequiredResponse().getMfaToken();
    // Prompt user for MFA code, then:
    AuthResponse session = authvora.auth().verifyMFA(mfaToken, "123456");
} else {
    AuthResponse session = result.getAuthResponse();
    System.out.println(session.getAccessToken());
}
```

## Google OAuth

```java
AuthResponse session = authvora.auth().loginWithGoogle("google-auth-code", "https://yourapp.com/callback");
```

## Token Refresh

```java
TokenPair tokens = authvora.auth().refreshToken("your-refresh-token");
System.out.println(tokens.getAccessToken());
```

## Logout

```java
authvora.auth().logout("your-refresh-token");
```

## Get Current User

```java
User user = authvora.auth().getUser();
System.out.println(user.getEmail());
```

## Get User by ID

```java
User user = authvora.auth().getUserById("user-uuid");
```

## Get JWKS

```java
String jwks = authvora.auth().getJWKS();
```

## Servlet Filter (Spring Boot / Jakarta EE)

Protect routes by validating JWT tokens automatically:

### Spring Boot

```java
import com.authvora.sdk.filter.AuthvoraFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SecurityConfig {

    @Bean
    public FilterRegistrationBean<AuthvoraFilter> authvoraFilter() {
        FilterRegistrationBean<AuthvoraFilter> bean = new FilterRegistrationBean<>();
        bean.setFilter(new AuthvoraFilter());
        bean.addUrlPatterns("/api/*");
        bean.setOrder(1);
        return bean;
    }
}
```

### Accessing user info in controllers

```java
import com.authvora.sdk.filter.AuthvoraFilter;
import com.authvora.sdk.model.User;

@RestController
public class ProfileController {

    @GetMapping("/api/profile")
    public Map<String, Object> profile(HttpServletRequest request) {
        User user = (User) request.getAttribute(AuthvoraFilter.ATTR_USER);
        String tenantId = (String) request.getAttribute(AuthvoraFilter.ATTR_TENANT_ID);

        return Map.of(
            "id", user.getId(),
            "email", user.getEmail(),
            "tenantId", tenantId
        );
    }
}
```

The filter:
- Extracts the `Bearer` token from the `Authorization` header
- Decodes and validates JWT claims (`sub`, `tid`, `exp`)
- Rejects expired or malformed tokens with a `401` JSON response
- Sets request attributes: `authvora.user`, `authvora.token`, `authvora.tenantId`

## Configuration

| Option | Required | Default | Description |
|--------|----------|---------|-------------|
| `tenantId` | Yes | — | Your tenant UUID |
| `baseUrl` | No | `https://api.authvora.com` | Override for self-hosted deployments |
| `apiKey` | No | — | API key sent as `X-API-Key` header |

## Error Handling

All methods throw `AuthvoraException` on failure:

```java
try {
    authvora.auth().login("a@b.com", "wrong");
} catch (AuthvoraException e) {
    System.out.println(e.getCode());    // "INVALID_CREDENTIALS"
    System.out.println(e.getMessage()); // "Invalid email or password"
    System.out.println(e.getStatus());  // 401
}
```

| Error Code | Status | Meaning |
|-----------|--------|---------|
| `INVALID_CREDENTIALS` | 401 | Wrong email or password |
| `TOKEN_EXPIRED` | 401 | Access token expired |
| `TOKEN_INVALID` | 401 | Malformed or tampered token |
| `TOKEN_REQUIRED` | 401 | Missing authentication |
| `EMAIL_EXISTS` | 409 | Email already registered |
| `RATE_LIMITED` | 429 | Too many requests |
| `NETWORK_ERROR` | 0 | Could not reach the server |

## License

MIT
