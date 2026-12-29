# Kafka Topics IaC (OpenTofu)

This module automates the provisioning of Kafka topics (both Business and DLT) using the
[Mongey/kafka](https://search.opentofu.org/provider/mongey/kafka/latest) provider.

Each topic declares its cleanup policy and retention in `topics.tf`; what is kept and why is in the
[Event Catalog](../../docs/events.md#how-long-messages-stay).

## Requirements

| Prerequisite      | Version / Details                                                 |
|:------------------|:------------------------------------------------------------------|
| **OpenTofu**      | `>= 1.6.0`                                                        |
| **Kafka Cluster** | Accessible broker (e.g., `localhost:29092` for local development) |

## Usage

Navigate to the module directory and initialize OpenTofu to download the required providers:

```bash
cd infra/kafka
tofu init
```

No variable has a default. `local.tfvars` holds the values for the broker of the local development setup:

```bash
tofu apply -var-file=local.tfvars
```

> [!IMPORTANT]
>
> Another environment gives every variable in `variables.tf` a value of its own, such as in another file. On the
> cluster the [provisioner](../provisioner/entrypoint.sh) takes them from its environment and stops when one is
> missing: `KAFKA_BOOTSTRAP_SERVERS`, `KAFKA_TLS_ENABLED`, `KAFKA_CA_CERT_FILE`, `KAFKA_PARTITIONS`,
> `KAFKA_REPLICATION_FACTOR` and `KAFKA_MIN_INSYNC_REPLICAS`.

The state written by Terraform before the switch needs no migration: `tofu init` reads it as is and rewrites the
provider address to `registry.opentofu.org` on the next apply.
