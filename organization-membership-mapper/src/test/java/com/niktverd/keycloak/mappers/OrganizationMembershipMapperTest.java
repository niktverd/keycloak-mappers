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
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationMembershipMapperTest {

    private OrganizationMembershipMapper mapper;

    @Mock private UserSessionModel userSession;
    @Mock private ClientSessionContext clientSessionCtx;
    @Mock private UserModel user;
    @Mock private GroupModel group1;
    @Mock private GroupModel group2;

    private IDToken token;
    private ProtocolMapperModel mappingModel;

    @BeforeEach
    void setUp() {
        mapper = new OrganizationMembershipMapper();
        token = new IDToken();
        mappingModel = new ProtocolMapperModel();
        mappingModel.setConfig(new HashMap<>());
        lenient().when(userSession.getUser()).thenReturn(user);
    }

    @Test
    void shouldReturnCorrectMetadata() {
        assertEquals("organization-membership-mapper", mapper.getId());
        assertEquals("Organization Membership Mapper", mapper.getDisplayType());
        assertNotNull(mapper.getHelpText());
        assertFalse(mapper.getConfigProperties().isEmpty());
    }

    @Test
    void shouldMapGroupNamesToDefaultClaim() {
        when(group1.getName()).thenReturn("engineering");
        when(group2.getName()).thenReturn("platform");
        when(user.getGroupsStream()).thenReturn(Stream.of(group1, group2));

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        @SuppressWarnings("unchecked")
        List<String> organizations = (List<String>) token.getOtherClaims().get("organizations");
        assertNotNull(organizations);
        assertEquals(2, organizations.size());
        assertTrue(organizations.contains("engineering"));
        assertTrue(organizations.contains("platform"));
    }

    @Test
    void shouldUseCustomClaimName() {
        mappingModel.getConfig().put("claim.name", "groups");
        when(group1.getName()).thenReturn("admins");
        when(user.getGroupsStream()).thenReturn(Stream.of(group1));

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertNotNull(token.getOtherClaims().get("groups"));
        assertNull(token.getOtherClaims().get("organizations"));
    }

    @Test
    void shouldHandleNoGroups() {
        when(user.getGroupsStream()).thenReturn(Stream.empty());

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        @SuppressWarnings("unchecked")
        List<String> organizations = (List<String>) token.getOtherClaims().get("organizations");
        assertNotNull(organizations);
        assertTrue(organizations.isEmpty());
    }

    @Test
    void shouldIncludeFullPathWhenEnabled() {
        mappingModel.getConfig().put("include.full.path", "true");

        when(group1.getName()).thenReturn("team-a");
        GroupModel parentGroup = mock(GroupModel.class);
        when(parentGroup.getName()).thenReturn("org");
        when(parentGroup.getParent()).thenReturn(null);
        when(group1.getParent()).thenReturn(parentGroup);
        when(user.getGroupsStream()).thenReturn(Stream.of(group1));

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        @SuppressWarnings("unchecked")
        List<String> organizations = (List<String>) token.getOtherClaims().get("organizations");
        assertEquals(1, organizations.size());
        assertEquals("/org/team-a", organizations.get(0));
    }
}
