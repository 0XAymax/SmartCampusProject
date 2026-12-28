# Repository instructions

At the start of a fresh task, read `../project-context/PROJECT.md` and `../project-context/work/CURRENT_TASK.md` first. Then read `../project-context/ARCHITECTURE.md`, `../project-context/API_CONTRACTS.md`, and the relevant files in `../project-context/features/` for the area being changed. Check `../project-context/work/CHANGELOG.md` when recent context matters. Read `SMARTCAMPUS.md` for the product vision and proposed design when relevant.

The running implementation, migrations, and tests are the source of truth for current behavior. Verify the relevant code before relying on these summaries; if documentation disagrees with the code, correct the documentation unless the task explicitly calls for changing behavior. Clearly distinguish implemented behavior from future proposals, and do not assume a proposed table, endpoint, or policy exists.

When a change affects behavior, architecture, API contracts, or implementation status, update the relevant context files in the same task. Keep the changelog concise and record meaningful changes; update `CURRENT_TASK.md` when work needs a handoff, and clear stale task details when it is complete. Do not record credentials, tokens, or private `.env` contents.
