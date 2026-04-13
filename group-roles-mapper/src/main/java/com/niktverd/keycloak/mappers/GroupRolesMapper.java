package com.niktverd.keycloak.mappers;

import org.keycloak.models.ClientModel;
import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.GroupModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.RoleModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.protocol.oidc.mappers.AbstractOIDCProtocolMapper;
import org.keycloak.protocol.oidc.mappers.OIDCAccessTokenMapper;
import org.keycloak.protocol.oidc.mappers.OIDCAttributeMapperHelper;
import org.keycloak.protocol.oidc.mappers.OIDCIDTokenMapper;
import org.keycloak.protocol.oidc.mappers.UserInfoTokenMapper;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.representations.IDToken;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Maps user groups and each group's role mappings into a nested token claim.
 * <p>
 * Output shape:
 * {
 *   "groupNameOrPath": ["realm-role", "client-id:client-role"]
 * }
 */
public class GroupRolesMapper extends AbstractOIDCProtocolMapper
        implements OIDCAccessTokenMapper, OIDCIDTokenMapper, UserInfoTokenMapper {

    public static final String PROVIDER_ID = "group-roles-mapper";

    private static final String CLAIM_NAME_PROPERTY = "claim.name";
    private static final String DEFAULT_CLAIM_NAME = "group_roles";
    private static final String INCLUDE_FULL_PATH_PROPERTY = "include.full.path";

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = new ArrayList<>();

    static {
        ProviderConfigProperty claimNameProperty = new ProviderConfigProperty();
        claimNameProperty.setName(CLAIM_NAME_PROPERTY);
        claimNameProperty.setLabel("Token Claim Name");
        claimNameProperty.setHelpText("Name of the nested claim to insert into the token. "
                + "Defaults to 'group_roles'.");
        claimNameProperty.setType(ProviderConfigProperty.STRING_TYPE);
        claimNameProperty.setDefaultValue(DEFAULT_CLAIM_NAME);
        CONFIG_PROPERTIES.add(claimNameProperty);

        ProviderConfigProperty includeFullPathProperty = new ProviderConfigProperty();
        includeFullPathProperty.setName(INCLUDE_FULL_PATH_PROPERTY);
        includeFullPathProperty.setLabel("Include Full Group Path");
        includeFullPathProperty.setHelpText("If enabled, uses full group paths (e.g. '/org/team') as keys.");
        includeFullPathProperty.setType(ProviderConfigProperty.BOOLEAN_TYPE);
        includeFullPathProperty.setDefaultValue("false");
        CONFIG_PROPERTIES.add(includeFullPathProperty);

        OIDCAttributeMapperHelper.addIncludeInTokensConfig(CONFIG_PROPERTIES, GroupRolesMapper.class);
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Group Roles Mapper";
    }

    @Override
    public String getDisplayCategory() {
        return TOKEN_MAPPER_CATEGORY;
    }

    @Override
    public String getHelpText() {
        return "Maps each user group to its role mappings in a nested JSON object claim.";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return CONFIG_PROPERTIES;
    }

    @Override
    protected void setClaim(IDToken token, ProtocolMapperModel mappingModel,
                            UserSessionModel userSession, KeycloakSession keycloakSession,
                            ClientSessionContext clientSessionCtx) {

        String claimName = mappingModel.getConfig().getOrDefault(CLAIM_NAME_PROPERTY, DEFAULT_CLAIM_NAME);
        boolean includeFullPath = Boolean.parseBoolean(
                mappingModel.getConfig().getOrDefault(INCLUDE_FULL_PATH_PROPERTY, "false"));

        Map<String, List<String>> groupRoles = new LinkedHashMap<>();

        userSession.getUser().getGroupsStream().forEach(group -> {
            String groupKey = includeFullPath ? buildGroupPath(group) : group.getName();
            List<String> roles = group.getRoleMappingsStream()
                    .flatMap(this::expandRoleMappings)
                    .map(this::formatRoleName)
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());

            groupRoles.merge(groupKey, roles, GroupRolesMapper::mergeRoles);
        });

        token.getOtherClaims().put(claimName, groupRoles);
    }

    private static List<String> mergeRoles(List<String> existingRoles, List<String> newRoles) {
        return Stream.concat(existingRoles.stream(), newRoles.stream())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    private String formatRoleName(RoleModel role) {
        if (role.isClientRole() && role.getContainer() instanceof ClientModel clientModel) {
            return clientModel.getClientId() + ":" + role.getName();
        }
        return role.getName();
    }

    private Stream<RoleModel> expandRoleMappings(RoleModel role) {
        return expandRoleMappings(role, new HashSet<>());
    }

    private Stream<RoleModel> expandRoleMappings(RoleModel role, Set<String> visitedRoles) {
        String roleKey = buildRoleKey(role);
        if (!visitedRoles.add(roleKey)) {
            return Stream.empty();
        }

        Stream<RoleModel> compositeRoles = role.isComposite()
                ? role.getCompositesStream().flatMap(childRole -> expandRoleMappings(childRole, visitedRoles))
                : Stream.empty();

        return Stream.concat(Stream.of(role), compositeRoles);
    }

    private String buildRoleKey(RoleModel role) {
        String roleId = role.getId();
        return roleId != null ? roleId : formatRoleName(role);
    }

    private String buildGroupPath(GroupModel group) {
        StringBuilder path = new StringBuilder();
        buildGroupPathRecursive(group, path);
        return path.toString();
    }

    private void buildGroupPathRecursive(GroupModel group, StringBuilder path) {
        if (group.getParent() != null) {
            buildGroupPathRecursive(group.getParent(), path);
        }
        path.append("/").append(group.getName());
    }
}
