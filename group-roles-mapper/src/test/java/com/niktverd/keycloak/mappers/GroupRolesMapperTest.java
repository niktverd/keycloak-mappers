package com.niktverd.keycloak.mappers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.keycloak.models.ClientModel;
import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.GroupModel;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.RoleModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.representations.IDToken;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupRolesMapperTest {

    private GroupRolesMapper mapper;

    @Mock private UserSessionModel userSession;
    @Mock private ClientSessionContext clientSessionCtx;
    @Mock private UserModel user;
    @Mock private GroupModel group1;
    @Mock private GroupModel group2;

    private IDToken token;
    private ProtocolMapperModel mappingModel;

    @BeforeEach
    void setUp() {
        mapper = new GroupRolesMapper();
        token = new IDToken();
        mappingModel = new ProtocolMapperModel();
        mappingModel.setConfig(new HashMap<>());
        lenient().when(userSession.getUser()).thenReturn(user);
    }

    @Test
    void shouldReturnCorrectMetadata() {
        assertEquals("group-roles-mapper", mapper.getId());
        assertEquals("Group Roles Mapper", mapper.getDisplayType());
        assertNotNull(mapper.getHelpText());
        assertFalse(mapper.getConfigProperties().isEmpty());
    }

    @Test
    void shouldMapGroupsToRolesInDefaultClaim() {
        RoleModel realmRole = mock(RoleModel.class);
        when(realmRole.isClientRole()).thenReturn(false);
        when(realmRole.getName()).thenReturn("admin");

        RoleModel clientRole = mock(RoleModel.class);
        ClientModel client = mock(ClientModel.class);
        when(clientRole.isClientRole()).thenReturn(true);
        when(clientRole.getName()).thenReturn("read");
        when(clientRole.getContainer()).thenReturn(client);
        when(client.getClientId()).thenReturn("my-app");

        when(group1.getName()).thenReturn("engineering");
        when(group1.getRoleMappingsStream()).thenReturn(Stream.of(realmRole, clientRole));

        when(group2.getName()).thenReturn("platform");
        when(group2.getRoleMappingsStream()).thenReturn(Stream.empty());

        when(user.getGroupsStream()).thenReturn(Stream.of(group1, group2));

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        @SuppressWarnings("unchecked")
        Map<String, List<String>> groupRoles = (Map<String, List<String>>) token.getOtherClaims().get("group_roles");

        assertNotNull(groupRoles);
        assertEquals(List.of("admin", "my-app:read"), groupRoles.get("engineering"));
        assertEquals(List.of(), groupRoles.get("platform"));
    }

    @Test
    void shouldIncludeCompositeChildRoles() {
        RoleModel parentRole = mock(RoleModel.class);
        when(parentRole.isClientRole()).thenReturn(false);
        when(parentRole.isComposite()).thenReturn(true);
        when(parentRole.getName()).thenReturn("editor");

        RoleModel childRole = mock(RoleModel.class);
        when(childRole.isClientRole()).thenReturn(false);
        when(childRole.isComposite()).thenReturn(false);
        when(childRole.getName()).thenReturn("viewer");

        when(parentRole.getCompositesStream()).thenReturn(Stream.of(childRole));

        when(group1.getName()).thenReturn("content-team");
        when(group1.getRoleMappingsStream()).thenReturn(Stream.of(parentRole));
        when(user.getGroupsStream()).thenReturn(Stream.of(group1));

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        @SuppressWarnings("unchecked")
        Map<String, List<String>> groupRoles = (Map<String, List<String>>) token.getOtherClaims().get("group_roles");

        assertNotNull(groupRoles);
        assertEquals(List.of("editor", "viewer"), groupRoles.get("content-team"));
    }

    @Test
    void shouldUseCustomClaimName() {
        mappingModel.getConfig().put("claim.name", "groups_with_roles");
        when(group1.getName()).thenReturn("admins");
        when(group1.getRoleMappingsStream()).thenReturn(Stream.empty());
        when(user.getGroupsStream()).thenReturn(Stream.of(group1));

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        assertNotNull(token.getOtherClaims().get("groups_with_roles"));
        assertNull(token.getOtherClaims().get("group_roles"));
    }

    @Test
    void shouldHandleNoGroups() {
        when(user.getGroupsStream()).thenReturn(Stream.empty());

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        @SuppressWarnings("unchecked")
        Map<String, List<String>> groupRoles = (Map<String, List<String>>) token.getOtherClaims().get("group_roles");
        assertNotNull(groupRoles);
        assertTrue(groupRoles.isEmpty());
    }

    @Test
    void shouldIncludeFullPathWhenEnabled() {
        mappingModel.getConfig().put("include.full.path", "true");

        RoleModel role = mock(RoleModel.class);
        when(role.isClientRole()).thenReturn(false);
        when(role.getName()).thenReturn("viewer");

        GroupModel parentGroup = mock(GroupModel.class);
        when(parentGroup.getName()).thenReturn("org");
        when(parentGroup.getParent()).thenReturn(null);

        when(group1.getName()).thenReturn("team-a");
        when(group1.getParent()).thenReturn(parentGroup);
        when(group1.getRoleMappingsStream()).thenReturn(Stream.of(role));
        when(user.getGroupsStream()).thenReturn(Stream.of(group1));

        mapper.setClaim(token, mappingModel, userSession, null, clientSessionCtx);

        @SuppressWarnings("unchecked")
        Map<String, List<String>> groupRoles = (Map<String, List<String>>) token.getOtherClaims().get("group_roles");
        assertEquals(List.of("viewer"), groupRoles.get("/org/team-a"));
    }
}
