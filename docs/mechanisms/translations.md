# Translations

Three different things get called "translation" in this system, and they work differently.

| Kind                                       | Owner                      | Storage                                 | Missing value renders as           |
|--------------------------------------------|----------------------------|-----------------------------------------|------------------------------------|
| Interface texts and system messages        | code declares, admin edits | `translation-service`                   | **the key itself**                 |
| Data labels (project categories, statuses) | the user who typed them    | the owning service                      | the language the author did write  |
| Mail bodies and subjects                   | code                       | `mail-service` templates, producer code | nothing — English is the only text |

## Two tracks: who renders the text

The split above decides **where** a string becomes readable, and the two halves never mix.

| Track           | Response carries         | Rendered by | Language comes from              |
|-----------------|--------------------------|-------------|----------------------------------|
| System messages | a key and its parameters | the client  | whatever the client is set to    |
| Data labels     | finished text            | the server  | `Accept-Language` on the request |

A system message is a contract: `{"code": "project.invitation.expired", "params": {}}` names a condition, and the
condition is the same in every language. Rendering it at the edge means one catalog serves the web client, a future
mobile client and a support tool alike, and a corrected wording reaches all of them without a redeployment.

A data label has no key — a category is a UUID somebody named — so there is nothing for a client to look up. The server
resolves it against `Accept-Language` and returns an object with the `name`, already readable, and the
`language` it is in, as a name missing in the language asked for comes in another one:

```json
{ "status": { "id": "...", "name": "In progress", "language": "en", "color": "#0000ff" } }
```

The `language` stands for every translated text of its object, the name and the description, so it needs no prefix.
Categories, statuses, roles and project types are all returned so.

Who reads gets one language, who edits gets every one. A form is loaded from its own address, such as
`GET /projects/{projectId}/form`, where each category and status also has its `translations`, a list of objects with
their `language`; the answer to a create or an update has the same shape, and the request sends the same list:

```json
{
  "id": "...",
  "name": "In progress",
  "language": "en",
  "color": "#0000ff",
  "translations": [
    { "language": "pl", "name": "W toku" },
    { "language": "en", "name": "In progress" }
  ]
}
```

> [!WARNING]
>
> A service that starts returning finished sentences for system messages breaks this. The client then has no key to
> branch on, and the response language is fixed at whatever the server guessed.

## Why a missing key renders as the key

Not a fallback. A fallback substitutes another language and the reader assumes the text is finished. A bare
`project.memberRemoved` on screen is the opposite: visible, greppable, impossible to miss in review, and it names
exactly what has to be fixed.

Throwing instead would take a page down over one absent string. The pattern itself is checked before it is stored, so
what survives to render is an *absent* key, not a malformed one.

Data labels are the one exception, and for a concrete reason: a category is identified by a UUID, so there is no key to
print. `a3f2e1b4-…` on screen names nothing. The read returns what the author did write and the response reports which
language that is, so the client can mark it.

## Ownership

**Code owns the keys. Administrators own the text.**

Each service ships its keys in files, one per language, `i18n/<folder>/<language>.json`:

```json
{
  "project.memberCount": "{count, plural, one{# member} other{# members}}"
}
```

`translationCatalogue` in `shared-translation` reads them, given the name of the service and of the folder:

```kotlin
translationCatalogue(sourceService = "project-management-service", folder = "project")
```

The files hold text only, so a translator can work on them without reading Kotlin. The folder keeps modules that share a
classpath apart, such as `project` and `task`.

At start-up the service registers this with `translation-service`. Registration runs off the
start-up thread and retries every `application.translation.client.registration-retry-interval` until it is
accepted, so boot order does not matter: a key that never registered renders as the key itself to
every reader, which is too visible a failure to leave until the next restart.

Registration is additive: it inserts new keys and refreshes shipped defaults, and **never touches
an override**.

That is why `default_value` and `override_value` are two columns. One column written by both sides would mean every
redeploy silently reverts somebody's correction — the single most likely way an editable-translations feature turns into
a liability.

### One language is enough

The contract between the code and an administrator:

- the code owns the keys, and ships each with a text in at least one of the supported languages;
- a locked text must be there in every supported language, as nobody could fill in a missing one;
- an administrator gives the texts of the other supported languages, and may reword any that is not locked;
- a key or a language is added only in the code, never through the page or an import.

A key needs a default in one language only. A catalog with a key that has none, or a blank one, is refused whole. A
reader of the other sees the key until an administrator fills the text in, on the translations page, which marks it and
can list only the missing ones, or by an import. Each language is a row of its own, so a text filled in or reworded in
one does not stop the other from following its default.

There is no API to create or delete a key. Deleting one would leave the emitting code with nothing to render; creating
one would produce a key nothing ever asks for. A key taken out of the code is dropped by a migration of
translation-service, as registration only adds and refreshes.

### Outdated overrides

An override keeps the default it was written against, in `overridden_default`. When the service ships another one, the
override still wins, but it is outdated: it may say what is no longer true, such as "Delete the account" where the
application now deactivates it. The translations page shows the old default and the new one, and the administrator
decides:

- to keep the override, by saving the same text again, which is then written against the new default;
- to take the new default, by dropping the override.

An override equal to its default is none, so a new default that says the same as the override ends it. A text filled in
where the language had no default is outdated once the service ships one. Overrides made before the column existed count
from the default they had then, so they become outdated only with the next change of it.

### Texts nobody edits

A key can be declared `locked`: its text then changes only with the code. The terms of use, the privacy policy and
their date, `interface.legal.*`, are locked, since their wording goes through a review and a date of its own.

`TranslationKey.override` and dropping an override refuse a locked key for everyone, `ADMIN` included, with `409` and
`translation.key.locked`; an imported spreadsheet that changes one is refused. The key's
`locked` flag is part of what the administration API returns, so a client shows the text for reading only. A key locked
after it was overridden loses the override when its service next registers it. As nobody could fill one in, a test of
the build fails when a locked text is missing in a language.

### Where `common.*` lives

Declared once, in `translation-service`, not in every service. Registration refuses a key another service already owns —
deliberately, since two contexts claiming the same message means whichever deploys last silently wins. Every service
declaring its own `common.versionMismatch` would hit exactly that rule, so the platform catalog owns the platform's
keys.

### Where `interface.*` lives

The labels, titles and hints of the web interface belong to no bounded context, so no service that emits messages can
declare them. `translation-service` ships them as a catalog of their own, `interface`, in `i18n/interface/pl.json`
and `en.json`. A key may be in one of the files only: see
[one language is enough](#one-language-is-enough). The interface holds no text itself, so an administrator can correct
every word it shows, and a new label is released with this service before the interface that uses it.

### Registration failure does not stop a service

A catalog that could not be published is a degraded state: clients use whatever the catalog already holds, and a
genuinely missing key renders as the key. Refusing to start would mean a brief `translation-service` outage takes every
service down with it. The service keeps retrying while it runs.

## E-mail is written in English

Every message this platform sends reads in English, and the wording lives with the template that
renders it rather than with the service that asked for the message: a producer names *which*
message to send, and `mail-service` owns how it reads. That is why `mail-requested` carries a
template name and its variables, and no subject line.

Localization stops at the screen. The interface — in-app notifications included — is rendered from
this catalog in whichever language the reader has selected, carried on every request as `Accept-Language`.
An e-mail has no request and no reader present to ask, so it does not try to guess one.

## Languages

Seeded from code, same as keys. A language is data, never an enum: with a fixed set of constants every translatable
aggregate would owe a value for each one, so adding a language would invalidate every stored row and the next write to
it would throw.

A tag is a `LanguageTag` value class: BCP 47, normalized to lower case. Normalization is not cosmetic — without it
`pl`, `PL` and `pl-PL` become three languages nobody ever reconciles.

Completeness of a *submitted* label is enforced in the application layer against the seeded catalog, so a caller still
cannot save a category naming itself in only one of the configured languages.

## ICU, and why not `java.text.MessageFormat`

`MessageFormat` has no CLDR plural rules, so Polish `one/few/many/other` — "1 zadanie",
"3 zadania", "5 zadań" — is not expressible. `shared-translation` checks patterns with **ICU4J**, and the front end
renders them with FormatJS `intl-messageformat` for the same reason.

Patterns are validated by one rule, `IcuPatternValidator`, wherever a text enters:

| When                               | On failure                                             |
|------------------------------------|--------------------------------------------------------|
| a service reads its files          | the service does not start                             |
| `translation-service` registers it | the registration is refused, and nothing is stored     |
| an administrator saves a text      | `translation.value.invalidIcuPattern`, with the reason |
| a spreadsheet is imported          | nothing is imported, and every error is listed         |

The rule is the syntax and the plural forms. A plural must have every form its language has, `one`, `few`, `many` and
`other` in Polish, `one` and `other` in English, and no other, so a missing `many` or a misspelled `fwe` is refused;
`other` alone is enough where the wording does not depend on the number. An unbalanced brace in
`{count, plural, one{…}` would not fail quietly — it would throw at render time, in the middle of a page nobody was
editing.

An administrator's text may use only the arguments of the shipped defaults of its key, as nobody fills in another one
and the reader would see `{limit}`; the refusal is `translation.value.unknownArguments`. The defaults of all languages
count, since the code fills in the same arguments whatever the language, so a text in a language without a default is
checked too. Leaving one out, or changing their order, is fine: the sentence is still correct. Whether it still says
enough is for the person who writes it, as no check can tell.

## The public endpoint

`GET /translations/{language}` is unauthenticated and revalidated. Unauthenticated because the login screen needs its
labels before anybody has a token; revalidated because every application start in every tab fetches it: with an `ETag`
and `Cache-Control: no-cache` a browser asks each time whether the texts have changed, so a correction is seen at the
next start, and gets an empty `304` when they have not. The body holds the `language` and its `entries`, the texts by
their keys; the version is only in the `ETag`.

The ETag is `MAX(updated_at)` for the language — cheaper than hashing the set, and monotonic:
any write moves it, so a client holding the current marker is holding the current translations.

`GET /translations/languages` exists so that no other component has to compile its own list; it answers with the
languages actually seeded, in `items`.

## The language header

The client states its language in **`Accept-Language`**, the header HTTP has for it, with the language picked in the
interface as its value: `pl` or `en`. The Fetch standard lets a script set it, and counts it among the CORS-safelisted
request headers, so no header of our own is needed.

Each service that resolves text narrows the header to the languages it has with an `AcceptHeaderLocaleResolver`, and a
controller takes the result as its `Locale`. A request without the header, or with languages none of which is
supported, is answered in the default language, Polish. A client without an interface, such as `curl` or a script, is
served the same way.

## Key naming

A key is written in camelCase, its parts joined by dots, as in `interface.workLog.notFound`. The value of an enumeration
stands in a key as the code writes it, as in `interface.notifications.types.TASK_ASSIGNED`. A renamed key is a new one
to the catalog, so a migration of translation-service moves the overrides to the new name.

Every key is prefixed with the context that owns it:

| Shape                    | Owner                          | Example                            |
|--------------------------|--------------------------------|------------------------------------|
| `common.*`               | platform (translation-service) | `common.versionMismatch`           |
| `<context>.*`            | that bounded context           | `project.invitation.expired`       |
| `validation.<context>.*` | that bounded context           | `validation.iam.firstNameRequired` |
| `interface.*`            | the web interface              | `interface.basic.save`             |

The prefix is what makes ownership explicit rather than accidental. An unprefixed `validation.emailRequired` is a key
two contexts will both reach for, and registration refuses the second one — so whichever deploys first claims it and the
other fails to register. The prefix removes the collision instead of resolving it by deployment order.

## Mail is outside all of this

Outgoing mail is English, and nothing in the translation machinery touches it.

| Part            | Where it comes from                                               |
|-----------------|-------------------------------------------------------------------|
| Body            | a Thymeleaf template in `mail-service/…/resources/templates`      |
| Subject         | a literal at the producer, chosen per message type                |
| Template choice | `templateName` on `MailRequestedCommand`, an `EmailTemplate` name |

`mail-service` registers its own catalog, but only for the error keys its API returns. It resolves nothing for the
messages it sends.

The reason is that no language is available at the point of sending. `MailRequestedCommand` carries no language, a
recipient record carries no preference, and the one case that needs mail most — inviting somebody who has no account
yet — has no user to ask. A translated subject needs all three: a field on the event, a preference on the recipient with
a configured default behind it, and resolution in `mail-service`, which already has `shared-translation-client` on its
classpath.

Because the subject is presentation copy rather than a domain fact, it lives at the producing adapter, not on
`NotificationType`. The enum carries only the key its in-app notification renders with.

> [!WARNING]
>
> A template name is `EmailTemplate.<NAME>`, upper case, matching the file. A producer that sends any other spelling
> gets no error at the call site: `mail-service` logs `Invalid template name` and drops the message.

## The front end

Angular offers two unrelated ways to translate, and only one of them can read a catalog that an administrator edits.

| Property              | `@angular/localize`   | `ngx-translate`             |
|-----------------------|-----------------------|-----------------------------|
| Resolved              | at build time         | at run time                 |
| ICU plurals           | built in              | needs a `TranslateCompiler` |
| Changing language     | one bundle per locale | no rebuild                  |
| Catalog from a server | not possible          | the normal case             |

`@angular/localize` compiles messages into the bundle, so the catalog is frozen at build time and an administrator's
correction would never reach anybody. The front end uses `ngx-translate` for that reason alone, and pays for it by
having to add ICU back. Its default parser substitutes `{{param}}` and does nothing else — no plural rules, no
select — so a compiler over FormatJS `intl-messageformat` is registered as the `TranslateCompiler`. Without it Polish
`few`/`many` do not work on the client and every plural collapses to one form.

The front end's loader makes one request, `GET /translations/{language}`, and gets every text it shows: its own labels
under `interface.*`, and every key a service can put in a response. It ships no text of its own, so while the
translations cannot be loaded there is nothing to render: the page says so in both languages and offers to try again.

The catalog is ICU, single brace. `{{param}}` is `ngx-translate`'s own interpolation syntax and the compiler does
not read it — under ICU `{{count}}` renders as `{5}`, braces included.

> [!NOTE]
>
> `environment.availableLanguages` is a constant list in the front end, while `GET /translations/languages` exists and
> answers the same question. A language seeded in the back end therefore needs a front-end release to become
> selectable.

## Administration

`/admin/translations/**`, behind the **global** `ADMIN` realm role — not the project-scoped policy used elsewhere.
Editing translations is not something one can be permitted inside one project and not another, so the per-project model
would be the wrong shape.

- a key comes with its `translations`, one for each seeded language: the `text` readers get, the `default_text`, whether
  it is `customized`, and the `overridden_default` of an outdated one; a text there is none of is empty
- `PUT /admin/translations/keys/{key}/languages/{language}` takes the new wording as `text`
- `status` keeps the keys that are `MISSING`, `OUTDATED` or `OVERRIDDEN` in any language; the database filters them, so
  the pages and their count hold
- an override can be dropped, reverting to what the owning service ships, without the editor needing to know the
  original text
- a locked key can be read, not changed
- `updated_by` is recorded on every override

### Spreadsheet import and export

`GET /admin/translations/export` produces an `.xlsx` with a row per key and the columns `key`, `service`,
`description`, then one column per language, headed by its tag.

**The headers are fixed, and never translated.** An import checks them before anything else, so a file exported by a
Polish reader is the same as one exported by an English reader. A file with other columns is refused with
`translation.import.wrongColumns`, which names those it must have. The service and the description are there for the
translator, and an import does not read them.

**An import takes all of the file or nothing.** Every row is checked first. When anything is wrong the answer is `400`
with `translation.import.rejected`, and its `params` list every error at once, so the file is corrected once:

```json
{
  "count": 1,
  "rejections": [
    { "row": 57, "key": "project.notFound", "language": "pl",
      "code": "validation.translation.valueRequired", "params": {} }
  ]
}
```

`row` is the number the spreadsheet shows, and `language` is `null` when the error concerns the whole row: a key that
does not exist, as both keys and languages are owned by code, or one that is in the file twice.

A text left as the catalog has it is not checked and changes nothing, a missing translation left blank included, so an
exported file can always be imported. A blank cell is an error where the language has a default, and takes the text away
where it has none; a text equal to the shipped default drops the override. A key that is not in the file keeps its
texts. The answer to an import that was taken counts the keys, `updated` and `unchanged`.

`SXSSFWorkbook` rather than `XSSFWorkbook`, since a few thousand keys times a handful of languages is a large sheet and
the streaming writer keeps only a window of rows in memory.
