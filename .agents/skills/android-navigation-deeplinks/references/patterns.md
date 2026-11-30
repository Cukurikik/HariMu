# Android Navigation Deep Links Patterns

## Selection Notes
- Category: `product`
- Best fit when the request matches the trigger language in `SKILL.md` and the implementation focus is `Handle navigation graphs, back stack behavior, app links, intents, and destination ownership for Android apps.`
- Reach for neighboring skills only after this skill has framed the main problem.

## Default Review Sequence
1. Confirm the user-visible journey, target device behavior, and failure states that matter.
2. Identify the owning screens, activities, destinations, and state holders for the flow.
3. Implement the flow with explicit loading, success, empty, and error handling.
4. Validate accessibility, configuration changes, and back-stack behavior on the real HariMu screens (Home, Catalog, Tool, Nusantara hub).
5. Escalate data, architecture, or release concerns to the specialized skills called out in the handoff notes.

## Handoff Shortlist
- `android-permissions-activity-results`
- `android-testing`
