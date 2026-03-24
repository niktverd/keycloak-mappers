# Keycloak Custom Protocol Mappers

Custom Keycloak protocol mappers that enrich OIDC tokens with additional claims.

## Mappers Included

| Module | Mapper | Description |
|--------|--------|-------------|
| `organization-membership-mapper` | **Organization Membership Mapper** | Adds user group memberships as a JSON array claim |
| `fullname-mapper` | **Custom Full Name Mapper** | Combines first + last name into a single claim |
| `static-claim-mapper` | **Static Claim Mapper** | Injects a configurable static value (String, int, long, boolean) |
| `group-roles-mapper` | **Group Roles Mapper** | Adds nested object mapping user groups to their roles |

## Requirements

- Java 17+
- Maven 3.8+
- Keycloak 26.x

## Build JARs

Build all mapper JARs:

```bash
mvn clean package
```

If tests fail on newer local JDKs, build artifacts without tests:

```bash
mvn clean package -DskipTests
```

Generated artifacts:

- `organization-membership-mapper/target/organization-membership-mapper-1.0.0-SNAPSHOT.jar`
- `fullname-mapper/target/fullname-mapper-1.0.0-SNAPSHOT.jar`
- `static-claim-mapper/target/static-claim-mapper-1.0.0-SNAPSHOT.jar`
- `group-roles-mapper/target/group-roles-mapper-1.0.0-SNAPSHOT.jar`

## Deploy to Keycloak

1. Copy one or more JARs to Keycloak's `providers/` directory:

```bash
cp organization-membership-mapper/target/*.jar /opt/keycloak/providers/
cp fullname-mapper/target/*.jar /opt/keycloak/providers/
cp static-claim-mapper/target/*.jar /opt/keycloak/providers/
cp group-roles-mapper/target/*.jar /opt/keycloak/providers/
```

2. Rebuild Keycloak providers:

```bash
/opt/keycloak/bin/kc.sh build
```

3. Restart Keycloak.

### Docker

If running Keycloak in Docker, mount the required JAR(s):

```yaml
services:
  keycloak:
    image: quay.io/keycloak/keycloak:26.0.7
    volumes:
      - ./organization-membership-mapper/target/organization-membership-mapper-1.0.0-SNAPSHOT.jar:/opt/keycloak/providers/organization-membership-mapper.jar
      - ./fullname-mapper/target/fullname-mapper-1.0.0-SNAPSHOT.jar:/opt/keycloak/providers/fullname-mapper.jar
      - ./static-claim-mapper/target/static-claim-mapper-1.0.0-SNAPSHOT.jar:/opt/keycloak/providers/static-claim-mapper.jar
      - ./group-roles-mapper/target/group-roles-mapper-1.0.0-SNAPSHOT.jar:/opt/keycloak/providers/group-roles-mapper.jar
    command: start-dev
```

## Usage

1. Open Keycloak Admin Console.
2. Navigate to **Clients** -> select client -> **Client scopes** -> select scope -> **Mappers**.
3. Click **Add mapper** -> **By configuration**.
4. Select one of the custom mappers.
5. Configure the claim name and other properties.
6. Save.

## Running Tests

```bash
mvn clean test
```

## Project Structure

```
organization-membership-mapper/
fullname-mapper/
static-claim-mapper/
group-roles-mapper/
```

Each module contains:

- `src/main/java` mapper implementation
- `src/main/resources/META-INF/services/org.keycloak.protocol.ProtocolMapper` SPI registration
- `src/test/java` unit tests

## Creating Your Own Mapper

1. Create a new module (or extend an existing one).
2. Create a class extending `AbstractOIDCProtocolMapper`.
3. Implement `OIDCAccessTokenMapper`, `OIDCIDTokenMapper`, and/or `UserInfoTokenMapper`.
4. Override `setClaim()` to add your custom logic.
5. Register the class in `META-INF/services/org.keycloak.protocol.ProtocolMapper`.
6. Add the module to the parent `pom.xml`.
7. Rebuild and redeploy.

## License

MIT
