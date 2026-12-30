# Architecture

## Overview

A microservices-based architecture following principles:

- Domain-Driven Design.
- Event-Driven Architecture.
- Hexagonal Architecture.
- Separation of Concerns.
- Choreography pattern for service coordination.
- Saga pattern for distributed transactions.
- Outbox pattern for reliable event publishing.
- SOLID.

The project is split into the following components:

1. **API Gateway** – Entry point for all client requests, handles routing to appropriate services, JWT validation, and
   BFF (Backend-For-Frontend) auth proxy to Keycloak.
2. **IAM Service** – Consolidates user management, roles, permissions, and account operations. Authentication is
   delegated to Keycloak.
3. **Mail Service** – Handles email sending operations and templates.
4. **Shared Infrastructure** – Engines, contracts, and utilities used across all microservices.
5. **Each `*-contracts`** – Per-bounded-context Avro Published Language modules. Each holds only Avro schemas and the
   Java `SpecificRecord` classes generated from them.
6. **Project Management Service** – Owns projects and their tasks, in two modules with layers of their own: the project
   module (projects, project types, categories, statuses, project roles and memberships) and the task module (tasks,
   comments, the work log and the board).
7. **Notification Service** – Owns in-app notifications, delivery settings and the STOMP push transport.
8. **Translation Service** – Owns the translation catalog: keys, languages and their text.
9. **File Service** – Owns file metadata and issues pre-signed URLs; the bytes live in object storage.
10. **Template Service** – Baseline configuration for future microservices.

Each service documents its own decisions in its `README.md`; this page covers what is true across all of them.

### Where the reasoning lives

| Kind                      | Where                                 |
|---------------------------|---------------------------------------|
| Cross-cutting decisions   | `docs/`                               |
| A service's own decisions | that service's `README.md`            |
| Library API contracts     | KDoc, published with `./gradlew docs` |

| Where                                   | What a reasonable edit would break                                                                                          |
|-----------------------------------------|-----------------------------------------------------------------------------------------------------------------------------|
| `SessionAccessTokenFilter` position     | Moving it ahead of authentication leaves every request with a session anonymous                                             |
| `KeycloakClientConfig` subject token    | Dropping the resolver sends the person's token as a JWT, which Keycloak refuses to exchange                                 |
| `CookieAuthorizationRequestRepository`  | Keeping the request in the `Strict` session loses it on Keycloak's cross-site redirect back                                 |
| `ProjectAccessPolicy.RULES`             | Reordering lets an owner edit an archived project                                                                           |
| `TaskAccessPolicy.evaluate`             | Falling back to a default when the projection has no such role grants a role nobody decided on                              |
| `PermissionAuthorizer` with no source   | Falling back to the token's role turns a service with no projection into one that trusts the token                          |
| `TranslationServiceApplication` filters | Dropping the outbox exclusion makes a consume-only service demand outbox tables it never writes                             |
| `RolePermissionsAnnouncer`              | Announcing only on change leaves a service that joined later with an empty projection, granting none                        |
| `Permission.scope`                      | Allowing a role to hold either scope grants names the enforcing service will never honor                                    |
| `Task.moveTo`                           | "Fixing" the `this` return makes every board drag notify every watcher                                                      |
| `TranslationValue.withSeededDefault`    | Merging the two columns makes each redeploy revert administrators' edits                                                    |
| `FileCommandService.delete`             | Deleting the object first loses the key on a rollback                                                                       |
| `ObjectStorageConfig`                   | Removing path-style access breaks against Garage                                                                            |
| `OutboxRepository` lock hint            | Dropping `lock.timeout = -2` loses `SKIP LOCKED`, so outbox dispatchers block on each other                                 |
| `MailFeedbackService` saga types        | An invitation completed on delivery skips the answer the saga is waiting for, and joins nobody                              |
| `KeycloakIdentityProviderAdapter`       | Parsing a missing `Location` header yields a UUID error naming neither cause nor account                                    |
| `Uuid.generateV7()` in an aggregate     | Swapping it for `Uuid.random()` or `UUID.randomUUID()` silently returns a v4 and fragments the index                        |
| `HostedSignInRequests` `kc_action`      | Forwarding the value as given lets a caller push any user into any Keycloak flow, credentials included                      |
| `AuthController.session`                | Answering `401` instead of `204` is indistinguishable from an unreachable session store, and signs the reader out on a blip |
| `ObjectStoragePort` presigned `PUT`     | A presigned URL is signed over key and content type only, so a size limit written here would not hold                       |
| `LanguageSeeder` order                  | Registering a catalog before its languages exist writes the keys, drops every value, and never repairs them                 |
| `LogWorkRequest.workDate` nullable      | Making it non-null moves the refusal from the catalog key to Jackson's own message                                          |
| `EmailTemplate.subject`                 | Moving it to the producer makes a service that only asks for mail write prose about sending it                              |

Anything that is merely *interesting* goes in a README instead.

### Shared modules

| Module                      | Contains                                                                              | Depends on                       |
|-----------------------------|---------------------------------------------------------------------------------------|----------------------------------|
| `shared-saga-api`           | Saga vocabulary (`Saga`, `SagaStep`, `SagaStatus`, `SagaStepStatus`, `SagaTypeValue`) | Kotlin stdlib only               |
| `shared-translation`        | Translation key DSL, ICU renderer, pattern validation                                 | ICU4J                            |
| `shared-web`                | Keycloak JWT converters, ETag and optimistic-locking helpers                          | Spring Security                  |
| `shared-messaging-kafka`    | Outbox, idempotent consumption, Avro serialization                                    | Spring, Kafka, JPA               |
| `shared-saga-engine`        | One service's local saga: state machine, compensation, watchdog, JPA entities         | `shared-saga-api`, Spring, JPA   |
| `shared-translation-client` | Start-up registration of a service's translation keys                                 | `shared-translation`, Spring Web |

The framework-free modules exist so that a service's **application layer can reference saga statuses without putting
Spring on its compile classpath**. The Spring-bound modules are split by capability, and only where some consumer takes
one without the others: the gateway takes `shared-web` alone, file-service takes the outbox without the saga engine.

[Shared Modules](shared-modules.md) is the canonical reference for what each one holds and why.

> [!NOTE]
>
> Each microservice follows Hexagonal Architecture principles with a three-layer structure and has its own PostgreSQL
> database. Services communicate with each other asynchronously via Apache Kafka (event-driven, choreography-based),
> with the Transactional Outbox pattern guaranteeing reliable event publication.

### Identifiers

Every aggregate is keyed by a **UUIDv7**, generated by the application:

```kotlin
val id: UUID = Uuid.generateV7().toJavaUuid()
```

**The application generates them, not the database.** The business write and the event announcing it commit together,
and that event carries the identifier — so it has to exist before the row does. A sequence hands the value back only
after the `INSERT`, and would be unique inside a single service's database anyway.

**Version 7, not 4.** A fully random UUIDv4 scatters inserts across the primary key's B-tree, splitting pages and
bloating the index. A v7 puts a millisecond timestamp in the high 48 bits, so fresh keys land at the end of the index
the way a sequence would while staying unguessable. The trade is that a v7 reveals when its row was created, which is
harmless for the aggregates here.

`kotlin.uuid.Uuid` is stable, but its v7 factory still carries `@ExperimentalUuidApi`, so each file that generates one
opts in at the top. The annotation is deliberately per file rather than a compiler flag: a reader sees the experimental
dependency where it is used.

**A secret is the one thing that must not be a v7:** it must be unguessable and must not disclose when it was issued,
so a secret is a random v4, where ordering buys nothing because the value is never a key. Keycloak issues every secret
veds relies on.

**Sequences are still right where the key never leaves its table.** `kafka_outbox`, `processed_event` and `saga_step`
use `GenerationType.IDENTITY`, because nothing outside those tables ever names those rows.

A UUID is identity, not a label. `task.number` is the human-facing one — unique per project, `max + 1` inside the
creating transaction, guarded by `UNIQUE (project_id, number)`.

### The endpoints keep to one shape

- The paths stand at the root of the API's own host, without a version or an `/api` prefix.
- Fields, query parameters and the fields a problem document names are in `snake_case`, set once in
  `shared-web-config.yml`; the constants of an enumeration are in `UPPER_SNAKE_CASE`.
- A date's name says that it is one, `start_date` or `due_date`, and a moment's ends in `_at`. A length of time is a
  duration of ISO 8601 in whole minutes, `"duration": "PT1H30M"`; the database keeps the minutes.
- The description of each service's API, at `/api-docs` in the local profile, has an `x-api-id` of its own, set in the
  service's `application.yml` and never changed, and an `x-audience` of `component-internal`.
- A field the API does not know is refused with `400` rather than passed over
  (`spring.jackson.deserialization.fail-on-unknown-properties` in `shared-web-config.yml`), so a misspelled name is
  found at once.
- `OperationDescriptions` in `shared-web` adds to the OpenAPI description of every endpoint the permissions it asks
  for, taken from `@PreAuthorize`, and the problem document it refuses with. `uid` stands for anyone signed in, and
  `@PublicEndpoint` asks for nothing. A refusal of the endpoint's own, such as `409`, is an `@ApiResponse` on its
  method; the ones anyone expects are its `default` response.
- An answer that carries an `ETag` or a `Location` names it in the `headers` of its `@ApiResponse`, which point to the
  two headers `OperationDescriptions` describes once. A field or a parameter called `language` is given the format
  `bcp47`.
- The gateway compresses an answer of 2 KB or more (`server.compression`), so the tag of a translation catalogue is
  weak, `W/"…"`: the compressed bytes are not the ones the service tagged.
- An enumeration that may gain a value, such as the type of a notification, is declared in the `OpenEnumerations` of its
  module; the description then lists its values as `examples` marked "Extensible enum.", and a client has a default for
  one it does not know. Any other is closed, an `enum`.
- An identifier is a string in JSON, whatever the database keeps. A path whose identifier is none answers `404`, the
  same identifier in a query or a body `400`.
- `PUT` takes a whole resource. What a request does to a resource is a resource of its own, a noun, and `PUT` where
  repeating it changes nothing more: `PUT /files/{id}/confirmation`, `PUT /sprints/{id}/activation`,
  `PUT /project-invitations/{id}/acceptance`, `POST /tasks/archivals`.
- A request for many is taken whole or not at all, and answers as one for a single resource would. Only where some may
  fail while others succeed, `POST /mail/message-batches`, is the answer `207`, with an `id`, a `status` and a
  `description` for each.
- A new resource with an address of its own is named in `Location` by its whole address, made from `API_PUBLIC_URL`,
  never from the request. An answer without a body is `204`. What another system refused, such as the mail server a
  message of `POST /mail/messages`, is a `502`, and a service the gateway cannot connect to a `503`.

### A list is counted when asked

A page of a list has its links, and `total` only for a request with `Prefer: return=total-count` (RFC 7240), as counting
reads the whole list. FastDo asks where it shows the number. The answer with it says
`Preference-Applied: return=total-count`, and every answer names `Prefer` in `Vary`, so no cache gives the one for the
other.

### A refusal names its kind

Every refusal is an RFC 9457 problem document, `application/problem+json`, built by `Problems` in `shared-web`:

| Field    | Holds                                                                                                                              |
|----------|------------------------------------------------------------------------------------------------------------------------------------|
| `type`   | the address of the problem's description in [Problems](problems.md); none, which means `about:blank`, where the status says it all |
| `title`  | the heading of that description, or the phrase of the status                                                                       |
| `status` | the HTTP status                                                                                                                    |
| `code`   | the key of the text a client shows, which `translation-service` keeps                                                              |
| `params` | the arguments of that text                                                                                                         |
| `fields` | in a validation error, the key of each invalid field's text                                                                        |

There is no `detail`, as the text is the client's to render, and no `instance`, as `X-Flow-ID` names the request. The
architecture check of every service fails when one of its refusals has no description.

### A request is followed by its flow id

`X-Flow-ID` names one request in the logs of every service it goes through. The gateway takes the id it is given, or
creates one, and returns it with the response, an error included; [shared-flow](shared-modules.md#the-modules) says what
an id may look like.

| Where                  | What carries the id                                                                           |
|------------------------|-----------------------------------------------------------------------------------------------|
| a request to a service | the `X-Flow-ID` header, which the gateway adds                                                |
| a call between two     | the same header, added to every client built from Boot's `RestClient.Builder`                 |
| a message              | the `ce_flowid` header; the outbox keeps the id, as the request is over when it is sent       |
| a line of a log        | `[<flow-id>]` before the name of the logger, from the logging context under the key `flow_id` |

So the mail sent for an invitation is found under the id of the request that invited. What no request began, such as a
scheduled job, gets an id of its own for each run. At the gateway, where a reactive request moves between threads,
Micrometer's context propagation puts each of them under the id (`spring.reactor.context-propagation`). A correlation id
is something else: it names a saga, which may take several requests.

### Collections are paged

A list that grows with use comes in pages of `limit` entries, 1 to 100 and 20 by default, each with the total and with
the addresses of the pages one can go to from it:

```json
{
  "items": [{ "id": "0197a3c4-5b1e-7c1a-9d0e-2f4b6a8c0e12", "due_date": null }],
  "total": 57,
  "self": "https://api.veds.vertyll.dev/users?q=ada&cursor=…",
  "first": "https://api.veds.vertyll.dev/users?q=ada",
  "prev": "https://api.veds.vertyll.dev/users?q=ada&cursor=…",
  "next": "https://api.veds.vertyll.dev/users?q=ada&cursor=…",
  "last": "https://api.veds.vertyll.dev/users?q=ada&cursor=…"
}
```

- A client follows a link as it is; `prev` is absent on the first page, and `next` on the last.
- A page starts from a cursor, which holds the values the list is sorted by of the entry next to it, not a number of
  entries to skip, so nothing repeats and nothing is left out while others change the list, and a page deep in the list
  is found as fast as the first.
- The cursor is encrypted with `CURSOR_KEY` and bound to the path, the filters and the order: with others it is refused
  with `400`. Another `limit` is allowed.
- The links begin with `API_PUBLIC_URL`, the address of the gateway, rather than with the host a request names, which a
  client could forge.
- The query of a page is made by `Keyset` in `shared-web`, and its links by `PagingAutoConfiguration` there, which a
  service switches on with `application.paging`.

`q` searches, and `sort` names the fields to sort by, separated by commas, with `-` before one to go from the last to
the first, such as `sort=-priority,due_date`. An unknown field is a validation problem. Every order ends with the
identifier, so no entry loses its place between two pages. `PageQuery` and `SortQuery` in `shared-web` read
the parameters; a list that stays short comes whole, as `{ "items": [...] }`.

## Components

### Kafka KRaft Mode

The system uses Kafka in KRaft mode (Kafka Raft), eliminating the need for Zookeeper.

| Aspect            | Implementation Details                                                                                        |
|-------------------|---------------------------------------------------------------------------------------------------------------|
| **Configuration** | Configuration is handled via `KAFKA_PROCESS_ROLES` (broker, controller) and `KAFKA_CONTROLLER_QUORUM_VOTERS`. |
| **Setup**         | A static `CLUSTER_ID` is provided in `docker-compose.local.yml` for simplified setup.                         |

### Shared Infrastructure

Provides shared engines, event definitions, and utilities for all microservices.

| Component                 | Description                                                                                                                                                                                        |
|---------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Persistence Contracts** | Implements persistence-agnostic contracts for the Transactional Outbox and Saga patterns (`OutboxRepositoryPort`, `ProcessedEventRepositoryPort`, `SagaRepositoryPort`, `SagaStepRepositoryPort`). |
| **Kafka Blocks**          | Reusable Kafka building blocks: `KafkaOutboxProcessor` + `OutboxDispatchTx`, `ProcessedEventGuard`, `AvroPayloadSerializer`/`AvroPayloadDeserializer`.                                             |
| **IdP Adapter**           | Shared technical IdP adapter for OAuth2/OIDC that translates configured roles into Spring Security authorities without knowing concrete role names.                                                |
| **Saga Engine**           | Generic `SagaEngine`, `SagaCompensationRunner`, and `SagaWatchdog` operating on F-bounded contracts with zero unchecked casts.                                                                     |
| **Configuration**         | Externalized configuration (`KafkaOutboxProperties`, `SagaProperties`) auto-registered by `OutboxAutoConfiguration` and `SagaAutoConfiguration`.                                                   |
| **Composable Contracts**  | Inter-service conventions, such as `SagaCompensationTopic.PREFIX` for defining participant topics.                                                                                                 |
| **Event Schemas**         | Integration event schemas defined as Avro binary wire format with Schema Registry.                                                                                                                 |

### Avro Published Language Modules

| Aspect                          | Details                                                                                                                                     |
|---------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------|
| **Separate Module Rationale**   | Lifting contracts into composite-build modules ships them as plain library JARs, avoiding Spring Boot DevTools `ClassCastException` issues. |
| **Module Contents**             | A single `java-library` Gradle build that runs `avro-tools` over `*.avsc` files to produce a `SpecificRecord` JAR.                          |
| **Schema Location**             | IAM/Mail read schemas from the repository-root `contracts/` directory; Template service keeps them locally in `template-contracts/avro/`.   |
| **Anti-Corruption Layer (ACL)** | Generated Avro types never leave the infrastructure layer and are decoded into a typed Kotlin `sealed interface` for the application layer. |
| **DevTools**                    | Intentionally not declared in service infrastructure layers to prevent classloader conflicts.                                               |

### IAM Service

Responsible for user profile management, authorization, and account operations.

| Feature               | Details                                                                                                              |
|-----------------------|----------------------------------------------------------------------------------------------------------------------|
| **Authentication**    | Fully delegated to Keycloak via the `IdentityProviderPort` outbound port.                                            |
| **Admin Integration** | Uses Keycloak Admin API via a service account for user provisioning and role sync.                                   |
| **Database Stores**   | User profiles, role definitions and permissions. No credentials, no verification tokens, no saga log.                |
| **Endpoints**         | The signed-in person's profile and permissions, plus user and role administration. Registration belongs to Keycloak. |
| **Outbound messages** | Publishes `user-registered`, `user-profile-updated` and `role-permissions-changed` through `AuthEventPublisherPort`. |

### Mail Service

Responsible for sending emails based on Thymeleaf templates.

| Feature                 | Details                                                                                                                            |
|-------------------------|------------------------------------------------------------------------------------------------------------------------------------|
| **Database Stores**     | Stores email logs, delivery status, and local saga state.                                                                          |
| **Inbound messages**    | Carries out the `MailRequestedCommand` other services send, via `MailCommandConsumerAdapter`.                                      |
| **Outbound Events**     | Publishes `MailSentEvent` or `MailFailedEvent` back through the Transactional Outbox.                                              |
| **Templates Supported** | Project invitation, new member, and the four task notifications. Identity mail — activation, password reset — belongs to Keycloak. |
| **Architecture Role**   | Acts as a reactive choreography participant that decouples email sending logic from the SMTP provider.                             |

### Template Service

A baseline skeleton for spinning up a new microservice.

| Feature                   | Details                                                                                                                            |
|---------------------------|------------------------------------------------------------------------------------------------------------------------------------|
| **Schema Isolation**      | Excluded from the global `contracts/` directory; schemas live locally so they are not picked up by production provisioners.        |
| **Package Layout**        | Provides a Hexagonal package layout containing domain, application, and infrastructure layers.                                     |
| **Domain & Outbox**       | Includes a placeholder domain and Transactional Outbox scaffolding implementing the shared read-only `OutboxMessage` contract.     |
| **Saga Scaffolding**      | Provides local saga model, `SagaProcessPort`, and an adapter delegating to the shared `SagaEngine`.                                |
| **Compensation Pipeline** | Features a typed compensation pipeline mirroring IAM, including an Anti-Corruption Layer and serializers.                          |
| **Kafka Integration**     | Contains a Kafka skeleton with an outbound publisher adapter and an inbound consumer.                                              |
| **Web Skeleton**          | Provides a REST controller (`/templates`) and corresponding DTOs.                                                                  |
| **Cloning Instructions**  | Requires copying service and contracts, renaming packages, moving Avro schemas to the shared directory, and updating Gradle paths. |

## Design Principles

### Hexagonal Architecture (Ports & Adapters)

Benefits:

- **Testability**: Core business logic can be tested independently.
- **Flexibility**: Easy to swap external dependencies without affecting business logic.
- **Maintainability**: Clear separation between business rules and technical details.
- **Technology Independence**: Core domain is not coupled to specific frameworks or technologies.

### Domain-Driven Design (DDD)

Each microservice is designed around a specific business domain with:

- A clear bounded context.
- Domain models that represent business entities.
- A layered architecture within the hexagonal structure.
- Domain-specific language.
- Encapsulated business logic.

### Event-Driven Architecture

- Services communicate asynchronously via events (Kafka).
- Promotes loose coupling and high scalability.
- Enables reactive, responsive systems.
- Aligns with the choreography pattern for service coordination.
- Supports eventual consistency and distributed transactions via the Saga pattern.
- Supports the Outbox pattern for reliable event publication.

### SOLID Principles and Separation of Concerns

The codebase adheres to:

- **Single Responsibility Principle**: Each class has a single responsibility.
- **Open/Closed Principle**: Classes are open for extension but closed for modification.
- **Liskov Substitution Principle**: Subtypes are substitutable for their base types.
- **Interface Segregation Principle**: Specific interfaces rather than general ones.
- **Dependency Inversion Principle**: Depends on abstractions (ports), not concretions (adapters).

> [!NOTE]
>
> The hexagonal architecture naturally enforces these principles by isolating business logic from external concerns,
> using dependency inversion through ports and adapters, and maintaining clear boundaries between layers.

### Choreography Pattern for Service Coordination

The system uses a choreography-based approach for service coordination:

- Services react to events published by other services without central coordination.
- Each service knows which events to listen for and what actions to take.
- No central orchestrator is needed, making the system more decentralized and resilient.
- Services maintain autonomy and can evolve independently.

Benefits:

- Reduced coupling.
- Flexible and scalable architecture.
- Easier to add/modify services.
- Better resilience (no single point of failure).
- Natural alignment with hexagonal architecture.

## Two levels of authorization

They are different mechanisms and must not be mixed.

| Level    | Question it answers                         | Where                                                       |
|----------|---------------------------------------------|-------------------------------------------------------------|
| Platform | may this person administer the application? | `GLOBAL` permissions, checked by `@authz.has('…')`          |
| Project  | may this person edit *this* project?        | `PROJECT` permissions, checked by the access policy objects |

The project level is attribute-based: `ProjectAccessPolicy` reads attributes of the resource (`isActive`, `ownerId`),
not only the subject's role, which is why "nobody may edit an archived project, not even its owner" is expressible
there.

The platform level is plain RBAC, deliberately. There is no resource attribute an administration decision could depend
on — editing translations is not something one can be allowed to do inside one project and not another.

Both levels draw from one registry of permissions, and a permission names the level it belongs to. See
[Authorization](authorization.md) for how a service learns what a role grants.

### Permissions belong to roles

A permission is granted to a role, never to a person. Attaching permissions to users directly is not RBAC: granting
access becomes a list of tick boxes per person, and "what can a manager do" has no answer.
project-management-service models project roles the same way.

There are **no** per-user exceptions, by design: two sources of truth mean an audit has to consult both, and the
administration screen could only ever show half the picture. A user references its roles by name, and a role its
permissions by name; the permissions a user holds are derived from its roles at read time and never stored, so a grant
cannot drift from the role that justifies it.

Credentials and sessions belong to Keycloak, not here. The schema holds a profile joined to Keycloak by `keycloak_id`,
and carries no password column and no refresh-token table — see [Keycloak](keycloak.md).

This also matters for what comes next. With several organizations, per-user permissions are unauditable — nobody could
say who holds a given right, or why. The organization level, when it arrives, is a copy of the project pattern one floor
up: a role scoped to the organization, plus a policy object. The decision already flows through a policy object, so
adding an organization attribute is one file rather than a review of every use case.
