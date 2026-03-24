# Dokploy Deployment (Volume-Based Providers)

This setup uses a host folder mounted to:

`/opt/keycloak/providers`

You can add/update mapper JARs by copying files to that host folder.

## Compose Behavior

`docker-compose.yml` mounts:

```yaml
${KEYCLOAK_PROVIDERS_DIR:-./providers}:/opt/keycloak/providers
```

- If `KEYCLOAK_PROVIDERS_DIR` is set, that absolute host path is used.
- If not set, `./providers` (relative to compose project path) is used.

## Deploy in Dokploy

1. Create or update your Dokploy app to use this repository and `docker-compose.yml`.
2. Set required environment variables:
   - `POSTGRES_DB`
   - `POSTGRES_USER`
   - `POSTGRES_PASSWORD`
   - `KEYCLOAK_ADMIN`
   - `KEYCLOAK_ADMIN_PASSWORD`
   - `KC_HOSTNAME`
3. Set `KEYCLOAK_PROVIDERS_DIR` to a persistent server path, for example:
   - `/var/keycloak/providers`
4. Redeploy.

## Server Folder Setup (One Time)

Run on the Dokploy server:

```bash
mkdir -p /var/keycloak/providers
ls -la /var/keycloak/providers
```

Note: `mkdir -r` is invalid. Use `mkdir -p`.

## Build and Upload Mapper JARs

Build artifacts:

```bash
mvn clean package -DskipTests
```

Upload JARs from your local machine to the server providers folder:

```bash
scp *-mapper/target/*.jar root@<SERVER_IP>:/var/keycloak/providers/
```

Example:

```bash
scp group-roles-mapper/target/group-roles-mapper-1.0.0-SNAPSHOT.jar root@135.181.213.241:/var/keycloak/providers/
```

Then restart/redeploy Keycloak in Dokploy.

## Verify Inside Container

After redeploy:

```bash
docker exec -it <keycloak_container_name> ls -la /opt/keycloak/providers
```

## Updating Mappers Later

1. Build updated JAR(s).
2. Upload new JAR(s) into the same providers host folder.
3. Restart/redeploy Keycloak.

## Important Version Note

Keep versions aligned between:

- `docker-compose.yml` -> Keycloak image tag
- `pom.xml` -> `<keycloak.version>`
