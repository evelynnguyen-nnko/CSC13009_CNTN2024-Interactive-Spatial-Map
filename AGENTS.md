# Floréa project instructions

- Read `docs/De_thi_giua_ky_CNTN2024.md` before project work. It is the authoritative exam specification; preserve it verbatim.
- Use `docs/project-brief.md` for product direction. Accepted implementation choices and progress are in `docs/implementation-plan.md` and `docs/technical-architecture.md`.
- The student prioritizes mobile knowledge and a working, attractive app. Keep planning short and architecture practical; avoid unrelated process, backend, routing and frameworks.
- Native Android Java + XML + one Custom View Canvas. Never replace map objects with individual Views or a floor-plan bitmap.
- Exactly 180 interactive stores; separate data, shared UI state and rendering. Preserve selection/favorites on rotation. Verify gestures and inverse coordinates in later phases.
- User finalized Katy Mills revision 4 with the existing geographic zones on 2026-11-29; Phase 1 checkpoint ff675ce was committed/pushed. Phase 2 Canvas/core and Phase 3 functional UI/shared state are implemented and verified (24 JVM + 11 Android tests). Stop for review after Phase 3 before Phase 4 polish; do not start Phase 4 without user direction.
- Geometry should vary in size and include simple polygons; use the actual shape for both drawing and hit-testing.
- Preserve the approved Katy Mills revision 4 geometry and geographic zones; no functional re-zoning unless requested. Keep 180 tenant IDs/names/categories/statuses, category palette, typography and Florea identity. Phase 3 follows exam/brief and the four draft screenshots; no backend/pathfinding/unrelated features.
- Keep all references, draft renders, previews and heavy evidence under ignored `ref/` or `artifacts/`; do not stage images/PDFs/previews. Keep only runtime JSON and necessary lightweight source/documentation in Git. Do not rewrite existing Git history.
- Vietnamese communication/documentation; English application UI, code and commit messages.
- Conventional commits with phase scopes: `chore(p0): ...`, `docs(p0): ...`, `feat(p1): ...`, `feat(p3): ...`. Commit only when a whole phase is finalized, or when explicitly asked. No commits for individual fixes/tests/docs/review iterations. The user authorized including the pending pinch-out review fix in the finalized Phase 1 checkpoint. Never invent or rewrite history without instruction.
- Keep README AI usage and test evidence truthful. An APK build does not prove touch behavior or rotation has been tested. The student owns the demo video.
