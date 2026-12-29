# shared-web

Keycloak authentication, HTTP concurrency helpers and the shared configuration defaults.

This is the only shared library `api-gateway` takes. The gateway is reactive and has no
database, so this module deliberately carries no JPA, no Kafka and no Avro — pulling those in
would force the gateway to switch off Hibernate's autoconfiguration.

See [Shared Modules](../docs/shared-modules.md) for how this module relates to the others.

## What lives here

| Type                                         | Role                                                                   |
|----------------------------------------------|------------------------------------------------------------------------|
| `KeycloakJwtAuthenticationConverter`         | Realm roles to Spring authorities, servlet flavor                      |
| `ReactiveKeycloakJwtAuthenticationConverter` | The same mapping for the reactive gateway                              |
| `ETagUtils`                                  | Builds and parses the weak `ETag` exposed from a JPA `@Version` column |
| `trimmedOrNull`                              | An optional text of a request without the spaces around it, or `null`  |
| `SharedKeycloakProperties`                   | The `application.shared.keycloak.*` settings                           |

`shared-web-config.yml` ships the Keycloak and OAuth2 defaults, and the connect and read timeouts
(`spring.http.clients`, 5 s and 10 s) every outgoing HTTP call built on Boot's clients inherits; an
`EnvironmentPostProcessor` loads it so no service has to import it by hand.

## API documentation

```bash
./gradlew docs
```
