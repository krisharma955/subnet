package com.k955.subnet.security;

import com.k955.subnet.exception.ClerkAuthException;
import com.k955.subnet.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ClerkTokenVerifier {

    private final NimbusJwtDecoder jwtDecoder;

    public ClerkTokenVerifier(
            @Value("${clerk.issuer:}") String issuer,
            @Value("${clerk.jwks-url:}") String jwksUrl,
            @Value("${clerk.authorized-party:}") String authorizedParty,
            @Value("${clerk.http.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${clerk.http.read-timeout-ms:3000}") int readTimeoutMs
    ) {
        this.jwtDecoder = isBlank(issuer) || isBlank(jwksUrl) || isBlank(authorizedParty)
                ? null
                : buildDecoder(issuer, jwksUrl, authorizedParty, connectTimeoutMs, readTimeoutMs);
    }

    public String verify(String clerkToken) {
        if (isBlank(clerkToken)) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Missing Clerk session token."
            );
        }

        if (jwtDecoder == null) {
            throw new ClerkAuthException(
                    HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.CLERK_UPSTREAM_ERROR, "Clerk authentication is not configured."
            );
        }

        Jwt jwt;
        try {
            jwt = jwtDecoder.decode(clerkToken);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Invalid Clerk session token."
            );
        }

        String subject = jwt.getSubject();
        if (isBlank(subject)) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Invalid Clerk session token."
            );
        }

        return subject;
    }

    private static NimbusJwtDecoder buildDecoder(
            String issuer,
            String jwksUrl,
            String authorizedParty,
            int connectTimeoutMs,
            int readTimeoutMs
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwksUrl)
                .restOperations(new RestTemplate(requestFactory))
                .build();

        OAuth2TokenValidator<Jwt> authorizedPartyValidator = jwt -> {
            String azp = jwt.getClaimAsString("azp");
            if (isBlank(azp) || !azp.equals(authorizedParty)) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                        "invalid_token", "Invalid or missing authorized party", null
                ));
            }
            return OAuth2TokenValidatorResult.success();
        };

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                authorizedPartyValidator
        ));

        return decoder;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

}
