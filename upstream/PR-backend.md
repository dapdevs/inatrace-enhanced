# Fix clean install and null safety in the Beyco export

Two independent fixes, both small.

## 1 · Base data is never seeded on a clean install

`JpaMigrationResolver` builds its `Scanner` with Flyway's default locations instead of the
`location` currently being iterated. As a result the `JpaMigration` classes are never resolved
and the base data is never seeded.

It fails silently: there is no error, the database simply comes up empty.

```java
new FluentConfiguration(classLoader)
    .encoding(StandardCharsets.UTF_8)
    .locations(location.getDescriptor())   // ← added
```

## 2 · The Beyco export fails for a facility without a complete address

When composing the address, the code filters the null strings but never checks that the address
itself exists:

```java
Stream.of(
    stockOrder.getFacility().getFacilityLocation().getAddress().getAddress(),
    …
).filter(s -> s != null && !s.isEmpty())
```

The guard is on the leaf and not on the branch, so a facility without a complete address makes
the export throw a `NullPointerException`. Further down in the same file the producer's address
**is** checked, so the file is inconsistent with itself.

The patch resolves the location once, checking every link in the chain, and leaves the fields
unset when the data is not there instead of failing.

## Related, reported separately

The twenty `V2023_*` SQL migrations that `DROP` columns and tables the current entities no
longer declare also prevent a clean install. We neutralised them locally, but disabling
migrations could break existing installations that depend on them, so the decision belongs to
whoever knows the deployment history. Reported as an issue rather than patched here.
