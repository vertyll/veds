# Access policy

How project-management-service decides what a person may do with a project.

`ProjectAccessPolicy` is a pure domain service: no Spring, no repositories, no security context.
It evaluates rules in order and the first decision wins, so **deny overrides**:

1. `RESOURCE_STATE` — an archived project is frozen for everyone, including its owner
2. `OWNER_GRANT`
3. `ROLE_GRANT`, which only a member has: a project is seen by nobody else

The order is the rule. Putting `OWNER_GRANT` first would make an owner able to edit an archived
project, which is exactly what archiving is supposed to prevent.

A comment has a visibility of its own. One for the `PROJECT` is read by everybody who sees the task; one for the `TEAM`
is read by its author and by whoever holds `VIEW_TEAM_COMMENTS`, which the shipped `MANAGER` and `MEMBER` roles have and
`CLIENT` does not. To anybody else it does not exist: it is neither listed nor counted, an edit or a deletion answers
`COMMENT_NOT_FOUND`, and its `task-comment-added` event carries no excerpt.

`permissionsOf` must agree with `permits` for every subject, and a test enforces that: the front
end renders its controls from the first, so a drift would offer actions the policy then refuses.
