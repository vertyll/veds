# project-management-service

Projects and their tasks: membership, per-project authorization, comments, the work log and the board.

| Property  | Value                                                                                                                                                                                       |
|-----------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Port      | 8084                                                                                                                                                                                        |
| Database  | 5435                                                                                                                                                                                        |
| Publishes | `project-created`, `project-updated`, `project-archived`, `project-member-invited`, `project-member-joined`, `project-member-removed`, `project-category-changed`, `project-status-changed` |
|           | `task-created`, `task-assigned`, `task-status-changed`, `task-archived`, `task-comment-added`                                                                                               |
| Consumes  | `mail-sent`, `mail-failed`, `user-registered`, `user-profile-updated`, `role-permissions-changed`, `file-deleted`                                                                           |

## Modules

Projects and tasks are one bounded context: a task lives in a project, and whether a person may touch it follows from
their membership in that project. They are still two modules, each with its own layers, so that each changes for its
own reasons and the task module could leave as a service of its own by replacing its adapters.

| Gradle module                  | Package                                      | Holds                                                                |
|--------------------------------|----------------------------------------------|----------------------------------------------------------------------|
| `project-domain`               | `com.vertyll.veds.projectmanagement.project` | Projects, project types, categories, statuses, roles and memberships |
| `project-application`          | `com.vertyll.veds.projectmanagement.project` | Their use cases and ports                                            |
| `project-infrastructure`       | `com.vertyll.veds.projectmanagement.project` | Their web, persistence, messaging and saga adapters                  |
| `task-domain`                  | `com.vertyll.veds.projectmanagement.task`    | Tasks, comments and the work log                                     |
| `task-application`             | `com.vertyll.veds.projectmanagement.task`    | Their use cases and ports                                            |
| `task-infrastructure`          | `com.vertyll.veds.projectmanagement.task`    | Their web, persistence and messaging adapters                        |
| `project-management-bootstrap` | `com.vertyll.veds.projectmanagement`         | The application class, security, configuration and the Flyway schema |

The build keeps the modules apart: the task module's domain and application know nothing of the project module, and
`task-infrastructure` sees only the repository interfaces of `project-domain`, never `project-infrastructure`. The
bootstrap module takes both infrastructure modules at run time only, to assemble them into one application.

### How the task module reads project data

Through ports of its own, `ProjectDirectoryRepository`, `RolePermissionsRepository` and `UserDirectoryRepository`,
which adapters in `task-infrastructure` answer from the project module's repositories, in the same transaction. A
member removed from a project is refused at once; there is no copy to lag behind.

Both modules share one database. The task tables reference the project's tables by foreign key, so a removed status is
cleared on its tasks and a removed category dropped from them by the database, in the same transaction, and the board
query joins the category and status names it shows. These are the seams to cut if the task module ever becomes a
service: the foreign keys, the board's join, and the adapters behind the task module's ports.

## Reads bypass the domain model

`ProjectQueryPort` returns view models straight from the database: `getProjectDetails` loads no
aggregate to flatten into a DTO, and the list query counts members in the same statement. See
[CQRS](../docs/mechanisms/cqrs.md).

## Two rules that keep the board quiet

- **A no-op status move returns the same instance.** Dragging a card back into its own column
  emits nothing, so it does not reach every watcher as a notification.
- **A deleted file leaves no broken attachment:** `file-deleted` drops the attachment id from every task and comment,
  because a task keeping a broken download surfaces days later as a bug report.

## Identity

UUIDs assigned by the domain, not sequences. An aggregate needs its id before the transaction
commits so outbox events can reference it, and the id crosses service boundaries where a
per-database sequence would collide.

## Mechanisms

- [Access policy](docs/mechanisms/access-policy.md) – How project-management-service decides what a person may do with
  a project.
- [Localized labels](docs/mechanisms/localized-labels.md) – How category and status names written by users are stored
  and served in several languages.
- [Board query](docs/mechanisms/board-query.md) – How one board page is read in a fixed number of statements.
