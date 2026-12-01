package com.pragma.traceability.infrastructure.configuration;

import jakarta.servlet.http.HttpServletRequest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;

public class InternalTraceabilityAuthorization {

    private static final String HEADER = "X-Service-Token";

    private final byte[] expectedTokenHash;

    public InternalTraceabilityAuthorization(String serviceToken) {

        if (serviceToken == null || serviceToken.isBlank()) {
            throw new IllegalStateException(
                    "Internal traceability credential must be configured"
            );
        }

        this.expectedTokenHash = hash(serviceToken);
    }

    public boolean isAuthorized(HttpServletRequest request) {

        var values = Collections.list(
                request.getHeaders(HEADER)
        );

        if (values.size() != 1) {
            return false;
        }

        String token = values.getFirst();

        if (token.isBlank() || token.contains(",")) {
            return false;
        }

        return MessageDigest.isEqual(
                expectedTokenHash,
                hash(token)
        );
    }

    private static byte[] hash(String value) {

        try {

            return MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 is unavailable",
                    exception
            );
        }
    }
}