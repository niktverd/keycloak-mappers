package com.niktverd.keycloak.mappers;

import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.models.GroupModel;
import org.keycloak.protocol.oidc.mappers.*;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.representations.IDToken;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Maps user group memberships into a token claim as a JSON array.
 * <p>
 * Useful for conveying organization/team membership information to downstream
 * services without requiring additional API calls to Keycloak.
 */
public class OrganizationMembershipMapper extends AbstractOIDCProtocolMapper
        implements OIDCAccessTokenMapper, OIDCIDTokenMapper, UserInfoTokenMapper {

    public static final String PROVIDER_ID = "organization-membership-mapper";

    private static final String CLAIM_NAME_PROPERTY = "claim.name";
    private static final String DEFAULT_CLAIM_NAME = "organizations";
    private static final String INCLUDE_FULL_PATH_PROPERTY = "include.full.path";

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = new ArrayList<>();

    static {
        ProviderConfigProperty claimNameProperty = new ProviderConfigProperty();
        claimNameProperty.setName(CLAIM_NAME_PROPERTY);
        claimNameProperty.setLabel("Token Claim Name");
        claimNameProperty.setHelpText("Name of the claim to insert into the token. "
                + "Defaults to 'organizations'.");
        claimNameProperty.setType(ProviderConfigProperty.STRING_TYPE);
        claimNameProperty.setDefaultValue(DEFAULT_CLAIM_NAME);
        CONFIG_PROPERTIES.add(claimNameProperty);

        ProviderConfigProperty includeFullPathProperty = new ProviderConfigProperty();
        includeFullPathProperty.setName(INCLUDE_FULL_PATH_PROPERTY);
        includeFullPathProperty.setLabel("Include Full Group Path");
        includeFullPathProperty.setHelpText("If enabled, the full group path (e.g. '/org/team') is used "
                + "instead of just the group name.");
        includeFullPathProperty.setType(ProviderConfigProperty.BOOLEAN_TYPE);
        includeFullPathProperty.setDefaultValue("false");
        CONFIG_PROPERTIES.add(includeFullPathProperty);

        OIDCAttributeMapperHelper.addIncludeInTokensConfig(CONFIG_PROPERTIES, OrganizationMembershipMapper.class);
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Organization Membership Mapper";
    }

    @Override
    public String getDisplayCategory() {
        return TOKEN_MAPPER_CATEGORY;
    }

    @Override
    public String getHelpText() {
        return "Maps user group memberships into a token claim as a JSON array of organization/group names.";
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

        List<String> groups = userSession.getUser().getGroupsStream()
                .map(group -> includeFullPath ? buildGroupPath(group) : group.getName())
                .collect(Collectors.toList());

        token.getOtherClaims().put(claimName, groups);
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
