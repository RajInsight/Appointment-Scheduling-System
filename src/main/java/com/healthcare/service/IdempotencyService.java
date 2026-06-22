package com.healthcare.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.entity.IdempotencyKey;
import com.healthcare.exception.BusinessException;
import com.healthcare.exception.DuplicateResourceException;
import com.healthcare.repository.IdempotencyKeyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Provides at-most-once semantics for a critical operation keyed by a client
 * {@code Idempotency-Key}. The key is scoped to the user and bound to a hash of
 * the request body: a replay with the same body returns the stored response,
 * while reuse with a different body is rejected (409).
 */
@Service
public class IdempotencyService {

    private final IdempotencyKeyRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyService(IdempotencyKeyRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public <T> T execute(String idempotencyKey, Long userId, Object request,
                         Class<T> responseType, Supplier<T> action) {
        if (!StringUtils.hasText(idempotencyKey)) {
            return action.get();
        }

        String requestHash = sha256(serialize(request));
        Optional<IdempotencyKey> existing = repository.findByRequestKey(idempotencyKey);
        if (existing.isPresent()) {
            IdempotencyKey stored = existing.get();
            if (!stored.getRequestHash().equals(requestHash)) {
                throw new DuplicateResourceException(
                        "Idempotency-Key was already used with a different request body");
            }
            return deserialize(stored.getResponse(), responseType);
        }

        T result = action.get();
        // Flush now so a concurrent duplicate surfaces as a constraint violation (409) rather than a double action.
        repository.saveAndFlush(IdempotencyKey.builder()
                .requestKey(idempotencyKey)
                .userId(userId)
                .requestHash(requestHash)
                .responseStatus(201)
                .response(serialize(result))
                .createdAt(Instant.now())
                .build());
        return result;
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BusinessException("Unable to serialize request/response for idempotency");
        }
    }

    private <T> T deserialize(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new BusinessException("Unable to read stored idempotent response");
        }
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
