# Keycloak Custom Protocol Mappers

Custom Keycloak protocol mappers that enrich OIDC tokens with additional claims.

## Mappers Included

| Mapper | Description |
|--------|-------------|
| **Organization Membership Mapper** | Adds user group memberships as a JSON array claim |
| **Custom Full Name Mapper** | Combines first + last name into a single claim |
| **Static Claim Mapper** | Injects a configurable static value (String, int, long, boolean) |

## Requirements

- Java 17+
- Maven 3.8+
- Keycloak 26.x

## Build

```bash
mvn clean package
```

## Deploy to Keycloak

1. Copy the JAR to Keycloak's `providers/` directory:

```bash
cp target/keycloak-mappers-1.0.0-SNAPSHOT.jar /opt/keycloak/providers/
```

2. Rebuild Keycloak providers:

```bash
/opt/keycloak/bin/kc.sh build
```

3. Restart Keycloak.

### Docker

If running Keycloak in Docker, mount the JAR:

```yaml
# docker-compose.yml
services:
  keycloak:
    image: quay.io/keycloak/keycloak:26.0.7
    volumes:
      - ./target/keycloak-mappers-1.0.0-SNAPSHOT.jar:/opt/keycloak/providers/keycloak-mappers.jar
    command: start-dev
```

## Usage

1. Open Keycloak Admin Console
2. Navigate to **Clients** → select client → **Client scopes** → select scope → **Mappers**
3. Click **Add mapper** → **By configuration**
4. Select one of the custom mappers
5. Configure the claim name and other properties
6. Save

## Running Tests

```bash
mvn clean test
```

## Project Structure

```
src/main/java/com/niktverd/keycloak/mappers/
├── OrganizationMembershipMapper.java   # Group → token claim
├── FullNameMapper.java                 # First+last → full_name
└── StaticClaimMapper.java              # Static value → claim

src/main/resources/META-INF/services/
└── org.keycloak.protocol.ProtocolMapper  # SPI registration

src/test/java/com/niktverd/keycloak/mappers/
├── OrganizationMembershipMapperTest.java
├── FullNameMapperTest.java
└── StaticClaimMapperTest.java
```

## Creating Your Own Mapper

1. Create a class extending `AbstractOIDCProtocolMapper`
2. Implement `OIDCAccessTokenMapper`, `OIDCIDTokenMapper`, and/or `UserInfoTokenMapper`
3. Override `setClaim()` to add your custom logic
4. Register the class in `META-INF/services/org.keycloak.protocol.ProtocolMapper`
5. Rebuild and redeploy

## License

MIT
