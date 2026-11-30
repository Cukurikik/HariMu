---
name: "android-navigation-deeplinks"
description: "Handle navigation graphs, back stack behavior, app links, intents, and destination ownership for Android apps."
metadata:
  version: "0.1.0"
  category: "product"
  tags: ["android", "navigation", "deeplinks", "back-stack"]
  triggers:
    include: ["android navigation graph", "deep link into android app", "back stack issue in compose nav", "intent route android screen", "app links setup android"]
    exclude: ["compose recomposition only", "room schema only", "gradle version bump only"]
  test_targets: ["app/src/main/java/com/harimu/app/navigation/HariMuNavigator.kt", "app/src/main/java/com/harimu/app/navigation/TopLevelDestination.kt", "app/src/main/java/com/harimu/app/MainActivity.kt", "app/src/test/java/com/harimu/app/HariMuUiAndNavigationTest.kt"]
---
# Android Navigation Deep Links

## When To Use
- Use this skill when the request is about: android navigation graph, deep link into android app, back stack issue in compose nav.
- Primary outcome: Handle navigation graphs, back stack behavior, app links, intents, and destination ownership for Android apps.
- Handoff skills when the scope expands:
- `android-permissions-activity-results`
- `android-testing`

## HariMu navigation (verified against the app)

HariMu uses type-safe Navigation Compose routes defined in
`MainActivity.kt` (`@Serializable` route classes/objects) and driven from
`navigation/` (`HariMuNavigator.kt`, `TopLevelDestination.kt`,
`HariMuAppShell.kt`):

- Top-level destinations: `HomeRoute`, `CatalogRoute(groupName)`,
  `FavoritesRoute`, `HistoryRoute`, `SettingsRoute`; `NusantaraRoute` is a
  route (opened from the Nusantara group card on Home), not a tab.
- Detail/studio routes: `ToolRoute(toolId, jobId)`, `PdfStudioRoute`,
  `UniversalConverterRoute`, `VideoEditorRoute`, `AudioStudioRoute`,
  `ImageMatrixRoute`, `PrayerTimesRoute`, `AreaLookupRoute`,
  `EarthquakeRoute`, `BmkgWeatherRoute`, and others in `MainActivity.kt`.
- Top-level navigation uses the canonical pattern in
  `HariMuNavigator.navigateToTopLevel`: `popUpTo(graph.findStartDestination().id)
  { saveState = true }` + `launchSingleTop` + `restoreState`, so switching
  tabs never stacks entries and Back from any tab returns to Home.
- The app's only deep link is `harimu://oauth` (OAuth PKCE redirect for
  Google Drive / Dropbox), declared in `app/src/main/AndroidManifest.xml`
  and handled in `MainActivity.handleOAuthIntent` — see the parsing example
  below. There are no app links for content/tool destinations.

## Workflow
1. Confirm the user-visible journey, target device behavior, and failure states that matter.
2. Identify the owning screens, activities, destinations, and state holders for the flow.
3. Implement the flow with explicit loading, success, empty, and error handling.
4. Validate accessibility, configuration changes, and back-stack behavior on
   the real HariMu screens (Home, Catalog, Tool, Nusantara hub), not in a
   showcase app — there is none in this repo.
5. Escalate data, architecture, or release concerns to the specialized skills called out in the handoff notes.

## Guardrails
- Treat loading, empty, error, offline, and permission-denied states as first-class UI states.
- Do not hide navigation or permission side effects inside reusable UI components.
- Prefer lifecycle-aware APIs over manual callback chains.
- Keep deep links, intents, and permission prompts testable and observable.

## Anti-Patterns
- Assuming the happy path is enough for product flows.
- Hard-coding request codes or route strings in multiple places.
- Triggering navigation directly from repositories or network layers.
- Shipping flows without recovery UI for denied permissions or broken state.

## Remediation Examples
### Centralize route ownership
```kotlin
// HariMu's real routes (MainActivity.kt, @Serializable, type-safe):
// HomeRoute, CatalogRoute(groupName), ToolRoute(toolId, jobId),
// NusantaraRoute, PdfStudioRoute, UniversalConverterRoute, ...
// Add a route by adding one @Serializable route class and one
// composable(...) entry in the NavHost — never by a string route.
```

### Preserve expected back-stack behavior
```kotlin
// HariMuNavigator.navigateToTopLevel — the canonical top-level pattern:
navController.navigate(route) {
    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
// Re-selecting the same tab adds no entry; Back from any tab returns Home.
```

### Parse deep-link arguments in one place
```kotlin
// Deep-link input is UNTRUSTED — never require() on it (a malformed link
// must show an error state, not crash). HariMu's only deep link is
// harimu://oauth?code=...&state=... (OAuth PKCE redirect). The real
// handling (MainActivity.handleOAuthIntent + CloudConnectionsCard):
//  1. accept only scheme == "harimu" && host == "oauth", else ignore;
//  2. read code/state with getQueryParameter — both may be absent;
//  3. a missing/blank code, an "error" param, or a state that does not
//     match the stored PendingOAuth.state is an ERROR state, not a crash;
//  4. only a non-blank code with matching state is exchanged (PKCE
//     code_verifier), via OAuthCallbackBus to the Settings screen.
fun handleOAuthDeepLink(data: Uri?): OAuthResult {
    if (data?.scheme != "harimu" || data.host != "oauth") return OAuthResult.Ignored
    val error = data.getQueryParameter("error")
    if (!error.isNullOrBlank()) return OAuthResult.Error(error)
    val code = data.getQueryParameter("code")
    val state = data.getQueryParameter("state").orEmpty()
    if (code.isNullOrBlank()) return OAuthResult.Error("missing_code")
    if (state != expectedState) return OAuthResult.Error("state_mismatch")
    return OAuthResult.Code(code)
}
```

## Examples
### Happy path
- Scenario: Navigate between HariMu's real top-level destinations and into a tool detail destination.
- Command: `gradle :app:testDebugUnitTest --tests "com.harimu.app.HariMuUiAndNavigationTest"`

### Edge case
- Scenario: Verify the back-stack pattern (tab re-selection adds no entry; Back returns Home) and the `harimu://oauth` intent filter are present in the real code.
- Command: `rg -n "navigateToTopLevel|popUpTo|launchSingleTop" app/src/main/java/com/harimu/app/navigation/HariMuNavigator.kt`

### Failure recovery
- Scenario: Verify the OAuth deep link is declared and its error/state-mismatch handling exists, so a malformed link lands in an error state instead of crashing.
- Command: `rg -n "harimu|OAuthCallbackBus" app/src/main/AndroidManifest.xml app/src/main/java/com/harimu/app/MainActivity.kt app/src/main/java/com/harimu/app/feature/settings/CloudConnectionsCard.kt`

## Done Checklist
- The implementation path is explicit, minimal, and tied to the right Android surface.
- Relevant example commands and benchmark prompts have been exercised or updated.
- Handoffs to adjacent skills are documented when the request crosses boundaries.
- Official references cover the chosen pattern and the main migration or troubleshooting path.

## Official References
- [https://developer.android.com/guide/navigation](https://developer.android.com/guide/navigation)
- [https://developer.android.com/guide/navigation/design](https://developer.android.com/guide/navigation/design)
- [https://developer.android.com/training/app-links](https://developer.android.com/training/app-links)
- [https://developer.android.com/guide/components/intents-filters](https://developer.android.com/guide/components/intents-filters)
