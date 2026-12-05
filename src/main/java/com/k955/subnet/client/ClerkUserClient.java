package com.k955.subnet.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.k955.subnet.exception.ClerkAuthException;
import com.k955.subnet.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Locale;

@Component
public class ClerkUserClient {

    private final RestClient restClient;
    private final String secretKey;

    public ClerkUserClient(
            @Value("${clerk.secret-key:}") String secretKey,
            @Value("${clerk.api-base-url:https://api.clerk.com}") String baseUrl,
            @Value("${clerk.http.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${clerk.http.read-timeout-ms:5000}") int readTimeoutMs
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.secretKey = secretKey;
    }

    public ClerkUser fetchUser(String userId) {
        if (secretKey == null || secretKey.isBlank()) {
            throw new ClerkAuthException(
                    HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.CLERK_UPSTREAM_ERROR, "Clerk authentication is not configured."
            );
        }

        ClerkUserResponse response;
        try {
            response = restClient.get()
                    .uri("/v1/users/{userId}", userId)
                    .header("Authorization", "Bearer " + secretKey)
                    .retrieve()
                    .body(ClerkUserResponse.class);
        } catch (RestClientResponseException exception) {
            throw mapResponseException(exception);
        } catch (ResourceAccessException exception) {
            throw new ClerkAuthException(
                    HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.CLERK_UPSTREAM_ERROR, "Clerk is currently unreachable."
            );
        }

        if (response == null || isBlank(response.id()) || isBlank(response.primaryEmailAddressId())) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Incomplete Clerk user profile."
            );
        }

        EmailAddress primaryEmail = findPrimaryEmail(response);
        if (primaryEmail == null || isBlank(primaryEmail.emailAddress())) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Primary email is missing."
            );
        }

        Verification verification = primaryEmail.verification();
        if (verification == null || !"verified".equalsIgnoreCase(verification.status())) {
            throw new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Primary email is not verified."
            );
        }

        String email = primaryEmail.emailAddress().trim().toLowerCase(Locale.ROOT);

        return new ClerkUser(response.id(), deriveName(response, email), email);
    }

    private EmailAddress findPrimaryEmail(ClerkUserResponse response) {
        List<EmailAddress> addresses = response.emailAddresses();
        if (addresses == null) {
            return null;
        }

        for (EmailAddress address : addresses) {
            if (address != null && response.primaryEmailAddressId().equals(address.id())) {
                return address;
            }
        }

        return null;
    }

    private String deriveName(ClerkUserResponse response, String email) {
        String firstName = trimToNull(response.firstName());
        String lastName = trimToNull(response.lastName());

        String combined = trimToNull(String.join(" ",
                firstName == null ? "" : firstName,
                lastName == null ? "" : lastName));
        if (combined != null) {
            return combined;
        }

        String fullName = trimToNull(response.fullName());
        if (fullName != null) {
            return fullName;
        }

        String username = trimToNull(response.username());
        if (username != null) {
            return username;
        }

        int separator = email.indexOf('@');
        String localPart = separator > 0 ? email.substring(0, separator) : email;
        return isBlank(localPart) ? "Subnet User" : localPart;
    }

    private ClerkAuthException mapResponseException(RestClientResponseException exception) {
        int status = exception.getStatusCode().value();

        if (status == 401 || status == 403) {
            return new ClerkAuthException(
                    HttpStatus.BAD_GATEWAY, ErrorCode.CLERK_UPSTREAM_ERROR, "Clerk rejected backend credentials."
            );
        }
        if (status == 404) {
            return new ClerkAuthException(
                    HttpStatus.UNAUTHORIZED, ErrorCode.CLERK_AUTH_FAILED, "Clerk user not found."
            );
        }
        if (status == 429) {
            return new ClerkAuthException(
                    HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.CLERK_UPSTREAM_ERROR, "Clerk rate limit reached."
            );
        }

        return new ClerkAuthException(
                HttpStatus.BAD_GATEWAY, ErrorCode.CLERK_UPSTREAM_ERROR, "Clerk request failed."
        );
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record ClerkUser(String id, String name, String email) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ClerkUserResponse(
            @JsonProperty("id") String id,
            @JsonProperty("first_name") String firstName,
            @JsonProperty("last_name") String lastName,
            @JsonProperty("full_name") String fullName,
            @JsonProperty("username") String username,
            @JsonProperty("primary_email_address_id") String primaryEmailAddressId,
            @JsonProperty("email_addresses") List<EmailAddress> emailAddresses
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmailAddress(
            @JsonProperty("id") String id,
            @JsonProperty("email_address") String emailAddress,
            @JsonProperty("verification") Verification verification
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Verification(@JsonProperty("status") String status) {
    }

}
