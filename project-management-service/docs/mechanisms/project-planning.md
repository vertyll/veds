# Project planning

How a project's tasks are ordered, grouped, planned into sprints and reported on.

## The board's columns

A status is a column of the board. Its `position` is the order of the columns, changed for all of them at once by
`PUT /projects/{id}/statuses/order`, and its `stage` says what the column stands for, whatever the project calls it:
`TODO`, `IN_PROGRESS` or `DONE`.

A task in a status whose stage is `DONE` is finished: it carries the time it got there in `completed_at`, and loses it
when it leaves. When a project changes a status to or from `DONE`, the project module publishes
`ProjectModuleEvent.StatusCompletionChanged` and the task module follows in the same transaction, so no report counts a
task by what its status used to mean. The statuses of projects older than this start as `TODO`, because nothing
recorded what they stood for; a project sets their stages itself.

## Estimates

A project estimates its tasks in one unit, `estimation_unit`: `STORY_POINTS` or `TIME`. It says what the project shows
and adds up; what a task was given in the other unit stays with it, so a project may change its mind. Work is logged in
both, and `work_log_description_required` says whether an entry of the work log must have a description. Entries written
before a project asks for one stay as they are until somebody edits them.

## The order of tasks

The backlog and the columns of the board share one order, `task.rank`. Ranks leave room between neighbors, so placing a
task before another changes one row. When no number is left between the two, the ranks of the project are spread evenly
again in one statement, which keeps the versions of the tasks: their order is not an edit.

`PUT /tasks/{id}/placement` puts a task in a status and a sprint, before another task or last, in one step. Dragging a
card on the board and a row in the backlog are the same request.

## Epics and links

A task is a `TASK`, a `STORY`, a `BUG` or an `EPIC`. An epic groups the others: it belongs to no other epic and to no
sprint, which the domain, the endpoint and a check constraint all hold to. When an epic is archived, or turned into
something else, its tasks go on without one.

A link says that one task `BLOCKS`, `DUPLICATES` or `RELATES_TO` another of the same project. It is stored once and
read from both ends; `outward` tells which end is asking.

## Sprints

A sprint is `PLANNED`, then `ACTIVE`, then `COMPLETED`. A project runs one at a time, which a partial unique index
guarantees when two people start one at once.

- **Starting** a sprint records the story points it holds: what the team committed to.
- **Completing** it records what it held and what of it was finished, then moves the unfinished tasks to the backlog or
  to the next sprint. The record is kept because the tasks move on, and the velocity of past sprints must not change
  with them.
- **Deleting** is for planned sprints only; their tasks return to the backlog.

## Reports

| Report                             | Read from                                                                       |
|------------------------------------|---------------------------------------------------------------------------------|
| `GET /tasks/project/{id}/summary`  | the active tasks: by status, priority, type and person, epics, and twelve weeks |
| `GET /tasks/project/{id}/sprints`  | each sprint's commitment and outcome: the velocity                              |
| `GET /tasks/sprints/{id}/burndown` | what the sprint holds, less what was finished by the end of each day            |
| `GET /tasks/project/{id}/worklog`  | the work logged in a period, with its totals by person and day                  |
| `GET /tasks/assigned-to-me`        | the caller's unfinished tasks in every project they may read, a page at a time  |

- **A report counts only what its reader may see:** a task restricted to a role, and a hidden entry of the work log, are
  left out of the numbers as they are of the lists.
- **An epic is not counted as work,** only the tasks in it.
- **The days of a report are days in UTC.**
- **A burndown does not record when a task was added to a sprint:** one added later counts from the first day.
