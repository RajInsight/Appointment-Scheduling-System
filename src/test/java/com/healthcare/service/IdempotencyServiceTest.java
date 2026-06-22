package com.healthcare.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.healthcare.entity.IdempotencyKey;
import com.healthcare.exception.DuplicateResourceException;
import com.healthcare.repository.IdempotencyKeyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class IdempotencyServiceTest {

    @Mock private IdempotencyKeyRepository repository;
    private IdempotencyService service;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    record SampleRequest(Long id, String note) {
    }

    record SampleResponse(Long id, String value) {
    }

    @BeforeEach
    void setUp() {
        service = new IdempotencyService(repository, objectMapper);
    }

    @Test
    void execute_runsActionWhenKeyBlank() {
        AtomicInteger calls = new AtomicInteger();
        SampleResponse result = service.execute("", 1L, new SampleRequest(1L, "a"), SampleResponse.class,
                () -> {
                    calls.incrementAndGet();
                    return new SampleResponse(9L, "ok");
                });
        assertThat(result.value()).isEqualTo("ok");
        assertThat(calls.get()).isEqualTo(1);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void execute_storesResponseForNewKey() {
        when(repository.findByRequestKey("k1")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        SampleResponse result = service.execute("k1", 1L, new SampleRequest(1L, "a"), SampleResponse.class,
                () -> new SampleResponse(9L, "ok"));

        assertThat(result.value()).isEqualTo("ok");
        verify(repository).saveAndFlush(any(IdempotencyKey.class));
    }

    @Test
    void execute_replaysStoredResponseForSameKeyAndBody() throws Exception {
        SampleRequest request = new SampleRequest(1L, "a");
        String hash = sha256(objectMapper.writeValueAsString(request));
        IdempotencyKey stored = IdempotencyKey.builder()
                .requestKey("k1").requestHash(hash)
                .response(objectMapper.writeValueAsString(new SampleResponse(42L, "stored")))
                .build();
        when(repository.findByRequestKey("k1")).thenReturn(Optional.of(stored));

        AtomicInteger calls = new AtomicInteger();
        SampleResponse result = service.execute("k1", 1L, request, SampleResponse.class,
                () -> {
                    calls.incrementAndGet();
                    return new SampleResponse(9L, "fresh");
                });

        assertThat(result.id()).isEqualTo(42L);
        assertThat(result.value()).isEqualTo("stored");
        assertThat(calls.get()).isZero();
    }

    @Test
    void execute_throwsWhenSameKeyDifferentBody() {
        IdempotencyKey stored = IdempotencyKey.builder()
                .requestKey("k1").requestHash("different-hash").response("{}").build();
        when(repository.findByRequestKey("k1")).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> service.execute("k1", 1L, new SampleRequest(1L, "a"), SampleResponse.class,
                () -> new SampleResponse(9L, "fresh")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    private String sha256(String input) throws Exception {
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        return java.util.HexFormat.of().formatHex(digest.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
}
