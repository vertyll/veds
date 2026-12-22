# Board query

How one board page is read in a fixed number of statements.

`TaskQueryAdapter` is why CQRS is applied here. One row needs the task, its status label, its
category labels, its assignees and its comment count. The page is one statement over the task
module's own tables, and everything else is read **for the whole page**, not per row: the links
to categories and assignees from the task module's tables, the labels and the people's names from
the project module, through `ProjectDirectoryRepository` and `UserDirectoryRepository`.

No query of the task module names a table of the project module; the adapter puts the two
together in memory. The project module loads the translations of its labels in batches
(`default_batch_fetch_size`), so a project with many labels adds a statement per batch, never one
per label.

A label missing in the requested language falls back to whatever the author wrote, reported in
`nameLanguage`. Dropping the row instead would make the chip vanish and look like a deletion.
