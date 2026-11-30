---
name: design-workflow
description: "Anti-AI-generic design guidelines. Use when creating UI prototypes, reviewing designs for generic AI patterns, or setting up a project design system."
allowed_tools:
  - Read
  - Write
  - Edit
  - Glob
  - Grep
metadata:
  version: "0.1.0"
  last-reviewed: "2026-11-30"
---

# Design Workflow Skill

Guidelines for making UI designs that don't look AI-generated. These rules apply to any design work — prototypes, design docs, or UI code.

## What This Skill Does

1. Teaches how to avoid "generic AI" design patterns
2. Provides a checklist for design quality
3. Guides component-by-component design approach
4. Sets prototype quality standards

## Rule 1: Use the Existing Design System

**NEVER invent new colors, fonts, or spacing.** Always use what the project defines.

### What to Read FIRST
1. `app/src/main/java/com/harimu/app/core/design/` — the real token/theme
   source for HariMu: `Tokens.kt` (layout, spacing, touch-target tokens),
   `Theme.kt` (`HariMuThemeTokens`, `HariMuColors`), and the component files
   (`DesignSurfaces.kt`, `DesignInputsAndActions.kt`, …). There is no
   `.planning/design-config.md` in this repo — do not look for it.
2. `docs/DESIGN-SYSTEM.md` — the master UI/UX specification (design
   personality, anti-slop rules, token usage).
3. Existing components in the codebase — match their patterns.

### Key Points
- Use EXACT token values from the project palette (not Tailwind defaults like `bg-blue-500`)
- Use the project's font — don't swap in Inter, Poppins, or Space Grotesk
- Use the project's border radius and shadow values
- Reference theme tokens (`HariMuThemeTokens`, `MaterialTheme.colorScheme`) — don't hardcode hex values or CSS variables

---

## Rule 2: Avoid Generic AI Patterns

These patterns scream "AI made this" — avoid them ALL:

### Colors
- Don't use colors outside the project palette
- No random purple/violet gradients (the #1 AI cliche)
- No neon colors or rainbow gradients
- No gray-on-gray with no accent color
- Use the project's accent color — that's what makes it unique

### Layout
- No centered-everything-with-max-width-on-every-section
- No hero with a giant gradient blob behind text
- No three-column feature cards with icons that all look the same
- No 50/50 split with image on right, text on left (for every section)
- Break the grid sometimes — asymmetry is more interesting

### Typography
- No single font size for everything
- Create clear hierarchy: big headings, medium subheads, small body
- Use font weight contrast
- Don't center-align long text blocks

### Components
- No rounded rectangles that all look identical
- Give cards visual variety — different sizes, featured vs normal
- Buttons should have clear primary/secondary/ghost hierarchy
- Don't use icons for everything — sometimes text is better

### Copy
- No generic marketing fluff ("Unlock your potential", "Take it to the next level")
- Be specific — use real feature names and real numbers
- Match the tone from the design personality in `docs/DESIGN-SYSTEM.md`

---

## Rule 3: Design Component by Component

Don't design a whole page at once. Build pieces, then compose.

### Order of Work
1. **Design tokens** — Confirm colors, fonts, spacing from existing theme files
2. **Base components** — Button, Card, Badge, Input (small, isolated)
3. **Composite components** — Nav bar, Sidebar, Hero section, Feature card
4. **Full screens** — Compose components into pages
5. **States** — Add loading, empty, error states to each component
6. **Responsive** — Adjust each screen for mobile/tablet/desktop

---

## Rule 4: Use Visual References

When references are given:
1. Study what makes it look good (layout, color, typography, whitespace)
2. Take inspiration, don't copy — match the quality level, not the exact layout
3. Apply to the project's design system

When NO references are given:
- Check the reference screens in `docs/DESIGN-SYSTEM.md` and the existing
  components in `core/design/`
- Focus on whitespace — more space = more premium
- Use accent color sparingly — max 10-15% of the screen
- Make one thing big and bold per section (hierarchy)

---

## Rule 5: Prototype Quality Standards

### Must Have
- Exact colors from the project theme files
- Real fonts loaded
- Proper spacing (not random padding everywhere)
- Real content (not "Lorem ipsum")
- All states visible (loading, empty, error, success)
- Responsive: works at 375px, 768px, 1440px (web prototypes); for HariMu
  (Jetpack Compose) the equivalent is adaptive layouts by window size class
  — compact / medium / expanded (the app shell uses `NavigationBar` on
  compact and `NavigationRail` when the width size class is not compact (≥600dp) or the height is compact (landscape), see
  `navigation/HariMuAppShell.kt`) — with a minimum 48dp touch target
  (`Tokens.kt`: `minTouchTarget: 48.dp`) and Material 3 components.

### Must NOT Have
- Placeholder images or stock photo URLs
- Default Tailwind colors (web prototypes) / hardcoded hex colors (Compose —
  use theme tokens instead)
- Missing hover/focus states (web prototypes); for Compose: missing focus
  states for keyboard/TV/D-pad traversal — there is no hover on touch
  screens
- Broken layout at any viewport / window size class
- Text that's hard to read (check contrast)

---

## Review & Checklists

> See [checklists.md](checklists.md) for the self-check, critic review checklists, and design-implementation mismatch troubleshooting.
