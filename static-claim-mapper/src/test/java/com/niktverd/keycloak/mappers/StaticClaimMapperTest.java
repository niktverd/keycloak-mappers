package com.niktverd.keycloak.mappers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.representations.IDToken;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class StaticClaimMapperTest {

    private StaticClaimMapper mapper;

    private IDToken token;
    private ProtocolMapperModel mappingModel;

    @BeforeEach
    void setUp() {
        mapper = new StaticClaimMapper();
        token = new IDToken();
        mappingModel = new ProtocolMapperModel();
        mappingModel.setConfig(new HashMap<>());
    }

    @Test
    void shouldReturnCorrectMetadata() {
        assertEquals("static-claim-mapper", mapper.getId());
        assertEquals("Static Claim Mapper", mapper.getDisplayType());
        assertNotNull(mapper.getHelpText());
        assertFalse(mapper.getConfigProperties().isEmpty());
    }

    @Test
    void shouldAddStringClaim() {
        mappingModel.getConfig().put("claim.name", "environment");
        mappingModel.getConfig().put("claim.value", "production");

        mapper.setClaim(token, mappingModel, null, null, null);

        assertEquals("production", token.getOtherClaims().get("environment"));
    }

    @Test
    void shouldAddIntegerClaim() {
        mappingModel.getConfig().put("claim.name", "api_version");
        mappingModel.getConfig().put("claim.value", "42");
        mappingModel.getConfig().put("claim.type", "int");

        mapper.setClaim(token, mappingModel, null, null, null);

        assertEquals(42, token.getOtherClaims().get("api_version"));
    }

    @Test
    void shouldAddLongClaim() {
        mappingModel.getConfig().put("claim.name", "timestamp");
        mappingModel.getConfig().put("claim.value", "1711324800000");
        mappingModel.getConfig().put("claim.type", "long");

        mapper.setClaim(token, mappingModel, null, null, null);

        assertEquals(1711324800000L, token.getOtherClaims().get("timestamp"));
    }

    @Test
    void shouldAddBooleanClaim() {
        mappingModel.getConfig().put("claim.name", "is_premium");
        mappingModel.getConfig().put("claim.value", "true");
        mappingModel.getConfig().put("claim.type", "boolean");

        mapper.setClaim(token, mappingModel, null, null, null);

        assertEquals(true, token.getOtherClaims().get("is_premium"));
    }

    @Test
    void shouldFallbackToStringOnInvalidNumber() {
        mappingModel.getConfig().put("claim.name", "version");
        mappingModel.getConfig().put("claim.value", "not-a-number");
        mappingModel.getConfig().put("claim.type", "int");

        mapper.setClaim(token, mappingModel, null, null, null);

        assertEquals("not-a-number", token.getOtherClaims().get("version"));
    }

    @Test
    void shouldNotSetClaimWhenNameIsBlank() {
        mappingModel.getConfig().put("claim.name", "  ");
        mappingModel.getConfig().put("claim.value", "value");

        mapper.setClaim(token, mappingModel, null, null, null);

        assertTrue(token.getOtherClaims().isEmpty());
    }

    @Test
    void shouldNotSetClaimWhenValueIsNull() {
        mappingModel.getConfig().put("claim.name", "test");

        mapper.setClaim(token, mappingModel, null, null, null);

        assertNull(token.getOtherClaims().get("test"));
    }

    // Direct utility method tests
    @Test
    void convertValue_defaultType_returnsString() {
        assertEquals("hello", StaticClaimMapper.convertValue("hello", "String"));
    }

    @Test
    void convertValue_unknownType_returnsString() {
        assertEquals("value", StaticClaimMapper.convertValue("value", "unknown"));
    }
}
