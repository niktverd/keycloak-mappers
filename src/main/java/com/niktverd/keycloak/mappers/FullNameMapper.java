package com.niktverd.keycloak.mappers;

import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.protocol.oidc.mappers.*;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.representations.IDToken;

import java.util.ArrayList;
import java.util.List;

/**
 * Combines user's first and last name attributes into a single "full_name" claim.
 * <p>
 * The separator between first and last name is configurable (default: space).
 */
public class FullNameMapper extends AbstractOIDCProtocolMapper
        implements OIDCAccessTokenMapper, OIDCIDTokenMapper, UserInfoTokenMapper {

    public static final String PROVIDER_ID = "custom-full-name-mapper";

    private static final String CLAIM_NAME_PROPERTY = "claim.name";
    private static final String DEFAULT_CLAIM_NAME = "full_name";
    private static final String SEPARATOR_PROPERTY = "name.separator";
    private static final String DEFAULT_SEPARATOR = " ";

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = new ArrayList<>();

    static {
        ProviderConfigProperty claimNameProperty = new ProviderConfigProperty();
        claimNameProperty.setName(CLAIM_NAME_PROPERTY);
        claimNameProperty.setLabel("Token Claim Name");
        claimNameProperty.setHelpText("Name of the claim to insert into the token. Defaults to 'full_name'.");
        claimNameProperty.setType(ProviderConfigProperty.STRING_TYPE);
        claimNameProperty.setDefaultValue(DEFAULT_CLAIM_NAME);
        CONFIG_PROPERTIES.add(claimNameProperty);

        ProviderConfigProperty separatorProperty = new ProviderConfigProperty();
        separatorProperty.setName(SEPARATOR_PROPERTY);
        separatorProperty.setLabel("Name Separator");
        separatorProperty.setHelpText("Character(s) used to separate first and last name. Defaults to a space.");
        separatorProperty.setType(ProviderConfigProperty.STRING_TYPE);
        separatorProperty.setDefaultValue(DEFAULT_SEPARATOR);
        CONFIG_PROPERTIES.add(separatorProperty);

        OIDCAttributeMapperHelper.addIncludeInTokensConfig(CONFIG_PROPERTIES, FullNameMapper.class);
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Custom Full Name Mapper";
    }

    @Override
    public String getDisplayCategory() {
        return TOKEN_MAPPER_CATEGORY;
    }

    @Override
    public String getHelpText() {
        return "Combines user's first and last name into a single token claim with a configurable separator.";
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
        String separator = mappingModel.getConfig().getOrDefault(SEPARATOR_PROPERTY, DEFAULT_SEPARATOR);

        UserModel user = userSession.getUser();
        String firstName = user.getFirstName();
        String lastName = user.getLastName();

        String fullName = buildFullName(firstName, lastName, separator);

        if (fullName != null) {
            token.getOtherClaims().put(claimName, fullName);
        }
    }

    /**
     * Builds the full name string, handling null/empty components gracefully.
     */
    static String buildFullName(String firstName, String lastName, String separator) {
        boolean hasFirst = firstName != null && !firstName.isBlank();
        boolean hasLast = lastName != null && !lastName.isBlank();

        if (hasFirst && hasLast) {
            return firstName.trim() + separator + lastName.trim();
        } else if (hasFirst) {
            return firstName.trim();
        } else if (hasLast) {
            return lastName.trim();
        }
        return null;
    }
}
