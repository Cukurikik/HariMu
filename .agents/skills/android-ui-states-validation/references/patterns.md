# Android UI States Validation Patterns

## Selection Notes
- Category: `product`
- Best fit when the request matches the trigger language in `SKILL.md` and the implementation focus is `Review Android UI flows for empty, loading, error, offline, and edge-case behavior before release.`
- Reach for neighboring skills only after this skill has framed the main problem.

## Default Review Sequence
1. Confirm the user-visible journey, target device behavior, and failure states that matter.
2. Identify the owning screens, activities, destinations, and state holders for the flow.
3. Review the flow's explicit loading, success, empty, and error handling (this skill reviews; it does not implement the flow).
4. Review accessibility, configuration changes, and back-stack behavior in the real HariMu screens — not in showcase apps (there are none in this repo).
5. Escalate data, architecture, or release concerns to the specialized skills called out in the handoff notes.

## Handoff Shortlist
- `android-accessibility`
- `android-testing`
