# Problems

The kinds of problem the API answers with. The `type` of a problem document (RFC 9457) is the address of its section
here, its `title` is the heading, and its `code` is the key of the text a client shows:
[Architecture: A refusal names its kind](architecture.md#a-refusal-names-its-kind).

A refusal that says no more than its status, such as a path that leads nowhere or a missing permission, has no
section: its type is `about:blank`, and the status says it all.

An address here is part of the API: a heading is never changed once released.

## Csrf token invalid

**Status 403**, code `common.csrfTokenInvalid`. The request changes something, came with a session cookie and lacks
the token that proves its page sent it. Read `GET /auth/csrf` and send the token in its header.

## File content type not allowed

**Status 400**, code `file.contentTypeNotAllowed`. Files of this type are not taken for this use. Send a file of
another type.

## File not available

**Status 409**, code `file.notAvailable`. The file is not uploaded and confirmed yet. Confirm the upload first.

## File not found

**Status 404**, code `file.notFound`. There is no such file, or there is none any more. Read the resource the file
belongs to again and use an identifier from there.

## File object missing in storage

**Status 409**, code `file.objectMissingInStorage`. The upload was confirmed, but the storage has no such file. Upload
the file again.

## File too large

**Status 400**, code `file.tooLarge`. The file is larger than its use allows. Send a smaller one.

## File upload not pending

**Status 409**, code `file.uploadNotPending`. The upload was confirmed before. Nothing is left to do.

## Language not supported

**Status 400**, code `common.languageNotSupported`. The application is not translated into this language. Use one of
the languages the API lists.

## Mail delivery failed

**Status 502**, code `mail.delivery.failed`. The mail server did not take the message. Send the same request later.

## Mail template unknown

**Status 400**, code `mail.template.unknown`. There is no template of this name. Use a name the description of the API
lists.

## Notification not found

**Status 404**, code `notification.notFound`. There is no such notification, or there is none any more. Read the list
of notifications again and use an identifier from there.

## Permission not found

**Status 404**, code `iam.permission.notFound`. There is no such permission, or there is none any more. Read the list
of permissions again and use an identifier from there.

## Permission out of scope

**Status 400**, code `iam.permission.outOfScope`. A role of this scope cannot have this permission. Use the
permissions of the scope of the role.

## Project access denied

**Status 403**, code `project.accessDenied`. The role of the person in the project does not allow this. Ask a manager
of the project.

## Project archived

**Status 409**, code `project.archived`. The project is archived, and is not changed any more. Restore the project
first.

## Project category not found

**Status 404**, code `project.category.notFound`. There is no such category, or there is none any more. Read the
categories of the project again and use an identifier from there.

## Project invitation already sent

**Status 409**, code `project.invitation.alreadySent`. The person has an invitation that waits for an answer. Wait for
it, or take it back.

## Project invitation expired

**Status 410**, code `project.invitation.expired`. The time to answer the invitation has passed. Ask for a new one.

## Project invitation not addressed to caller

**Status 403**, code `project.invitation.notAddressedToCaller`. The invitation was sent to somebody else. Sign in as
the person it was sent to.

## Project invitation not found

**Status 404**, code `project.invitation.notFound`. There is no such invitation, or there is none any more. Read the
list of invitations again and use an identifier from there.

## Project invitation not pending

**Status 409**, code `project.invitation.notPending`. The invitation has been answered before. Nothing is left to do.

## Project member already joined

**Status 409**, code `project.member.alreadyJoined`. The person is a member already. Nothing is left to do.

## Project member not found

**Status 404**, code `project.member.notFound`. There is no such member, or there is none any more. Read the members
of the project again and use an identifier from there.

## Project member owner immutable

**Status 409**, code `project.member.ownerImmutable`. The owner of the project keeps their role. Change the role of
another member.

## Project not found

**Status 404**, code `project.notFound`. There is no such project, or there is none any more. Read the list of
projects again and use an identifier from there.

## Project role not found

**Status 404**, code `project.role.notFound`. There is no such role in projects, or there is none any more. Read the
list of roles in projects again and use an identifier from there.

## Project status not found

**Status 404**, code `project.status.notFound`. There is no such status, or there is none any more. Read the statuses
of the project again and use an identifier from there.

## Project status order incomplete

**Status 400**, code `project.status.orderIncomplete`. The new order does not name each status of the project exactly
once. Read the statuses again and send them all.

## Project translation missing

**Status 400**, code `project.translation.missing`. A name is not given in every language; `missing` in the parameters
lists those that lack it. Add the missing names.

## Project type not found

**Status 404**, code `project.type.notFound`. There is no such type of project, or there is none any more. Read the
list of types again and use an identifier from there.

## Role already exists

**Status 409**, code `iam.role.alreadyExists`. A role has this name. Choose another name.

## Role is system

**Status 409**, code `iam.role.isSystem`. The role belongs to the platform. It cannot be removed; add a role of your
own instead.

## Role last unrestricted

**Status 409**, code `iam.role.lastUnrestricted`. This is the last role with every permission, without which nobody
could manage the others. Give every permission to another role first.

## Role not found

**Status 404**, code `iam.role.notFound`. There is no such role, or there is none any more. Read the list of roles
again and use an identifier from there.

## Role still assigned

**Status 409**, code `iam.role.stillAssigned`. People still have the role. Take it from them first.

## Scope unknown

**Status 400**, code `iam.scope.unknown`. There is no such scope of roles. Use a scope the description of the API
lists.

## Task access denied

**Status 403**, code `task.accessDenied`. The person may not do this to the task. Ask a manager of the project.

## Task archived

**Status 409**, code `task.archived`. The task is archived, and is not changed any more. Restore the task first.

## Task assignee not amember

**Status 400**, code `task.assignee.notAMember`. The person is not a member of the project. Choose a member, or invite
the person first.

## Task category not in project

**Status 400**, code `task.category.notInProject`. The category belongs to another project. Use a category of the
project.

## Task comment not authored by caller

**Status 403**, code `task.comment.notAuthoredByCaller`. Somebody else wrote the comment. Only its author changes it.

## Task comment not found

**Status 404**, code `task.comment.notFound`. There is no such comment, or there is none any more. Read the comments
of the task again and use an identifier from there.

## Task epic not in project

**Status 400**, code `task.epic.notInProject`. The epic belongs to another project. Use an epic of the project.

## Task epic stands alone

**Status 400**, code `task.epic.standsAlone`. An epic belongs to no other epic and to no sprint. Leave both out.

## Task link exists

**Status 409**, code `task.link.exists`. The tasks are linked that way already. Nothing is left to do.

## Task link not allowed

**Status 400**, code `task.link.notAllowed`. Only two different tasks of one project can be linked. Choose another
task.

## Task link not found

**Status 404**, code `task.link.notFound`. There is no such link, or there is none any more. Read the links of the
task again and use an identifier from there.

## Task not found

**Status 404**, code `task.notFound`. There is no such task, or there is none any more. Read the tasks of the project
again and use an identifier from there.

## Task project archived

**Status 409**, code `task.project.archived`. The project of the task is archived. Restore the project first.

## Task project not known

**Status 404**, code `task.project.notKnown`. The project does not exist, or is so new that the tasks have not heard
of it yet. Send the same request again in a moment.

## Task sprint already active

**Status 409**, code `task.sprint.alreadyActive`. Another sprint of the project is running. Complete that one first.

## Task sprint closed

**Status 409**, code `task.sprint.closed`. The sprint is completed. Use another sprint.

## Task sprint dates out of order

**Status 400**, code `task.sprint.datesOutOfOrder`. The sprint would end before it starts. Correct the dates.

## Task sprint not active

**Status 409**, code `task.sprint.notActive`. Only a running sprint can be completed. Start the sprint first.

## Task sprint not found

**Status 404**, code `task.sprint.notFound`. There is no such sprint, or there is none any more. Read the sprints of
the project again and use an identifier from there.

## Task sprint not in project

**Status 400**, code `task.sprint.notInProject`. The sprint belongs to another project. Use a sprint of the project.

## Task sprint not planned

**Status 409**, code `task.sprint.notPlanned`. The sprint has started already. Nothing is left to do.

## Task status not in project

**Status 400**, code `task.status.notInProject`. The status belongs to another project. Use a status of the project.

## Task work log description required

**Status 400**, code `task.workLog.descriptionRequired`. The project asks for a description of the work. Add one.

## Task work log invalid visibility

**Status 400**, code `task.workLog.invalidVisibility`. There is no such visibility of work. Use one the description of
the API lists.

## Task work log not authored by caller

**Status 403**, code `task.workLog.notAuthoredByCaller`. Somebody else logged the work. Only its author changes it.

## Task work log not found

**Status 404**, code `task.workLog.notFound`. There is no such entry of work, or there is none any more. Read the work
log of the task again and use an identifier from there.

## Template not found

**Status 404**, code `template.notFound`. There is no such resource, or there is none any more. Read the list it came
from again and use an identifier from there.

## Token claim missing

**Status 403**, code `common.tokenClaimMissing`. The access token does not say who the person is. Sign in again; if
that does not help, the identity provider is set up wrongly.

## Translation import duplicate key

**Status 400**, code `translation.import.duplicateKey`. A key is in the spreadsheet more than once. It is said of a
row of a rejected import, not of a whole request. Keep one of the rows.

## Translation import malformed

**Status 400**, code `translation.import.malformed`. The file cannot be read as an XLSX workbook. Export the texts,
change them in that file and send it.

## Translation import rejected

**Status 400**, code `translation.import.rejected`. The spreadsheet has errors, listed row by row, and nothing was
imported. Correct the rows and send the file again.

## Translation import wrong columns

**Status 400**, code `translation.import.wrongColumns`. The first row of the sheet does not name the columns in
`expected` of the parameters. Keep the first row of the export as it is.

## Translation key locked

**Status 409**, code `translation.key.locked`. The text is one that cannot be changed. Leave it as it is.

## Translation key not found

**Status 404**, code `translation.key.notFound`. There is no such key in the catalog, or there is none any more. Read
the catalog again and use an identifier from there.

## Translation key owned by another service

**Status 409**, code `translation.key.ownedByAnotherService`. Another service, `owner` in the parameters, declares
this key. Name the key after the service that declares it.

## Translation language not found

**Status 404**, code `translation.language.notFound`. The application is not translated into this language. Use one of
the languages the API lists.

## Translation value invalid icu pattern

**Status 400**, code `translation.value.invalidIcuPattern`. The text is not a valid ICU message; `reason` in the
parameters says why. Correct its syntax, such as an unclosed brace.

## Translation value not found

**Status 404**, code `translation.value.notFound`. The key has no changed text in this language. Nothing is left to
remove.

## Translation value required

**Status 400**, code `validation.translation.valueRequired`. The new text is empty. Send a text, or remove the change
to return to the default one.

## Translation value unknown arguments

**Status 400**, code `translation.value.unknownArguments`. The text uses arguments its message is not given; `reason`
in the parameters names them. Use only the arguments of the default text.

## User already exists

**Status 409**, code `iam.user.alreadyExists`. An account has this email address. Use the account there is.

## User not found

**Status 404**, code `iam.user.notFound`. There is no such user, or there is none any more. Read the list of users
again and use an identifier from there.

## User version mismatch

**Status 412**, code `iam.user.versionMismatch`. The user has changed since the version in `If-Match` was read. Read
it again and decide whether the change still holds.

## Validation failed

**Status 400**, code `common.validationFailed`. Fields of the request are not valid; `fields` names each with the key
of its text. Correct those fields and send the request again.

## Version mismatch

**Status 412**, code `common.versionMismatch`. The entry has changed since the version in `If-Match` was read. Read it
again and decide whether the change still holds.
