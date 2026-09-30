# Agent instructions

Read `CLAUDE.md` and the workspace instructions in `C:\mc\CLAUDE.md` before changing this project.

## Subagents

Work inline by default. Delegate only when multiple independent tasks need to be done concurrently.
Do not delegate a single change merely to separate planning, implementation, and review.

Use only `gpt-6-sol` for subagents, with reasoning effort no higher than `high`. This overrides any older conflicting model or effort instructions.

## Change workflow

- Before each change, record a concise plan covering its goal, files in scope, validation, and intended commit.

## Git

- Name branches for the work, such as `feat/over-cap-extraction-ritual` or `fix/altar-layout`. Never use the `codex/` prefix.
- Use the repository's configured user identity for commits. Do not credit the assistant in commit messages, trailers, pull request titles or descriptions, or merge messages. Do not add `Co-Authored-By` or generated-by attribution.
