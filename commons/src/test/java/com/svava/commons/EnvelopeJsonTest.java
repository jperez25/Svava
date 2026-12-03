package com.svava.commons;

import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EnvelopeJsonTest {

    private record Sample(String symbol, long quantity) { }

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final EnvelopeFactory factory = new EnvelopeFactory(
            "market-data",
            Clock.fixed(Instant.parse("2026-01-02T03:04:05Z"), ZoneOffset.UTC),
            () -> UUID.fromString("00000000-0000-0000-0000-000000000001"));

    @Test
    void jsonShapeIsStable() throws Exception {
        EventEnvelope<Sample> envelope = factory.wrap("md.quote", CorrelationId.of("corr-1"), new Sample("ACME", 10));

        JsonNode json = mapper.readTree(mapper.writeValueAsString(envelope));

        assertThat(json.get("eventId").asString()).isEqualTo("00000000-0000-0000-0000-000000000001");
        assertThat(json.get("correlationId").asString()).isEqualTo("corr-1");
        assertThat(json.get("type").asString()).isEqualTo("md.quote");
        assertThat(json.get("source").asString()).isEqualTo("market-data");
        assertThat(json.get("occurredAt").asString()).isEqualTo("2026-01-02T03:04:05Z");
        assertThat(json.get("payload").get("symbol").asString()).isEqualTo("ACME");
        assertThat(json.get("payload").get("quantity").asLong()).isEqualTo(10);
    }

    @Test
    void roundTripKeepsEverything() {
        EventEnvelope<Sample> original = factory.wrap("md.quote", CorrelationId.of("corr-1"), new Sample("ACME", 10));

        String json = mapper.writeValueAsString(original);
        EventEnvelope<Sample> copy = mapper.readValue(json, new TypeReference<EventEnvelope<Sample>>() { });

        assertThat(copy).isEqualTo(original);
    }
}
