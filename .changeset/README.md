# Changesets

One markdown file per user-facing change. The Release workflow collects
them into a single `Version Packages` PR that bumps `mod_version` in
`gradle.properties` and prepends to `CHANGELOG.md`. Merging that PR
publishes a tag and a GitHub Release with jars.

## Writing one

Create `.changeset/<anything>.md` (typically a short random name):

```md
---
minor
---
Fix islands floating one block too high
```

First line of the front matter is the bump type: `patch`, `minor`, or
`major`. Rest of the file is the changelog entry, one line.

Multiple files in one release: highest bump wins, entries are listed
in the order you list them in the PR.

## Flow

1. Regular PRs include a changeset file alongside code.
2. On merge to `main`, the Release workflow opens/updates
   `chore(release): X.Y.Z`.
3. CI gates (Lint, Build) must pass on that PR too.
4. Merging the release PR tags `vX.Y.Z` and attaches jars to a
   GitHub Release built from `CHANGELOG.md`.

The very first release publishes the base version in
`gradle.properties` as-is (`1.0-SNAPSHOT` becomes `1.0.0`): bump
types only matter after the first release.
