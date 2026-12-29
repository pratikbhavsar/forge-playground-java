# How our software factory works

Generated from `forge-policy.yaml`. Change that file by pull request; this page is its readable version.

## Gates

- A pull request can be revised at most **3** time(s) at the PR gate; after that, a person approves and finishes it, or rejects it.
- Gates can be answered by comment (`/approve`, `/revise <feedback>`, `/reject <reason>`) by people with **write** access or more.

## Checks that only a person can clear

- `arch-rules`
- `build-files`
- `contract-spec`
- `evidence`
- `independent-review`
- `judge`
- `mutation-score`
- `ontology`
- `ontology-edit`
- `owned-files`
- `rule-changes`
- `runtime-hack`
- `scope`

## Checks with a team-specific severity

- `mutation`: warn

## Mutation testing

- Surviving mutants are warnings; the score alone never blocks.

## Files only people may change

- `forge-policy.yaml` (always)
- Forge's built-in rules: the architecture tests, the ArchUnit store, `ontology.yaml`, the Maven wrapper, CI configuration
- `pom.xml`
- `.github/CODEOWNERS`

## Pull requests written by people (checked in CI)

| Check | In CI |
|---|---|
| `arch-rules` | human (an owner adds the `forge-approved` label) |
| `build-files` | warn |
| `evidence` | off |
| `ontology` | block |
| `ontology-edit` | off |
| `owned-files` | off |
| `policy` | block |
| `runtime-hack` | warn |
| `scope` | off |
| `team-docs` | block |
| `test-tampering` | warn |
| `tests` | block |
