package com.niktverd.keycloak.mappers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.Mockito.lenient;
import org.keycloak.models.*;
import org.keycloak.representations.IDToken;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FullNameMapperTest {

    private FullNameMapper mapper;

    @Mock private UserSessionModel userSession;
    @Mock private ClientSessionContext clientSessionCtx;
    @Mock private UserModel user;

    private IDToken token;
    private ProtocolMapperModel mappingModel;

    @BeforeEach
    void setUp() {
        mapper = new FullNameMapper();
        token = new IDToken();
        mappingModel = new ProtocolMapperModel();
        mappingModel.setConfig(new HashMap<>());
        lenient().when(userSession.getUser()).thenReturn(user);
    }

    @Test
    void shouldReturnCorrectMetadata() {
        assertEquals("custom-full-name-mapper", mapper.getId());
        assertEquals("Custom Full Name Mapper", mapper.getDisplayType());
        assertNotNull(mapper.getHelpText());
        assertFalse(mapper.getConfigProperties().isEmpty());
    }

    @Test
    void shouldCombineFirstAndLastName() {
        when(user.getFirstName()).thenReturn("John");
        when(user.getLastName()).thenReturn("Doe");

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertEquals("John Doe", token.getOtherClaims().get("full_name"));
    }

    @Test
    void shouldUseCustomSeparator() {
        mappingModel.getConfig().put("name.separator", ", ");
        when(user.getFirstName()).thenReturn("John");
        when(user.getLastName()).thenReturn("Doe");

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertEquals("John, Doe", token.getOtherClaims().get("full_name"));
    }

    @Test
    void shouldUseCustomClaimName() {
        mappingModel.getConfig().put("claim.name", "display_name");
        when(user.getFirstName()).thenReturn("John");
        when(user.getLastName()).thenReturn("Doe");

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertEquals("John Doe", token.getOtherClaims().get("display_name"));
        assertNull(token.getOtherClaims().get("full_name"));
    }

    @Test
    void shouldHandleOnlyFirstName() {
        when(user.getFirstName()).thenReturn("John");
        when(user.getLastName()).thenReturn(null);

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertEquals("John", token.getOtherClaims().get("full_name"));
    }

    @Test
    void shouldHandleOnlyLastName() {
        when(user.getFirstName()).thenReturn(null);
        when(user.getLastName()).thenReturn("Doe");

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertEquals("Doe", token.getOtherClaims().get("full_name"));
    }

    @Test
    void shouldNotSetClaimWhenBothNamesNull() {
        when(user.getFirstName()).thenReturn(null);
        when(user.getLastName()).thenReturn(null);

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertNull(token.getOtherClaims().get("full_name"));
    }

    @Test
    void shouldTrimWhitespace() {
        when(user.getFirstName()).thenReturn("  John  ");
        when(user.getLastName()).thenReturn("  Doe  ");

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertEquals("John Doe", token.getOtherClaims().get("full_name"));
    }

    // Direct utility method tests
    @Test
    void buildFullName_bothEmpty_returnsNull() {
        assertNull(FullNameMapper.buildFullName("", "", " "));
    }

    @Test
    void buildFullName_blankStrings_returnsNull() {
        assertNull(FullNameMapper.buildFullName("   ", "   ", " "));
    }
}
