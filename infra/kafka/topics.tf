locals {
  day_ms = 24 * 60 * 60 * 1000

  # Each message holds the whole record under its key, and other services keep a copy of it. The
  # last state of every key stays, so a new consumer can build its copy from the topic.
  state_topics = [
    "user-registered",
    "user-profile-updated",
    "role-permissions-changed",
  ]

  # Domain events and commands: each tells of one step, and is of no use once every consumer has read it.
  step_topics = [
    "mail-requested",
    "mail-sent",
    "mail-failed",
    "saga-compensation-mail",

    # project management bounded context: projects
    "project-member-invited",
    "project-member-joined",
    "saga-compensation-project",

    # project management bounded context: tasks, which start no saga and compensate none
    "task-created",
    "task-assigned",
    "task-status-changed",
    "task-archived",
    "task-comment-added",

    # notification bounded context — no topics of its own: notification-service is
    # a pure consumer that turns other contexts' events into notifications, and the
    # only thing it publishes is `mail-requested`, whose contract belongs to mail-service.

    # file bounded context — no saga: it takes part in no distributed flow
    "file-deleted",
  ]

  business_topics = concat(local.state_topics, local.step_topics)

  state_config = {
    "cleanup.policy" = "compact"
    # The topics hold names and addresses, so an older value does not stay for good on a quiet topic.
    "max.compaction.lag.ms" = tostring(7 * local.day_ms)
    # Longer than a consumer may be down, so none misses that a record is gone.
    "delete.retention.ms" = tostring(14 * local.day_ms)
  }

  step_config = {
    "cleanup.policy" = "delete"
    # Longer than a consumer may be down: what it has not read by then is gone.
    "retention.ms" = tostring(14 * local.day_ms)
  }
}

resource "kafka_topic" "business" {
  for_each           = toset(local.business_topics)
  name               = each.value
  partitions         = var.partitions
  replication_factor = var.replication_factor
  config = merge(
    contains(local.state_topics, each.value) ? local.state_config : local.step_config,
    { "min.insync.replicas" = tostring(var.min_insync_replicas) },
  )
}

resource "kafka_topic" "dlt" {
  for_each           = toset(local.business_topics)
  name               = "${each.value}-dlt"
  partitions         = var.partitions
  replication_factor = var.replication_factor
  config = {
    "cleanup.policy" = "delete"
    # Long enough for somebody to look at what failed.
    "retention.ms"        = tostring(30 * local.day_ms)
    "min.insync.replicas" = tostring(var.min_insync_replicas)
  }
}
