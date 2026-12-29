# shared-translation

The reader of translation files and the ICU renderer, shared by every service.

Depends on ICU4J, Jackson and the Kotlin standard library, and nothing else. It is referenced by
application layers, which must stay framework-free.

Why ICU4J and not `java.text.MessageFormat` is in [Translations](../docs/mechanisms/translations.md).

## What lives here

| Type                   | Role                                                                          |
|------------------------|-------------------------------------------------------------------------------|
| `translationCatalogue` | Reads the keys and defaults of a service from `i18n/<folder>/<language>.json` |
| `IcuPatternValidator`  | Refuses a pattern that will not compile, at start-up and at save              |
| `MessageResolver`      | Renders a key; a missing one renders as the key itself                        |
| `TranslationSnapshot`  | An immutable set for one language, with the version served as an ETag         |

A key written twice in a file fails at start-up, as the second would silently win.
