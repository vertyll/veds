locals {
  business_topics = [
    "mail-requested",
    "mail-sent",
    "mail-failed",
    "user-registered",
    "user-profile-updated",
    "role-permissions-changed",
    "saga-compensation-mail",

    # project management bounded context: projects
    "project-created",
    "project-updated",
    "project-archived",
    "project-member-invited",
    "project-member-joined",
    "project-member-removed",
    "project-category-changed",
    "project-status-changed",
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
    "file-confirmed",
    "file-deleted",
  ]
}

resource "kafka_topic" "business" {
  for_each           = toset(local.business_topics)
  name               = each.value
  partitions         = var.partitions
  replication_factor = var.replication_factor
}

resource "kafka_topic" "dlt" {
  for_each           = toset(local.business_topics)
  name               = "${each.value}-dlt"
  partitions         = var.partitions
  replication_factor = var.replication_factor
}
