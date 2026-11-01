## Scope

These instructions apply to the entire repository unless overridden by a
nested AGENTS.md.

## Environment

- Supported platform: Android

## Build and run

## Change discipline

- Prefer minimal, local changes over broad refactoring.
- Preserve existing public interfaces unless the task explicitly requires
  changing them.
- Do not rename API fields without updating both backend and frontend.
- Do not silently change established behavior while fixing an unrelated bug.
- Make changes minimally invasively and preserve the existing control flow
  unless it is itself the source of the defect.
- When explaining code changes, state exactly what must be added, replaced,
  or removed.
- Prefer explicit invariants and standard library facilities over custom
  helper abstractions.

## Code conventions

- Comments should explain why a decision exists, not restate the code.
- Use comments only with // and not /**/
