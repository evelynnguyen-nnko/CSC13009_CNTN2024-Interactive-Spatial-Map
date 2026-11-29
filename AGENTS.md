# Floréa project instructions

- Read `docs/De_thi_giua_ky_CNTN2024.md` before project work. It is the authoritative exam specification; preserve it verbatim.
- Use `docs/project-brief.md` for product direction. Accepted implementation choices and progress are in `docs/implementation-plan.md` and `docs/technical-architecture.md`.
- The student prioritizes mobile knowledge and a working, attractive app. Keep planning short and architecture practical; avoid unrelated process, backend, routing and frameworks.
- Native Android Java + XML + one Custom View Canvas. Never replace map objects with individual Views or a floor-plan bitmap.
- Exactly 180 interactive stores; separate data, shared UI state and rendering. Preserve selection/favorites on rotation. Verify gestures and inverse coordinates in later phases.
- User approved floor-plan revision 3 and authorized Phase 2 on 2026-11-29. Implement Canvas/core interaction only; stop for review before Phase 3 functional UI.
- Geometry should vary in size and include simple polygons; use the actual shape for both drawing and hit-testing.
- Floor-plan revision 3 replaces the rejected polygon subdivision. Use authored orthogonal retail blocks and explicit frontage dimensions; no Voronoi/random/area-quota subdivision. Ordinary shops are rectangles; the only two L shapes are anchors around usable entrance foyers. Keep the loop legible, use connected shopping alleys, fill shared walls, and keep Garden Court compact.
- Vietnamese communication/documentation; English application UI, code and commit messages.
- Conventional commits with phase scopes: `chore(p0): ...`, `docs(p0): ...`, `feat(p1): ...`, `fix(p2): ...`. Commit actual milestones; never invent history.
- Keep README AI usage and test evidence truthful. An APK build does not prove touch behavior or rotation has been tested. The student owns the demo video.
