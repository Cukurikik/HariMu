# Android Navigation Deep Links Runnable Scenarios

## Happy path
- Goal: Navigate between HariMu's real top-level destinations and into a tool detail destination.
- Command: `gradle :app:testDebugUnitTest --tests "com.harimu.app.HariMuUiAndNavigationTest"`

## Edge case
- Goal: Verify the back-stack pattern (tab re-selection adds no entry; Back returns Home) and the `harimu://oauth` intent filter are present in the real code.
- Command: `rg -n "navigateToTopLevel|popUpTo|launchSingleTop" app/src/main/java/com/harimu/app/navigation/HariMuNavigator.kt`

## Failure recovery
- Goal: Verify the OAuth deep link is declared and its error/state-mismatch handling exists, so a malformed link lands in an error state instead of crashing.
- Command: `rg -n "harimu|OAuthCallbackBus" app/src/main/AndroidManifest.xml app/src/main/java/com/harimu/app/MainActivity.kt app/src/main/java/com/harimu/app/feature/settings/CloudConnectionsCard.kt`
