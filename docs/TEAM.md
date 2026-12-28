valid: using the file
# How our software factory works

Generated from `forge-policy.yaml`. Change that file by pull request; this page is its readable version.

## Gates

- A pull request can be revised at most **3** time(s) at the PR gate; after that, a person approves and finishes it, or rejects it.

## Checks that only a person can clear

- `arch-rules`
- `build-files`
- `contract-spec`
- `evidence`
- `independent-review`
- `judge`
- `mutation-score`
- `ontology`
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
