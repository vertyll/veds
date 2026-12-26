# Avro Contracts

This directory is the single source of truth for Apache Kafka event schemas.

## Layout

```text
contracts/{service}/{topic}/v{version}/{schema}.avsc
```

Example:

```text
contracts/mail-service/mail-requested/v1/mail-requested.avsc
```

Beside the schemas, `contracts/{service}/asyncapi.yaml` describes what the service sends and receives, in
[AsyncAPI](https://www.asyncapi.com/docs/reference/specification/v3.0.0): the channels, the messages and their keys. It
refers to the `.avsc` files for the payloads and to `cloud-events-headers.yaml` for the headers, and repeats neither.

## What a schema holds

- What the message is about, in `snake_case` fields, and the `version` of its aggregate.
- Not the message's id, time, type or saga: they are CloudEvents headers, as the
  [Event Catalog](../docs/events.md#the-envelope) says.
- An enum has a `default` symbol, `UNSPECIFIED`, which a consumer reads in place of one it does not know yet.

## Which directory a schema belongs in

The **owning** service, which is not always the producer. For a domain event the owner is the producer; for a command it
is the consumer, because the consumer defines what it accepts.
`mail-requested` therefore lives under `mail-service/` even though iam-service and notification-service are the ones
that publish it.

Who owns and consumes each topic: [Event Catalog](../docs/events.md).

## Subject naming

Schemas are registered to Schema Registry using the topic name as the subject:

```text
{topic}-value
```

## Code generation (SpecificRecord)

Dedicated services generates Java `SpecificRecord` classes from `.avsc` files.

> [!IMPORTANT]
>
> Use the generated classes in publishers and consumers via the typed `Builder` API.
> Do **not** hand-roll `GenericRecord` instances – they defeat the type-safety we get from codegen.

In production a service registers nothing (`auto.register.schemas: false`). Its serializer looks up the schema the class
was generated from, so a contract the provisioner never registered fails at the first publish. It is never told to use
the latest schema instead: the classes write their fields by position, and a newer schema would not match them.

## Compatibility mode

The registration script (`scripts/schema_registry/register_schemas.py`) sets per-subject compatibility to
**BACKWARD_TRANSITIVE** by default, before pushing the schema. A consumer on the new version can then read every event
still on the topic, whichever earlier version wrote it, so consumers are upgraded before producers.

Override via:

```bash
python scripts/schema_registry/register_schemas.py \
  --registry-url $SCHEMA_REGISTRY_URL \
  --compatibility FULL
```

## Ownership

- The service that **publishes** an event owns its schema files.
- Consumers treat schemas as read-only.
