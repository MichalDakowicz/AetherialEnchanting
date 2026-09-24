# Agent instructions

Read `CLAUDE.md` and the workspace instructions in `C:\mc\CLAUDE.md` before changing this project.

## Change workflow

- Before each change, record a concise plan covering its goal, files in scope, validation, and intended commit.
- Delegate every implementation change to a narrowly scoped `gpt-6-luna` subagent at reasoning effort `max`.
- The main agent reviews the diff and verification results before accepting the work.

## Git

- Name branches for the work, such as `feat/over-cap-extraction-ritual` or `fix/altar-layout`. Never use the `codex/` prefix.
- Use the repository's configured user identity for commits. Do not credit the assistant in commit messages, trailers, pull request titles or descriptions, or merge messages. Do not add `Co-Authored-By` or generated-by attribution.
