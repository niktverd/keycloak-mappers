package com.niktverd.keycloak.mappers;

import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.protocol.oidc.mappers.*;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.representations.IDToken;

import java.util.ArrayList;
import java.util.List;

/**
 * Adds a configurable static value as a token claim.
 * <p>
 * Useful for injecting environment identifiers, API versions, tenant tags,
 * or any constant metadata into tokens without requiring user attributes.
 */
public class StaticClaimMapper extends AbstractOIDCProtocolMapper
        implements OIDCAccessTokenMapper, OIDCIDTokenMapper, UserInfoTokenMapper {

    public static final String PROVIDER_ID = "static-claim-mapper";

    private static final String CLAIM_NAME_PROPERTY = "claim.name";
    private static final String CLAIM_VALUE_PROPERTY = "claim.value";
    private static final String CLAIM_TYPE_PROPERTY = "claim.type";

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = new ArrayList<>();

    static {
        ProviderConfigProperty claimNameProperty = new ProviderConfigProperty();
        claimNameProperty.setName(CLAIM_NAME_PROPERTY);
        claimNameProperty.setLabel("Token Claim Name");
        claimNameProperty.setHelpText("Name of the claim to insert into the token.");
        claimNameProperty.setType(ProviderConfigProperty.STRING_TYPE);
        CONFIG_PROPERTIES.add(claimNameProperty);

        ProviderConfigProperty claimValueProperty = new ProviderConfigProperty();
        claimValueProperty.setName(CLAIM_VALUE_PROPERTY);
        claimValueProperty.setLabel("Static Claim Value");
        claimValueProperty.setHelpText("The static value to set for this claim.");
        claimValueProperty.setType(ProviderConfigProperty.STRING_TYPE);
        CONFIG_PROPERTIES.add(claimValueProperty);

        ProviderConfigProperty claimTypeProperty = new ProviderConfigProperty();
        claimTypeProperty.setName(CLAIM_TYPE_PROPERTY);
        claimTypeProperty.setLabel("Claim Value Type");
        claimTypeProperty.setHelpText("Data type for the claim value: String, long, int, boolean.");
        claimTypeProperty.setType(ProviderConfigProperty.LIST_TYPE);
        claimTypeProperty.setOptions(List.of("String", "long", "int", "boolean"));
        claimTypeProperty.setDefaultValue("String");
        CONFIG_PROPERTIES.add(claimTypeProperty);

        OIDCAttributeMapperHelper.addIncludeInTokensConfig(CONFIG_PROPERTIES, StaticClaimMapper.class);
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Static Claim Mapper";
    }

    @Override
    public String getDisplayCategory() {
        return TOKEN_MAPPER_CATEGORY;
    }

    @Override
    public String getHelpText() {
        return "Adds a configurable static value as a token claim. "
                + "Supports String, long, int, and boolean types.";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return CONFIG_PROPERTIES;
    }

    @Override
    protected void setClaim(IDToken token, ProtocolMapperModel mappingModel,
                            UserSessionModel userSession, KeycloakSession keycloakSession,
                            ClientSessionContext clientSessionCtx) {

        String claimName = mappingModel.getConfig().get(CLAIM_NAME_PROPERTY);
        String claimValue = mappingModel.getConfig().get(CLAIM_VALUE_PROPERTY);
        String claimType = mappingModel.getConfig().getOrDefault(CLAIM_TYPE_PROPERTY, "String");

        if (claimName == null || claimName.isBlank() || claimValue == null) {
            return;
        }

        Object typedValue = convertValue(claimValue, claimType);
        token.getOtherClaims().put(claimName, typedValue);
    }

    /**
     * Converts a string value to the specified type.
     * Falls back to the raw string if parsing fails.
     */
    static Object convertValue(String value, String type) {
        try {
            return switch (type) {
                case "long" -> Long.parseLong(value);
                case "int" -> Integer.parseInt(value);
                case "boolean" -> Boolean.parseBoolean(value);
                default -> value;
            };
        } catch (NumberFormatException e) {
            return value;
        }
    }
}
