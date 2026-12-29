# Event Catalog

Every topic in the system, who owns it and who reads it. Schemas live in `contracts/`, and
each service's `asyncapi.yaml` there lists what it sends and receives; this page is the map.

## Ownership rule

A topic belongs to **one** service, which is the only one allowed to change its schema. For domain events that is the
producer. For *commands*, it is the **consumer** — it defines what it accepts — which is why `mail-requested` belongs to
mail-service even though mail-service never produces it.

## Domain events

| Topic                      | Owner                      | Consumed by                           |
|----------------------------|----------------------------|---------------------------------------|
| `user-registered`          | iam-service                | project management, notification      |
| `user-profile-updated`     | iam-service                | project management, notification      |
| `role-permissions-changed` | iam-service                | project management, translation, mail |
| `project-member-invited`   | project-management-service | notification                          |
| `project-member-joined`    | project-management-service | notification                          |
| `task-created`             | project-management-service | notification                          |
| `task-assigned`            | project-management-service | notification                          |
| `task-status-changed`      | project-management-service | notification                          |
| `task-archived`            | project-management-service | notification                          |
| `task-comment-added`       | project-management-service | notification                          |
| `file-deleted`             | file-service               | project management                    |
| `mail-sent`                | mail-service               | project management                    |
| `mail-failed`              | mail-service               | project management                    |

A topic exists only where somebody reads it. An event nobody consumes is added together with its first consumer, so no
contract has to be kept for a reader that never came.

## Commands

| Topic            | Owner        | Produced by                       |
|------------------|--------------|-----------------------------------|
| `mail-requested` | mail-service | iam-service, notification-service |

`mail-requested` names a template and its variables; it carries no subject and no prose, because
the wording belongs to `mail-service`. See [Translations](mechanisms/translations.md).

## Compensation

| Topic                       | Service                    |
|-----------------------------|----------------------------|
| `saga-compensation-mail`    | mail-service               |
| `saga-compensation-project` | project-management-service |

Internal to one service: a compensation event is how a saga undoes its own steps, never a message another context reacts
to. See [Eventual Consistency](eventual-consistency.md).

`iam-service`, `notification-service`, `translation-service` and `file-service` have no compensation
topic — none of them starts a saga or owns a step of one. They react to events other contexts publish, and a consumer
has nothing to undo: re-reading the event is the recovery.

## The envelope

Every message is a [CloudEvents](https://cloudevents.io) event in binary content mode: its context travels in Kafka
headers, and the payload is the Avro record alone. `KafkaOutboxProcessor` writes the headers, so a publisher names only
the type, the subject and, inside a saga, the saga.

| Header             | Value                                                                                           |
|--------------------|-------------------------------------------------------------------------------------------------|
| `ce_specversion`   | `1.0`                                                                                           |
| `ce_id`            | the id of the message, which a repeated delivery keeps; what `ProcessedEventGuard` claims       |
| `ce_source`        | the service that published it, such as `/iam-service`                                           |
| `ce_type`          | what it is, such as `com.vertyll.veds.task.created`; the constants are in `*EventTypes` objects |
| `ce_time`          | when it was written to the outbox                                                               |
| `ce_subject`       | the id of the aggregate it is about, which is also the message's key                            |
| `ce_correlationid` | the saga it belongs to; absent outside a saga                                                   |
| `ce_flowid`        | the flow id of the request that caused it, kept in the outbox and logged by every consumer      |
| `content-type`     | `application/avro`                                                                              |

Fields of the payload are in `snake_case`, and the values of an enum in `UPPER_SNAKE_CASE`.

## Which state is newer

Kafka keeps the order within one partition of one topic, and the events about a user or a role reach a consumer through
retries and, for a user, two topics. So every event carries the `version` its aggregate was stored with, and a consumer
that keeps a copy skips a version older than the one it has. The same version is applied again, which changes nothing.

- **Users** are written with one conditional statement, so two consumers cannot overwrite a newer state between a read
  and a write. A user known only from a token has no version and gives way to any announced one.
- **Roles** also carry a `generation`, the id of the role's row. A role removed and created anew under the same name
  starts its versions again under a higher generation. The copy of a removed role stays, with no permissions, so that a
  late event cannot bring it back.

## How long messages stay

`infra/kafka/topics.tf` sets it for each topic, not the broker:

| Topics                                                                | Policy    | Kept                                                                                                               |
|-----------------------------------------------------------------------|-----------|--------------------------------------------------------------------------------------------------------------------|
| `user-registered`, `user-profile-updated`, `role-permissions-changed` | `compact` | the last state of every key, so a new consumer builds its copy; an older one is compacted away within about 7 days |
| the other events, the commands and the compensation topics            | `delete`  | 14 days, longer than a service may be down                                                                         |
| dead letter topics                                                    | `delete`  | 30 days, so somebody can look at what failed                                                                       |

## Conventions that hold for all of them

- **Written to the outbox, never sent directly.** Kafka does not join the database transaction, so publishing directly
  would let an event escape from a transaction that later rolled back.
- **Keyed by the aggregate id**, so the events of one topic about one entity land on the same partition and are consumed
  in order. Between two topics there is none; the version says which state is newer.
- **Carrying full state, not deltas.** A consumer that missed an earlier event still converges on the right state
  instead of applying a change to a value it never had. This is also what makes at-least-once delivery safe.
- **Claimed through `ProcessedEventGuard`** before handling, so a redelivery costs nothing.
- **Translated at the boundary.** Generated Avro types never travel past the consumer adapter; a schema change upstream
  is a compile error in one file rather than a ripple through a domain.

## Adding one

1. Write the schema under `contracts/{owner-service}/{topic}/v1/`, with the aggregate's `version` and without the
   context the headers carry
2. Add the topic to `infra/kafka/topics.tf`, among those kept by state or by step
3. Add the constants to the owner's `*KafkaTopics` and `*EventTypes` objects
4. Publish through the outbox, never directly
5. On the consuming side, translate to the local model in the adapter and claim the event first
6. Add the channel to the `asyncapi.yaml` of the sender and of every receiver
