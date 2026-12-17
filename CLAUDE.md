# Instructions for coding agents
Read `docs/PRD.md`, `docs/DESIGN_SYSTEM.md` and `docs/ARCHITECTURE.md` before writing code.
- Kotlin and Compose only, minSdk 30.
- Theme tokens only; no hardcoded colors, radii or text sizes.
- Guard APIs above 30 with version checks.
- Build in roadmap order, one milestone at a time; stop after each and report what to test.
- A milestone is done when the project builds and tests pass; then tick it in the roadmap.
- P0 first. Do not add features that are not in the PRD without asking.
- Never commit keystores or passwords.
- Keep the README good enough for a portfolio: add screenshots once screens exist.

## Standing rules for every screen
These apply to every screen built or changed from now on. Pixels became dp and sp for Android.

1. Make every tap target at least 48dp square, with at least 8dp between neighbours.
2. Body text and text fields are at least 16sp.
3. A label sits close over its own field, fields have more space between them, and groups more again.
4. Anything that takes longer than 400ms shows progress right away.
5. No list or menu over about seven items without grouping it.
6. Text contrast is at least 4.5:1 against its background.
7. Related settings sit together in one container.
8. The most important items go first or last.
9. The app handles the complexity: smart defaults, no busywork for people.
10. Flows with steps show how close people are to done.
