# The Horizon Narrative — Design Language Specification

> **Issue:** [#877 — Design System: The Horizon Narrative](https://github.com/pedrazamiguez/split-trip/issues/877)

## 1. Creative North Star: "The Curated Expedition"

The Horizon Narrative is SplitTrip's design language — a deliberate rejection of rigid, utility-first travel interfaces in favour of an **editorial, journal-like experience**. Every screen is curated like a page from a high-end travel journal.

The aesthetic is defined by **Optimistic Kineticism**: energetic curves, sophisticated surface layering, and a sense of movement and discovery. We treat the interface not as a spreadsheet of expenses but as a destination in itself. The user's journey begins the moment they open the app.

### Brand Pillars

| Pillar | Expression |
|---|---|
| **Trust** | Deep blue primary palette (`#00478D`), anchoring every interaction in reliability |
| **Discovery** | Revitalising teal secondary (`#006874`), evoking water and exploration |
| **Warmth** | Off-white foundation surfaces (`#F9F9FF`), soft and inviting — never clinical |
| **Premium** | Tonal layering over borders, ambient shadows over hard edges, generous whitespace |
| **Welcoming** | Full-roundedness on CTAs and chips, extra-large corner radii on image cards |

---

## 2. Color Palette

The palette is rooted in **deep, trustworthy blues** (primary) and **revitalising teals** (secondary), balanced by a **warm, off-white foundation** (background). An amber tertiary adds warmth for accents.

### 2.1 Primary — Horizon Blue (Trust, Depth, Horizon)

| Role | Light | Dark | Named Constant |
|---|---|---|---|
| `primary` | `#00478D` | `#9ECAFF` | `HorizonBlue` / `HorizonBlueDark` |
| `primaryContainer` | `#005EB8` | `#00478D` | `HorizonBlueContainer` / `HorizonBlueContainerDark` |
| `onPrimary` | `#FFFFFF` | `#00315A` | `HorizonOnBlue` / `HorizonOnBlueDark` |
| `onPrimaryContainer` | `#FFFFFF` | `#D1E4FF` | `HorizonOnBlueContainer` / `HorizonOnBlueContainerDark` |

### 2.2 Secondary — Revitalising Teal (M3-derived, seed `#006874`)

| Role | Light | Dark | Named Constant |
|---|---|---|---|
| `secondary` | `#006874` | `#4FD8EB` | `HorizonTeal` / `HorizonTealDark` |
| `secondaryContainer` | `#97F0FF` | `#004F58` | `HorizonTealContainer` / `HorizonTealContainerDark` |
| `onSecondary` | `#FFFFFF` | `#00363D` | `HorizonOnTeal` / `HorizonOnTealDark` |
| `onSecondaryContainer` | `#001F24` | `#97F0FF` | `HorizonOnTealContainer` / `HorizonOnTealContainerDark` |

### 2.3 Secondary Fixed (Tone-Stable — PassportChip)

These roles are **identical in light and dark** by M3 design, used for the Passport Chip component:

| Role | Hex | Named Constant |
|---|---|---|
| `secondaryFixed` | `#97F0FF` (T90) | `HorizonSecondaryFixed` |
| `secondaryFixedDim` | `#4FD8EB` (T80) | `HorizonSecondaryFixedDim` |
| `onSecondaryFixed` | `#001F24` (T10) | `HorizonOnSecondaryFixed` |
| `onSecondaryFixedVariant` | `#004F58` (T30) | `HorizonOnSecondaryFixedVariant` |

### 2.4 Tertiary — Warm Amber

| Role | Light | Dark |
|---|---|---|
| `tertiary` | `#795900` | `#F2BF48` |
| `tertiaryContainer` | `#FFDEA0` | `#5C4000` |

### 2.5 Surfaces — Light Mode (Tonal Layering Stack)

| Level | Role | Hex | Purpose |
|---|---|---|---|
| **0 (Foundation)** | `surface` / `background` | `#F9F9FF` | Base canvas |
| **1 (Sections)** | `surfaceContainerLow` | `#F2F3FB` | Large layout blocks, page backgrounds |
| **2 (Interaction)** | `surfaceContainer` | `#ECEDF6` | Secondary cards, grouping |
| **Step** | `surfaceContainerHigh` | `#E6E7F0` | M3-derived step |
| **Step** | `surfaceContainerHighest` | `#E1E2EA` | High-density UI elements |
| **3 (Prominence)** | `surfaceContainerLowest` | `#FFFFFF` | Primary cards that "pop" via tonal contrast |

### 2.6 Surfaces — Dark Mode (Inverted Hierarchy)

The surface stack reverses — lighter tones "lift" content from a deep, near-black foundation:

| Level | Role | Hex | Purpose |
|---|---|---|---|
| **0 (Foundation)** | `surface` / `background` | `#111318` | Deep near-black base (blue tint) |
| **1** | `surfaceContainerLow` | `#191C21` | Large layout blocks |
| **2** | `surfaceContainer` | `#1D2025` | Secondary cards |
| **Higher** | `surfaceContainerHigh` | `#282A2F` | Higher prominence |
| **Highest** | `surfaceContainerHighest` | `#32353A` | Primary cards that "pop" in dark mode |
| **Deepest** | `surfaceContainerLowest` | `#0C0E12` | Below-surface elements |

### 2.7 Text & Surface Content

| Role | Light | Dark | Rule |
|---|---|---|---|
| `onSurface` | `#191C21` | `#E2E2E9` | **Never** pure `#000000` or `#FFFFFF` |
| `onSurfaceVariant` | `#41484F` | `#C5C6D0` | Secondary text |
| `outline` | `#71787E` | `#8B9198` | Ghost border focus state |
| `outlineVariant` | `#C2C6D4` | `#44464F` | Ghost border fallback |

### 2.8 Error

| Role | Light | Dark |
|---|---|---|
| `error` | `#BA1A1A` | `#FFB4AB` |
| `errorContainer` | `#FFDAD6` | `#93000A` |
| `onError` | `#FFFFFF` | `#690005` |
| `onErrorContainer` | `#410002` | `#FFDAD6` |

### 2.9 Color Rules

- **`dynamicColor = false`** — The Horizon brand identity is always enforced; Material You wallpaper-based colors are not used.
- **No pure black text** — `onSurface` is `#191C21` (light) or `#E2E2E9` (dark) to maintain the "Premium" feel.
- **No pure white body text** — Dark mode uses soft light-grey to avoid eye strain.
- **Minimum 4.5:1 contrast ratio** — All `onSurface` / `onSurfaceVariant` text against `surfaceContainer` tiers.

> **Implementation:** `Color.kt` + `Theme.kt` in `core/design-system/.../foundation/`

---

## 3. Typography: The Dual-Voice System

Typography is a dialogue between **inspiration** and **information** — large, energetic headers capture the "dream," while clean, functional body text facilitates the "doing."

### 3.1 Plus Jakarta Sans — "Energetic Accents"

Used for **Display** and **Headline** roles. Tight letter-spacing (`-0.02em`) creates an optimistic, bold editorial feel.

| Role | Weight | Size | Line Height | Letter Spacing |
|---|---|---|---|---|
| `displayLarge` | Bold | 57 sp | 64 sp | −1.14 sp |
| `displayMedium` | Bold | 45 sp | 52 sp | −0.90 sp |
| `displaySmall` | Bold | 36 sp | 44 sp | −0.72 sp |
| `headlineLarge` | Bold | 32 sp | 40 sp | −0.64 sp |
| `headlineMedium` | Bold | 28 sp | 36 sp | −0.56 sp |
| `headlineSmall` | Bold | 24 sp | 32 sp | −0.48 sp |

### 3.2 Manrope — "Functional Grounding"

Used for **Title**, **Body**, and **Label** roles. Provides clarity for travel logistics — expense amounts, currency codes, participant names.

| Role | Weight | Size | Line Height | Letter Spacing |
|---|---|---|---|---|
| `titleLarge` | Medium | 22 sp | 28 sp | 0 sp |
| `titleMedium` | Medium | 16 sp | 24 sp | 0.15 sp |
| `titleSmall` | Medium | 14 sp | 20 sp | 0.10 sp |
| `bodyLarge` | Normal | 16 sp | 24 sp | 0.50 sp |
| `bodyMedium` | Normal | 14 sp | 20 sp | 0.25 sp |
| `bodySmall` | Normal | 12 sp | 16 sp | 0.40 sp |
| `labelLarge` | SemiBold | 14 sp | 20 sp | 0.10 sp |
| `labelMedium` | Medium | 12 sp | 16 sp | 0.50 sp |
| `labelSmall` | Medium | 11 sp | 16 sp | 0.50 sp |

### 3.3 Semantic Text Wrappers

To enforce the dual-voice system without requiring per-call-site `style`/`fontWeight` arguments, a set of **semantic text wrapper composables** is provided in `core/design-system/.../component/text/TextComponents.kt`. Each wrapper fixes the correct `TextStyle`, `FontWeight`, and default `Color` for its semantic role:

| Wrapper | Base Style | Typeface | Default Weight | Default Color |
|---|---|---|---|---|
| `ScreenTitleText` | `headlineLarge` (32 sp) | Plus Jakarta Sans | Bold | `onBackground` |
| `SectionHeadingText` | `titleMedium` (16 sp) | Manrope | Bold | `onSurface` |
| `CardTitleText` | `titleSmall` (14 sp) | Manrope | SemiBold | `onSurface` |
| `BodyText` | `bodyMedium` (14 sp) | Manrope | Normal | `onSurface` |
| `SecondaryBodyText` | `bodySmall` (12 sp) | Manrope | Normal | `onSurfaceVariant` |
| `LabelText` | `labelLarge` (14 sp) | Manrope | SemiBold | `onSurface` |
| `CaptionText` | `labelSmall` (11 sp) | Manrope | Medium | `onSurfaceVariant` |
| `AmountText` | `titleMedium` (16 sp) | Manrope | Bold | `onSurface` (overridable) |

**Semantic contract rules:**
* Callers **cannot** pass `style` or `fontWeight` — those are sealed inside each wrapper.
* An optional `color` parameter allows per-call-site overrides for semantic states (e.g., `MaterialTheme.colorScheme.error` for `AmountText` on negative balances, `MaterialTheme.colorScheme.primary` for highlighted values).
* A `maxLines` parameter is available on all wrappers for truncation. The default varies by context: `CardTitleText`, `SecondaryBodyText`, `LabelText`, `CaptionText`, and `AmountText` default to `maxLines = 1`; `ScreenTitleText`, `SectionHeadingText`, and `BodyText` default to unlimited.

**When to use each wrapper:**

| Wrapper | Typical usage |
|---|---|
| `ScreenTitleText` | Hero headline on an onboarding or empty-state screen |
| `SectionHeadingText` | Label above a group of related cards in a list |
| `CardTitleText` | Primary name/title row inside a `FlatCard` |
| `BodyText` | Descriptive copy, notes, paragraph text |
| `SecondaryBodyText` | Date, member count, status — secondary metadata |
| `LabelText` | Form field label, tab label, action label |
| `CaptionText` | Timestamp, sync status, helper text below a field |
| `AmountText` | Any monetary amount; pass `color = error` for negative balances |

**Example:**
```kotlin
// ✅ Correct — semantic wrapper with explicit error colour for negative balance
AmountText(
    text = amountFormatted,
    color = if (isNegative) MaterialTheme.colorScheme.error else Color.Unspecified,
)

// ✅ Correct — section label
SectionHeadingText(text = stringResource(R.string.balances_section_title))

// ❌ Avoid — raw Text with ad-hoc style arguments
Text(
    text = title,
    style = MaterialTheme.typography.titleMedium,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onSurface,
)
```

> **Implementation:** `TextComponents.kt` in `core/design-system/.../component/text/`

### 3.4 Tabular Numerals

All text styles include the `tnum` OpenType feature for **tabular (monospaced) numerals**. This ensures:
- Decimal separators and currency digits align vertically in lists.
- The `AnimatedAmount` rolling animation renders without layout jitter.

### 3.5 Font Licensing

Both typefaces are licensed under the **SIL Open Font License 1.1**:
- `licenses/Plus_Jakarta_Sans_OFL.txt`
- `licenses/Manrope_OFL.txt`

> **Implementation:** `Typography.kt` in `core/design-system/.../foundation/`

---

## 4. Surface Philosophy & Depth

### 4.1 The "No-Line" Rule

**Borders are a relic of the past.** In this system, 1px solid borders for sectioning are strictly prohibited. Boundaries are defined through:

- **Background shifts:** Transitioning from `surface` to `surfaceContainerLow`.
- **Tonal transitions:** Using `surfaceContainerHighest` for high-density UI elements against a `surfaceBright` background.

### 4.2 The Layering Principle

Depth is achieved by "stacking" — a `surfaceContainerLow` card placed on the off-white page background (`surface` / `background` token, `#F9F9FF`) creates a subtle tonal inset with no border needed. Cards feel grounded and slightly recessed into the page rather than floating above it as bright white panels.

```
┌─────────────────────────────────────────────┐
│  Page Background: surface (#F9F9FF)         │
│  ┌───────────────────────────────────────┐  │
│  │  FlatCard: surfaceContainerLow        │  │
│  │  (tinted inset — no border)           │  │
│  └───────────────────────────────────────┘  │
└─────────────────────────────────────────────┘
```

**Dark mode** inverts the hierarchy — lighter tones lift content from the near-black foundation:

```
┌─────────────────────────────────────────────┐
│  Page Background: surface (#111318)         │
│  ┌───────────────────────────────────────┐  │
│  │  FlatCard: surfaceContainerLow        │  │
│  │  (#191C21 — lighter pop from bg)      │  │
│  └───────────────────────────────────────┘  │
└─────────────────────────────────────────────┘
```

### 4.3 The "Ghost Border" Fallback

When a container sits on an identical colour (e.g., dark mode where tonal differences are smaller), a subtle ghost border is used:

- **Light mode:** `outlineVariant` at **15% opacity**
- **Dark mode:** `outlineVariant` at **22% opacity**
- **Never** use 100% opacity for borders — the border should whisper, not shout

In `FlatCard`, this is available via an opt-in `ghostBorder = true` parameter, reserved for edge cases only.

### 4.4 Ambient Shadows

For floating elements (FAB, navigation bar, gradient buttons), use ultra-diffused shadows that feel like ambient light rather than dark smudges:

- **Light mode:** Standard elevation shadow via `Modifier.shadow()`.
- **Dark mode:** Ambient shadows are invisible. Replace shadow-based depth with **tonal layering only**. For critical floating elements, a faint luminous glow is used.

> **Implementation:** `FlatCard.kt`, `SectionCard.kt` in `core/design-system/.../component/layout/`

#### Hero Card Shadow — `FlatCard(elevation = …)`

For hero / featured cards that need to visually "float" above the surrounding content, pass a non-zero `elevation` to `FlatCard`. The shadow is handled internally: when `elevation > 0.dp`, `FlatCard` wraps its `Surface` in an **unclipped `Box` with `Modifier.shadow()`**, ensuring the ambient shadow renders outside the card bounds even when the caller's modifier includes a `clip()` for ripple effects.

```kotlin
// Hero card with ambient shadow
FlatCard(
    modifier = Modifier.fillMaxWidth().clip(cardShape).combinedClickable(…),
    elevation = 8.dp   // light mode: shadow rendered; dark mode: suppressed automatically
) {
    // card content
}
```

The shadow `Box` is the parent of the `Surface`; the caller's `modifier` (including `clip()` and `combinedClickable()`) is forwarded to the `Surface`, not to the shadow `Box`. This means:
- The ripple from `combinedClickable()` is still correctly clipped to the card shape (by `clip()` on the `Surface`).
- The shadow is drawn in the shadow `Box`'s parent draw scope — outside any clip context — so it is fully visible.

#### Elevated Hero Cards in `LazyColumn` — The Alpha-Buffer Rule

When a hero card using `FlatCard(elevation > 0)` is placed inside a `LazyColumn` with `animateItem()`, you **must** disable the default alpha fade animations:

```kotlin
SelectedGroupCard(
    modifier = Modifier
        .animateItem(fadeInSpec = null, fadeOutSpec = null)  // ← required
        …
)
```

**Why:** `animateItem()`'s default fade-in/out creates a **rectangular offscreen hardware buffer** (Android's alpha compositing layer). `FlatCard`'s `graphicsLayer { clip = false }` shadow bleeds outside the card bounds — but that bleed is silently clipped by the rectangular buffer edge, producing a hard squared-shadow artifact. Disabling the alpha animations eliminates the buffer entirely; the spring placement animation is retained and unaffected.

`FlatCard` uses `graphicsLayer { shape = shapes.large; clip = false }` internally, so the shadow always follows the card's rounded shape regardless of card size or transition frame. No external elevation animation or `isTransitionActive` kill-switch is needed.

> **Reference:** `SelectedGroupCard.kt` in `features/groups/.../component/`, `GroupsScreen.kt` (`animateItem(fadeInSpec = null, fadeOutSpec = null)` call-site)

---

## 5. Components

### 5.1 Buttons — The Three-Tier System

| Tier | Component | Style | Usage |
|---|---|---|---|
| **Primary** | `GradientButton` | Linear gradient (`primary` → `primaryContainer`), `CircleShape`, `titleSmall` Bold, tinted ambient shadow (`4.dp` light / `0.dp` dark, `FlatElevation` opt-out) | Main form submits, hero CTAs |
| **Secondary** | `SecondaryButton` | `surfaceContainerHigh` fill, `CircleShape`, same height as gradient, configurable `elevation` (`TonalElevation = 0.dp` inside glass sheets) | Supporting actions (Back, Cancel, secondary auth) |
| **Tertiary** | `TertiaryButton` | `OUTLINED` (`1.dp` ghost border, default) or `BORDERLESS` (no border, compact padding, `48.dp` touch target) | Low-emphasis actions ("Continue as Guest", "Skip") |
| **Destructive** | `DestructiveButton` | Ghost style, `error` text | Delete, leave actions |

**`GradientButton` details:**
- Full-pill shape (`CircleShape`) for the "Welcoming" brand pillar.
- Soft tinted ambient shadow (`gradientStart` at 28% alpha, `4.dp` default elevation in light mode, automatically suppressed in dark mode per §4.4, opt-out via `GradientButtonDefaults.FlatElevation`).
- Loading state: replaces label with `CircularProgressIndicator` in `onPrimary` colour.
- Disabled state: reduced opacity on gradient background.
- Built as `Box` with `clickable` + gradient `Modifier.background` (not Material `Button`) to support brush fills.
- Supports `leadingIcon` and `trailingIcon`.
- Three colour tiers: `GradientButtonDefaults.primaryColors()`, `.secondaryColors()`, `.tertiaryColors()`.

**`SecondaryButton` & `TertiaryButton` details:**
- Pass `elevation = SecondaryButtonDefaults.TonalElevation` (`0.dp`) on `SecondaryButton` when hosted inside a `GlassmorphicSheet` for clean shadow-free tonal layering.
- Pass `style = TertiaryButtonStyle.BORDERLESS` on `TertiaryButton` for quiet ghost text actions without a `1.dp` pill border while keeping `48.dp` accessible tap height and `debouncedClickable`.

**Pre-App Brand Lockup (`BrandMarkLockup` & `EditorialTopBar`):**
- For pre-app editorial headers (`EditorialBackdropScaffold`), use `BrandMarkLockup` (`DEFAULT` `28.dp`/`24.sp` or `COMPACT` `22.dp`/`20.sp`) pairing `ic_brand_logo` and the dual-tone `buildBrandWordmark()` (`Split` in `onSurface` / `Trip` in `primary`). Supports `frostedPill = true` with Haze glass and a neutral `outlineVariant` hairline border (strictly excluding secondary-cyan badge tokens). When a back action is needed (e.g., `RegisterScreen`, `ForgotPasswordScreen`), use `EditorialTopBar`, which pairs a frosted circular back button (`48.dp` accessible target, `debouncedClickable`) with `BrandMarkLockup` and an optional `trailingAction`.

**`FormSubmitButton`** delegates to `GradientButton` and handles keyboard-aware bottom padding.

> **Implementation:** `GradientButton.kt`, `SecondaryButton.kt`, `SecondaryButtonDefaults.kt`, `TertiaryButton.kt`, `TertiaryButtonStyle.kt`, `DestructiveButton.kt`, `FormSubmitButton.kt` in `core/design-system/.../component/form/` and `BrandMarkLockup.kt`, `BrandMarkLockupSize.kt` in `core/design-system/.../component/brand/`

### 5.2 Cards

- **`FlatCard`** — Standard card wrapper. Zero elevation, `surfaceContainerLow` background (inset tier — slightly tinted relative to the off-white page background in light mode; lighter than the near-black background in dark mode), `shapes.large` corners, no border by default.
- **`SectionCard`** — Card with a section title header, built on `FlatCard`.
- **Forbidden:** Raw `Surface(…)` with manual `BorderStroke`/`color`/`shape` for card containers. Always use `FlatCard`.
- **Forbidden:** Divider lines between list items. Use 16dp or 24dp vertical spacing instead.

### 5.3 Inputs — The "Soft Field"

All text inputs use the **Soft Field** pattern:

- **Background:** `surfaceContainerLow` — fields look like soft, borderless containers.
- **Border at rest:** Fully transparent — no visible outline.
- **Border on focus:** `outline` at **20% opacity** — a subtle ghost border on all four sides.
- **Border in error:** Full `error` colour — always visible.

`StyledOutlinedTextField` wraps `OutlinedTextField` with `softFieldColors()` defaults and is the **only** field component used across the app (13+ call-sites).

> **Implementation:** `StyledOutlinedTextField.kt` in `core/design-system/.../component/input/`

> ⚠️ **Layering constraint:** Do **not** nest `StyledOutlinedTextField` (or any component using `softFieldColors()`) inside a `SectionCard` or `FlatCard`. Both the card and the field use `surfaceContainerLow` as their background — this makes the field indistinguishable from the card surface at rest (transparent border + identical background = zero contrast).
>
> Fields must sit directly on the `surface` page background to achieve the tonal contrast the Soft Field pattern requires:
>
> ```
> Page background: surface (#F9F9FF)
>   └─ StyledOutlinedTextField: surfaceContainerLow  ← visible contrast ✅
> ```
>
> **In wizard write-flows:** Place `StyledOutlinedTextField` directly inside `WizardStepLayout { }`. If a section title is needed, render it as a standalone `Text(style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)` above the field — **do not** wrap the pair in a `SectionCard`.
>
> `SectionCard` remains correct for grouping **read-only** content (e.g., review/summary steps) where the card background provides helpful visual grouping for plain `Text` rows.
>
> **Nested inputs in expandable containers:** When inputs must be hosted inside an expandable card or container (e.g., `AddOnItemCard`), the card container itself must elevate its background to `surfaceContainerLowest` in light mode (pure white `#FFFFFF`) or `surfaceContainerHighest` in dark mode (`#32353A`), combined with `ghostBorder = true`. This preserves standard `softFieldColors()` (`surfaceContainerLow`) across all nested fields with clear, distinct visual boundaries at rest without modifying input field defaults.

### 5.4 Passport Chip — Signature Travel Component

A signature chip designed to feel like a **collectible travel stamp**:

| State | Background | Text |
|---|---|---|
| **Selected** | `secondaryFixedDim` (`#4FD8EB`) | `onSecondaryFixed` (`#001F24`) |
| **Unselected** | `surfaceContainerHigh` | `onSurfaceVariant` |

- **Shape:** `CircleShape` (full pill).
- **No border** in any state — colour shift defines the selected state (No-Line rule).
- Both `secondaryFixedDim` and `onSecondaryFixed` are tone-stable (same in light and dark by M3 design).
- **Interactive-only reservation:** `secondaryFixedDim` / `secondaryContainer` bright cyan is strictly for **interactive selected** controls (`PassportChip`). NEVER use it for read-only tags, pills, or badges — use `PassportTag` with semantic `PassportTagStyle` (`INFO`, `SUCCESS`, `WARNING`, `ERROR`, `NEUTRAL`) instead.

Used across: `SubcategoryStampTray`, `PaymentMethodChips`, `PaymentStatusChips`, `CondensedChips`, `AddOnItemEditor`, `SearchableChipSelector`, `AsyncSearchableChipSelector`.

> **Implementation:** `PassportChip.kt` in `core/design-system/.../component/chip/`

#### 5.4.1 Passport Tag — Metadata & Status Badge Component

A non-interactive display tag component designed for metadata labels, dates, categories, payment methods, and status badges:

- **Shape:** `CircleShape` (full pill).
- **Height contract:** Standardized `28.dp` height preventing layout jitter across stacked or side-by-side tags.
- **No border:** Background tonal containers define tag boundaries (Horizon No-Line rule).
- **Typography & Icon:** Standard `16.dp` icon size, `4.dp` spacing, `8.dp` horizontal padding, and `labelSmall` Medium typography.
- **Semantic Styles (`PassportTagStyle`):**
  - `PRIMARY`: `primaryContainer` / `onPrimaryContainer` (e.g., categories, scopes, primary currencies, creator badges)
  - `TERTIARY`: `tertiaryContainer` / `onTertiaryContainer` (e.g., pending statuses)
  - `INFO`: soft Horizon sky blue (`HorizonInfoContainer` / `HorizonOnInfoContainer` in light; `HorizonInfoContainerDark` / `HorizonOnInfoContainerDark` in dark) (e.g., payment methods, informational allowances, unlimited quotas, developer role)
  - `WARNING`: `tertiaryContainer` / `onTertiaryContainer` (e.g., awaiting confirmation, approaching limit)
  - `SUCCESS`: Horizon seafoam emerald (`HorizonSuccessContainer` / `HorizonOnSuccessContainer` in light; `HorizonSuccessContainerDark` / `HorizonOnSuccessContainerDark` in dark) (e.g., confirmed/settled, healthy quotas, verified security status)
  - `ERROR`: `errorContainer` / `onErrorContainer` (e.g., under review, limit reached)
  - `NEUTRAL`: `surfaceContainerHigh` / `onSurfaceVariant` (e.g., dates, unstyled tags, pockets, extra currencies, former member tags, add-on modes)

Used across: `HeroSection` (expense details), `ContributionHeroSection`, `SplitBreakdownSection`, `BreakdownCardSection`, `AddOnItemCard`, `AddOnsImpactSummaryCard`, `AiRemainingScansBadge`, `ExpenseItem`, `GroupItem`, `SelectedGroupCard`, `GroupExtraCurrencyChip`, `GroupDetailInfoSection`, `GroupMemberItem`, `AuthStatusBadge`, `DeveloperHeroCard`, `PlanComparisonCard`, `SubunitItem`, `SubunitGroup`, `GroupSettlementItem`, `SettlementConsensusCard`, `FormerMemberTag`.

> **Implementation:** `PassportTag.kt`, `PassportTagDefaults.kt`, `PassportTagStyle.kt`, `FormerMemberTag.kt` in `core/design-system/.../component/chip/`

#### 5.4.2 Intentional Exceptions (Not Migrated to `PassportTag`)

| Component / Location | Visual Role | Rationale for Exception |
|---|---|---|
| `ProBadge` (`:core:design-system`), `ProMicroBadge` (`ProfileAvatarButton`), `ProfileAvatarBadge` (`:features:profile`) | Brand premium tier micro-badge (`tertiary`/`onTertiary`, `7–11.sp` ExtraBold, optional surface cutout border) | Compact brand mark designed to sit inline next to titles or overlay circular avatars; `28.dp` `PassportTag` would break proportions and overlap avatar bounds. |
| `PassportChip` (`:core:design-system`), `CategoryCarouselPill` (`:features:expenses`) | Interactive selection / filter controls (`secondaryFixedDim` / `primary` when selected) | Interactive controls; explicitly out of scope per §5.4. |
| `ExpensesFilterActionButton` active filter count dot (`:features:expenses`) | `16.dp` circular numeric overlay badge on an interactive top-bar icon button | Interactive active-filter indicator overlaid on an icon button (not a standalone read-only text pill). |
| `ExpenseItem` primary hero amount pill (`:features:expenses`) | Primary monetary amount (`titleSmall` ExtraBold, `sharedTextAnimation`, cancelled `TextDecoration.LineThrough`) | Requires shared-element text transition, `titleSmall` ExtraBold emphasis, and strikethrough support incompatible with `PassportTag`'s sealed `labelSmall` contract. |
| `SyncStatusIndicator` / `SyncStatusBadge` (`:core:design-system`) | Floating scalloped-circle (`RoundedPolygonShape`) offline/error sync indicator with delayed `AnimatedVisibility` | Expressive floating corner overlay badge with custom polygon shape and debounce animation. |
| `MemberAvatarStack` overflow counter (`:features:groups`) | `36.dp` circular `+N` counter overlapping member avatars | Avatar overflow counter matching `36.dp` avatar geometry. |
| `SelectedGroupCoverImage` (`Active Now`) & `GroupArchivedTag` (`Archived`) (`:features:groups`) | Group status badges | Already implemented on `PassportTag` (tracked separately). |
| Full-width banners (`AutoFillBanner`, `ArchivedReadOnlyNotice`, `SettlementDisputeBanner`, `ReceiptStep` AI disclaimer, `GroupMembersStep` upsell row, `AppUpdateReadyBanner`, `FormErrorBanner`, `InlineWarningBanner`, `TopPillNotification`) | Full-width informational / warning / error banners & notifications | Full-width banner layouts outside the inline pill contract. |
| Circular/rounded icon & avatar containers (`SubunitItem` avatar, `GroupDetailSubunitCard`, `GroupMemberItem` avatar, `ProfileAvatar`, `AvatarEditor`, `GuestProfileContent`, `DeveloperAvatar`, `SettingsRow`, `FundingSourceOptionCard`, insights category/entity circles) | Icon & avatar backdrops | Non-pill icon and avatar containers. |

### 5.5 Glassmorphism — Atmospheric Glass-Blur

Floating UI elements use a glass-blur effect to evoke the atmospheric quality of travel (clouds, water, horizons):

| Mode | Surface Opacity | Blur Radius |
|---|---|---|
| **Light** | 70% | 20 dp |
| **Dark** | 60% | 24 dp |

The dark mode recipe uses slightly lower opacity and higher blur to compensate for reduced tonal contrast.

```kotlin
// Any floating element
Box(modifier = Modifier.horizonGlassEffect(hazeState = hazeState))

// With layout-specific customisation (bottom bar gradient mask)
Box(
    modifier = Modifier.horizonGlassEffect(hazeState = hazeState) {
        mask(Brush.verticalGradient(...))
    }
)
```

#### Top App Bar Atmospheric Gradient & Blur

`DynamicTopAppBar` incorporates this glassmorphism recipe backed by an atmospheric translucent gradient:
- **Light mode:** `GlassmorphismDefaults.LightTopAppBarGradient` blends `HorizonBlue` (95% alpha) into `HorizonBlueContainer` (85% alpha), paired with `GlassmorphismDefaults.LightTopAppBarStyle`.
- **Dark mode:** `GlassmorphismDefaults.DarkTopAppBarGradient` blends `HorizonSurfaceContainerHighDark` (95% alpha) into `HorizonSurfaceDark` (85% alpha), paired with `GlassmorphismDefaults.DarkTopAppBarStyle`.
- **Translucency & Scroll-Under:** List content scrolls seamlessly underneath the top app bar using `LocalTopPadding`, diffusing through the frosted backdrop. The high minimum opacity (85%) keeps the gradient firmly within the blue tonal family.
- **Contrast & Legibility:** Guarantees WCAG AA compliant contrast (>= 4.5:1 ratio) in both themes (`onPrimary` in light mode, `onSurface` in dark mode).
- **Ambient Coordination:** Screens automatically receive ambient `HazeState` via `LocalHazeState` and top spacing through `LocalTopPadding`.

Powered by the `dev.chrisbanes.haze` library (`dev.chrisbanes.haze:haze` and `dev.chrisbanes.haze:haze-blur`, Haze 2.0). Constants and the `Modifier.horizonGlassEffect()` extension live in `GlassmorphismDefaults`.

#### Pre-App Editorial Backdrop & Glassmorphic Sheet

Pre-app screens (`:features:authentication`, `:features:onboarding`) use `EditorialBackdropScaffold` + `GlassmorphicSheet` over 100% offline curated WebP scenes (`EditorialBackdrop`):
- **Photography Glass Recipe (`GlassmorphismDefaults.editorialGlassStyle`):**
  - **Light mode:** `HorizonSurface` at **80% opacity** (`EDITORIAL_GLASS_LIGHT_TINT_ALPHA`) + **24 dp** blur (`EditorialGlassLightBlurRadius`).
  - **Dark mode:** `HorizonSurfaceDark` at **74% opacity** (`EDITORIAL_GLASS_DARK_TINT_ALPHA`) + **28 dp** blur (`EditorialGlassDarkBlurRadius`).
  - **Fallback & Specular Border:** When `hazeState == null`, `GlassmorphicSheet` falls back to `EditorialBackdropDefaults.glassFallbackContainerColor` (`88%` `surface` light / `surfaceContainer` dark) and draws a subtle vertical specular ghost border (`sheetBorderBrush`).
- **Theme-Aware Readability Scrims (`EditorialBackdropDefaults`):**
  - **Light `DAYLIGHT` vs `DUSK` Top Scrim:** `DAYLIGHT` fades from `90%` `HorizonSurface` (`0.0f` → `0.66f`); `EditorialBackdrop.ONBOARDING_NOTIFICATIONS` uses `EditorialBackdropScrimTone.DUSK` (`95%` → `86%` → `44%` → `0%`) so blue-hour skies maintain ≥4.5:1 contrast for status bar icons, brand lockups, and headlines.
  - **Dark Top Scrim & Veil:** Applies a `28%` `HorizonSurfaceDark` photo veil plus a `90%` → `0%` `HorizonSurfaceDark` top scrim so light status bar icons and `onSurface` text stay ≥4.5:1 over bright daytime photography.
  - **Bottom Grounding Scrim:** Automatically rendered when `footer != null` (`showBottomScrim = footer != null`) so footer links remain legible over dark bottom photography.
- **Glass-Adapted Soft Fields (`LocalIsInsideGlassSheet` + `glassSoftFieldColors()`):**
  - `GlassmorphicSheet` provides `LocalIsInsideGlassSheet provides true`. `softFieldColors()` checks this local and delegates to `glassSoftFieldColors()` (`92%` `surfaceContainerLowest` in light mode, `88%` `surfaceContainerHigh` in dark mode, with a `40%` `outlineVariant` ghost border at rest) so `StyledOutlinedTextField` and `PasswordTextField` lift cleanly off frosted glass without nesting-blur artifacts or call-site boilerplate.
- **Top Bar (`EditorialTopBar`):** Pre-app sub-screens requiring back navigation use `EditorialTopBar` to render a frosted circular back button (`40.dp` visual circle inside a `48.dp` `minimumInteractiveComponentSize()` target, neutral `outlineVariant` hairline border, loading-aware `backEnabled`) alongside `BrandMarkLockup`.
- **Insets & Responsive Placement:** `EditorialBackdropScaffold` applies `WindowInsets.safeDrawing.exclude(WindowInsets.ime)` on the outer frame and `.imePadding()` on the scrollable viewport, constrains foreground width to `420.dp` (`MaxContentWidth`), and supports `EditorialSheetPlacement.BOTTOM_ANCHORED` and `TOP_FLOW`.

> **Implementation:** `GlassmorphismDefaults.kt`, `LocalHazeState.kt`, `LocalIsInsideGlassSheet.kt` in `core/design-system/.../foundation/`, `DynamicTopAppBar.kt` in `core/design-system/.../presentation/topbar/`, and `EditorialBackdrop*.kt`, `EditorialTopBar.kt`, `GlassmorphicSheet.kt` in `core/design-system/.../presentation/component/editorial/`

### 5.6 Top Notification Pills & In-App Update Banners

All top-overlay notifications (`TopPillNotification`) and flexible in-app update banners (`AppUpdateDownloadingBanner`, `AppUpdateReadyBanner`) share a unified Horizon container and semantic style system in `:core:design-system`:

- **Shared Container (`TopNotificationContainer`):** Wraps content in `FlatCard` (`MaterialTheme.shapes.medium`, `TopPillDefaults.Elevation = 6.dp` ambient shadow in light mode and suppressed in dark mode, `WindowInsets.safeDrawing` `Top + Horizontal`, `MaterialTheme.spacing.Default` horizontal and `MaterialTheme.spacing.Small` vertical outer padding) with unified enter/exit transitions (`TopPillDefaults.EnterTransition` / `TopPillDefaults.ExitTransition`).
- **Semantic Styles (`TopPillStyle` & `TopPillDefaults`):**
  - `NEUTRAL`: `surfaceContainerLowest` / `onSurface` in light mode, `surfaceContainerHighest` / `onSurface` in dark mode, `ghostBorder = true`, no leading icon on `TopPillNotification`, `primary` icon/progress accent (`secondaryContentColor = onSurfaceVariant`). Used for generic notices and `AppUpdateDownloadingBanner`.
  - `INFO`: `HorizonInfoContainer` (`#D6E6FA`) / `HorizonOnInfoContainer` in light mode; `HorizonInfoContainerDark` (`#00478D`) / `HorizonOnInfoContainerDark` in dark mode, `ghostBorder = false`, `TablerIcons.Outline.InfoCircle`, `primary` / `onPrimary` action pill. Used for informational notices and `AppUpdateReadyBanner`.
  - `SUCCESS`: `HorizonSuccessContainer` / `HorizonOnSuccessContainer` in light mode; `HorizonSuccessContainerDark` / `HorizonOnSuccessContainerDark` in dark mode, `ghostBorder = false`, `TablerIcons.Outline.CircleCheck`.
  - `WARNING`: `tertiaryContainer` / `onTertiaryContainer`, `ghostBorder = false`, `TablerIcons.Outline.AlertTriangle`.
  - `ERROR`: `errorContainer` / `onErrorContainer`, `ghostBorder = false`, `TablerIcons.Outline.AlertTriangle`.
- **Prohibitions:** Top notification pills and update banners must **never** use `inverseSurface` / `inverseOnSurface` (which invert light mode to dark) or bright cyan interactive chip tokens (`secondaryContainer`, `secondaryFixed`, `secondaryFixedDim`). Enforced by Konsist (`DesignSystemConstraints`).

> **Implementation:** `TopPillStyle.kt`, `TopPillDefaults.kt`, `TopNotificationContainer.kt`, `TopPillNotification.kt` in `core/design-system/.../notification/` and `AppUpdateDownloadingBanner.kt`, `AppUpdateReadyBanner.kt` in `core/design-system/.../component/update/`

---

## 6. Spacing & Whitespace

Travel is about breathing room — the interface must never feel claustrophobic.

| Context | Spacing | Token(s) |
|---|---|---|
| Between major screen sections | 24–48 dp | `ExtraLarge` … `Screen` |
| Within cards (internal padding) | 16–20 dp | `Default` … `Large` |
| Between list items | 16–24 dp (NO divider lines) | `Default` … `ExtraLarge` |
| Card corner radius | `shapes.large` (default) | — (shape token, not spacing) |
| Page margins | 16–24 dp (never full-width edge-to-edge) | `Default` … `ExtraLarge` |

### Spacing Token Scale

The full token scale is defined in `SplitTripSpacing` and accessible via `MaterialTheme.spacing`:

| Token | dp | Typical context |
|---|---|---|
| `None` | 0 | Explicit zero — prefer over bare `0.dp` for readability |
| `ExtraSmall` | 4 | Icon padding, dense chip gaps |
| `Small` | 8 | Intra-row gaps, compact label offsets |
| `Medium` | 12 | Secondary row padding, tight card internals |
| `Default` | 16 | Card internal padding, page margins |
| `Large` | 20 | Generous card padding, top/bottom row spacing |
| `ExtraLarge` | 24 | Section-to-section gaps, list item spacing |
| `Section` | 32 | Major section separators |
| `Screen` | 48 | Hero-area breathing room, large top/bottom screen padding |

**Usage inside Composables:**

```kotlin
Column(
    modifier = Modifier.padding(horizontal = MaterialTheme.spacing.Default),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.ExtraLarge)
) { … }
```

> **Implementation:** `Spacing.kt` in `core/design-system/.../foundation/`

---

## 7. Dark Mode

The Horizon Narrative must feel **equally premium** in dark mode. The same principles apply — tonal layering over borders, ambient shadows over hard edges — but inverted for dark surfaces.

### Key Differences

| Aspect | Light Mode | Dark Mode |
|---|---|---|
| **Card surface tier** | `surfaceContainerLow` (#F2F3FB) | `surfaceContainerLow` (#191C21) |
| **Ghost border opacity** | 15% | 22% |
| **Glass blur radius** | 20 dp | 24 dp |
| **Glass surface opacity** | 70% | 60% |
| **Shadows** | Standard elevation | Tonal layering only (shadows invisible) |
| **Text colour** | `#191C21` (not #000) | `#E2E2E9` (not #FFF) |
| **Gradient CTAs** | `primary → primaryContainer` | Same (derives from theme tokens automatically) |

---

## 8. Do's and Don'ts

### ✅ Do:

- **Embrace tonal depth** — Always check if a background colour shift can replace a line or a shadow.
- **Maximise whitespace** — Give content 32–48 dp of "air" between major sections.
- **Use theme tokens** — All colours come from `MaterialTheme.colorScheme`, never hardcoded hex values.
- **Use `FlatCard`** — For all card-like containers. Never raw `Surface(…)` with manual borders.
- **Use `PassportChip`** — For all selectable tags/filters. Never stock `FilterChip`/`InputChip`.
- **Use `GradientButton`** — For all primary CTAs. Never flat `Button(…)`.
- **Use `StyledOutlinedTextField`** — For all text inputs. Never raw `OutlinedTextField`.
- **Test both themes** — Use `@PreviewThemes` (light/dark) for all component previews.

### ❌ Don't:

- **Don't use pure black** — Use `onSurface` (`#191C21`) for text.
- **Don't use pure white body text** — Use `onSurface` (`#E2E2E9`) in dark mode.
- **Don't use 1px borders** — They create visual noise and make the UI feel like a spreadsheet.
- **Don't crowd margins** — Avoid "Full Width" containers; use 16–24 dp internal padding.
- **Don't use hard shadows** — Ambient, diffused shadows only for floating elements.
- **Don't use divider lines** — Vertical spacing separates list items, not `Divider()`.

---

## 9. Accessibility

- **Minimum 4.5:1 contrast ratio** for all `onSurface` / `onSurfaceVariant` text against `surfaceContainer` tiers.
- **Error states** use the `error` token sparingly, always accompanied by descriptive text (`labelSmall`).
- **Dark mode errors** use the theme's dark-mode `error` token — never hardcoded hex — to maintain proper contrast against dark containers.
- **Tabular numerals** (`tnum` feature) ensure currency amounts remain readable and aligned in lists.

---

## 10. Implementation Summary

The Horizon Narrative was implemented across 7 focused sub-issues:

| Sub-Issue | Scope | Files |
|---|---|---|
| [#880](https://github.com/pedrazamiguez/split-trip/issues/880) | Colour scheme — replace Ocean Voyage with Horizon palette | `Color.kt`, `Theme.kt` |
| [#881](https://github.com/pedrazamiguez/split-trip/issues/881) | FlatCard — remove 1dp border, adopt tonal layering | `FlatCard.kt`, `SectionCard.kt` |
| [#882](https://github.com/pedrazamiguez/split-trip/issues/882) | Inputs — migrate to "Soft Field" filled style | `StyledOutlinedTextField.kt` |
| [#883](https://github.com/pedrazamiguez/split-trip/issues/883) | Buttons — gradient primary CTA | `GradientButton.kt`, `FormSubmitButton.kt`, `SecondaryButton.kt` |
| [#884](https://github.com/pedrazamiguez/split-trip/issues/884) | Glassmorphism — extract reusable utility | `GlassmorphismDefaults.kt`, `BottomNavigationBar.kt` |
| [#885](https://github.com/pedrazamiguez/split-trip/issues/885) | Passport Chip — signature chip component | `PassportChip.kt`, chip call-sites across features |
| [#886](https://github.com/pedrazamiguez/split-trip/issues/886) | Screen compliance audit — surfaces, whitespace, tonal depth | 16+ feature files |

### Foundation Files

| File | Location | Purpose |
|---|---|---|
| `Color.kt` | `core/design-system/.../foundation/` | All `Horizon*` named colour constants (93 values) |
| `Theme.kt` | `core/design-system/.../foundation/` | `LightColorScheme` + `DarkColorScheme` from named constants |
| `Typography.kt` | `core/design-system/.../foundation/` | Dual-voice type scale (Plus Jakarta Sans + Manrope) |
| `GlassmorphismDefaults.kt` | `core/design-system/.../foundation/` | Glass-blur constants + `Modifier.horizonGlassEffect()` |
| `Spacing.kt` | `core/design-system/.../foundation/` | `SplitTripSpacing` token scale + `MaterialTheme.spacing` extension |

### Component Files

| File | Location | Purpose |
|---|---|---|
| `GradientButton.kt` | `core/design-system/.../component/form/` | Gradient CTA with Box-based shadow and loading state |
| `SecondaryButton.kt` | `core/design-system/.../component/form/` | Flat neutral secondary button |
| `DestructiveButton.kt` | `core/design-system/.../component/form/` | Ghost-style destructive action button |
| `FormSubmitButton.kt` | `core/design-system/.../component/form/` | Keyboard-aware pinned submit (delegates to `GradientButton`) |
| `ButtonContentRow.kt` | `core/design-system/.../component/form/` | Shared label + icon row for all button tiers |
| `FlatCard.kt` | `core/design-system/.../component/layout/` | Standard card wrapper with tonal layering |
| `SectionCard.kt` | `core/design-system/.../component/layout/` | Titled card section (built on `FlatCard`) |
| `PassportChip.kt` | `core/design-system/.../component/chip/` | Signature travel chip with tone-stable colours |
| `SegmentedPillSelector.kt` | `core/design-system/.../component/input/` | Animated pill segmented control with tonal layering |
| `StyledOutlinedTextField.kt` | `core/design-system/.../component/input/` | Soft Field text input with `softFieldColors()` |
| `TextComponents.kt` | `core/design-system/.../component/text/` | Semantic text wrappers (§3.3) |
| `TopPillStyle.kt` | `core/design-system/.../notification/` | Semantic top-notification style enum (`NEUTRAL`, `INFO`, `SUCCESS`, `WARNING`, `ERROR`) |
| `TopPillDefaults.kt` | `core/design-system/.../notification/` | Top-notification colors, geometry, transitions, and semantic icons (§5.6) |
| `TopNotificationContainer.kt` | `core/design-system/.../notification/` | Shared Horizon top-overlay `FlatCard` container with safe-drawing insets |
| `TopPillNotification.kt` | `core/design-system/.../notification/` | Animated semantic top pill notification and `TopPillController` |
| `AppUpdateDownloadingBanner.kt` | `core/design-system/.../component/update/` | Flexible update download progress banner (`TopPillStyle.NEUTRAL`) |
| `AppUpdateReadyBanner.kt` | `core/design-system/.../component/update/` | Flexible update restart banner (`TopPillStyle.INFO`) |

---

## 11. Preview Gallery

All Horizon Narrative components include `@PreviewThemes` previews (light + dark) in `src/debug`:

| Preview File | Components |
|---|---|
| `ThemePreviews.kt` | Full Horizon colour palette swatch |
| `SpacingPreviews.kt` | Spacing token scale (all 9 levels as labelled bar swatches) |
| `FlatCardPreviews.kt` | Default card, ghost border variant, `SectionCard` |
| `GradientButtonPreviews.kt` | Enabled, disabled, loading states |
| `PassportChipPreviews.kt` | Selected/unselected, removable, overflow variants |
| `SegmentedPillSelectorPreviews.kt` | Standalone, nested in `FlatCard`, binary/unselected/disabled, locales, and narrow `320dp` variants |
| `TextComponentsPreviews.kt` | All semantic text wrappers (gallery + per-wrapper light/dark + locale variants) |
| `TopPillNotificationPreviews.kt` | All 5 semantic styles gallery, single-line, multi-line, narrow `320dp`, and 1.5x font scale |
| `AppUpdateDownloadingBannerPreviews.kt` | Indeterminate and determinate progress banners in light/dark and EN/ES |
| `AppUpdateReadyBannerPreviews.kt` | Unified `INFO` update-ready banner with `primary` action pill in light/dark and EN/ES |

---

## 12. Settings & Child Screens Layout Standards

To prevent visual fragmentation across settings and detail sub-screens, all child screens under `:features:settings` and related feature branches must adhere to unified layout hierarchy, surface grouping, and interaction rules.

### 12.1 Screen Margin & Padding Scale

All settings child screens and configuration views use a standardized canvas padding scale:
- **Horizontal & Vertical Canvas Inset:** `MaterialTheme.spacing.ExtraLarge` (24dp) applied via `contentPadding = PaddingValues(horizontal = MaterialTheme.spacing.ExtraLarge, vertical = MaterialTheme.spacing.ExtraLarge)`.
- **Bottom Inset Integration:** For scrollable views with bottom navigation or floating actions, extend bottom padding using `LocalBottomPadding.current` (e.g. `bottom = MaterialTheme.spacing.ExtraLarge + LocalBottomPadding.current`).
- **Section Separation:** `MaterialTheme.spacing.Section` (32dp) or `MaterialTheme.spacing.ExtraLarge` (24dp) vertical spacing between independent cards or form sections.

### 12.2 Surface Grouping & Anti-"Card Fatigue" Rule

Wrapping every single list row or text block in an individual card produces visual noise and disrupts the reading flow ("card fatigue").
- **Grouped List Rows:** When presenting multiple options, preferences, switches, or FAQ items, wrap the entire list within a **single `FlatCard`** (`surfaceContainerLow`, `shapes.large`, zero elevation).
- **Transparent Row Containers:** All `ListItem`s and custom rows nested inside a `FlatCard` must have transparent background colors (`ListItemDefaults.colors(containerColor = Color.Transparent)`).
- **Subtle Row Separators:** Use `HorizontalDivider` with `outlineVariant.copy(alpha = 0.5f)` between adjacent items within the same card when visual demarcation is necessary (e.g., accordion FAQ items).
- **No Standalone Single-Item Cards:** Standalone section titles, helper descriptions, and primary/destructive CTA buttons must **sit directly on the foundation `surface` canvas** rather than being wrapped in isolated cards.

### 12.3 The "Soft Field" Rule in Settings Forms

In strict accordance with §5.3, text inputs and dropdown triggers (`StyledOutlinedTextField`) must **never be embedded inside `FlatCard`s**. They sit directly on the foundation `surface` canvas with clear section headers or label descriptions above them.

### 12.4 Selection Screen Standards (Theme, Language, Default Currency)

Selection sub-screens follow a strict, standardized pattern:
- Use `MaterialTheme.spacing.Default` (`16dp`) outer `contentPadding` on the scrollable list (matching `SettingsScreen` card margins), and group available options within a single `FlatCard` (`Column` with `MaterialTheme.spacing.ExtraSmall` padding and `MaterialTheme.spacing.ExtraSmall` vertical spacing).
- Each option uses `SettingsSelectionRow` featuring a `40.dp` `MaterialTheme.shapes.medium` leading icon or badge container (`primaryContainer` when selected, `surfaceContainerHigh` otherwise), `CardTitleText` + `SecondaryBodyText`, a tonal `primaryContainer` (`28%` alpha) selected row highlight, and a `28.dp` circular `primary` checkmark badge (`TablerIcons.Outline.Check`) when selected.
- Item clicks must use `Modifier.debouncedClickable` with `Role.RadioButton` semantics.
- Upon selection, show immediate confirmation via `LocalTopPillController.current.showPill(...)` and delay pop navigation by `UiConstants.NAV_FEEDBACK_DELAY` (300ms) to provide clear visual feedback of the selected state before navigating back.

### 12.5 Action & CTA Placement

- Primary action buttons (`GradientButton`) and destructive actions (`DestructiveButton`) sit directly on the canvas foundation.
- Maintain full width (`Modifier.fillMaxWidth()`) with standard vertical spacing (`MaterialTheme.spacing.Section` or `MaterialTheme.spacing.Large`) from preceding cards.

---

## 13. Multi-Step Wizard & Write-Flow Layout Standards

All multi-step wizard flows (`Expenses`, `Withdrawals`, `Contributions`, `Groups`, `Subunits`, and `Settlements` archive flow) share a unified, design-system-driven architecture in `:core:design-system` (`WizardScaffold`, `WizardScrollableStepContainer`, `WizardNavigationBar`, `WizardFastTrackBanner`, `WizardReviewRow`, and `ShareLockButton`).

### 13.1 Chrome Hierarchy & Single Bottom Bar Rule

- **Single Bottom Bar:** Focused wizard screens (`ScreenUiProvider.showBottomBar = false`) hide the main tab bar (`FloatingNavigationBar`) and `AdaptiveBannerAd`, immediately setting `LocalBottomPadding` to `0.dp` while preserving `SharedTransitionSurface` container transforms.
- **Scrimmed Fixed-Bottom Navigation (`WizardNavigationBar`):** `WizardNavigationBar` is the sole bottom overlay (`80.dp` + system `navigationBarsPadding()` when `LocalBottomPadding.current == 0.dp`). It renders over a dual-layer backdrop scrim (`Modifier.horizonGlassEffect` with a vertical fade mask + a vertical tonal surface gradient wash `surface` `0% → 90% → 100%`) so scrolled step content never bleeds behind `Back`, `Next`, or `Submit`.
- **Keyboard Invariance:** `WizardNavigationBar` remains pinned to the bottom of `WizardScaffold`; the soft keyboard slides over it (`imePadding()` is applied to `WizardScrollableStepContainer`, never to the bottom bar).

### 13.2 Fast-Track & Contextual Hints (`WizardFastTrackBanner`)

- **No Stacked Bottom Overlays:** `"Skip to Review"` and smart-default captions (`"Defaults: equal split · paid today"`) must never stack above `WizardNavigationBar`.
- **Cardless Centered Header:** When fast-tracking to the review step is available, render `WizardFastTrackBanner` at the top of `WizardScrollableStepContainer` (directly beneath `WizardStepIndicator`). It renders directly on the `surface` canvas (no `FlatCard` wrapper, preventing nested surfaces) with both the optional `CaptionText` hint (`TextAlign.Center`) and the compact `36.dp` `CircleShape` action pill (`primary` at `12%` alpha + `ButtonContentRow`) centered horizontally, scrolling naturally with step content.

### 13.3 Step Canvas & Input Vertical Rhythm

- **`WizardStepLayout` Outer Padding:** `MaterialTheme.spacing.Large` (`20.dp`) horizontal on standard screens (`> 360dp`), `MaterialTheme.spacing.Default` (`16.dp`) horizontal on narrow screens (`<= 360dp`), `MaterialTheme.spacing.ExtraLarge` (`24.dp`) vertical, and `MaterialTheme.spacing.Default` (`16.dp`) inter-section spacing.
- **Single-Line Field Labels:** `FieldLabel` inside `StyledOutlinedTextField` enforces `maxLines = 1` with `TextOverflow.Ellipsis` so side-by-side inputs in `AmountCurrencyCard` and `CurrencyConversionCard` never misalign vertically.

### 13.4 Share-Lock Allocation Rows (`ShareAllocationInputRow`, `ShareLockButton`)

- Percentage and exact-amount allocation rows (`SplitMemberRow`, `EntitySplitRow`, `IntraSubunitSplitEditor` in `:features:expenses`, and `SubunitSharesStep` in `:features:subunits`) use a unified two-line structure across all screen widths:
  - **Line 1 (Header Row):** Participant/entity name (`weight(1f)`), calculated share amount (if applicable), trailing `Chevron` (or `24.dp` placeholder slot for standalone rows so prices share identical spacing to the toggle), and `Switch` (if toggleable).
  - **Line 2 (Input Row, `ShareAllocationInputRow`):** Shown below the header when editing (`Exact` or `Percent`), pairing a full-width `StyledOutlinedTextField` (`label = null`, `placeholder = "0"`, always-visible inline unit `trailingIcon` such as `"%"` or currency symbol, `Modifier.weight(1f)`) with `ShareLockButton` (`40.dp` on standard screens, `36.dp` on narrow screens).
- **Expanded Subunit Container:** When a subunit accordion is expanded in `EntitySplitRow`, its `IntraSubunitSplitEditor` sits inside an elevated `FlatCard` (`surfaceContainerLowest` in light mode / `surfaceContainerHighest` in dark mode with `ghostBorder = true`, per §5.3).

### 13.5 Read-Only Review Steps (`WizardReviewRow`)

- All wizard `ReviewStep` composables group summary items inside `SectionCard` using `WizardReviewRow`:
  - **Label (`0.4f` weight):** `BodyText` in `onSurfaceVariant`.
  - **Value (`0.6f` weight):** `bodyMedium` (`FontWeight.Medium`) in `onSurface` with `TextAlign.End`.

---

## 14. Responsive Compact-Screen (`<= 360dp`) vs. Standard-Screen (`> 360dp`) Guardrails

To ensure compact-device (`320dp–360dp`) ergonomics never degrade the visual richness or proportions of standard phones (`393dp–412dp+`), all responsive adaptations must follow a strict two-tier invariant:

1. **Universal Structural Improvements (All Screen Widths):** Single bottom bar on wizard routes (`showBottomBar = false`), scrimmed `80.dp` `WizardNavigationBar`, cardless centered `WizardFastTrackBanner` inside the scrollable step header, unified two-line share-allocation rows (`ShareAllocationInputRow`) across `SplitStep` and `SubunitSharesStep`, elevated `FlatCard` (`surfaceContainerLowest`/`surfaceContainerHighest` + `ghostBorder`) for expanded subunit accordions, and `WizardReviewRow` (`0.4f` / `0.6f`) alignment.
2. **Narrow-Screen Overrides (`<= UiConstants.NARROW_SCREEN_BREAKPOINT`, `360.dp`):** Any reduction in horizontal padding, card padding, icon presence, or side-by-side row layout MUST be gated behind `LocalConfiguration.current.screenWidthDp.dp <= UiConstants.NARROW_SCREEN_BREAKPOINT` (or container `maxWidth < 280.dp` inside `BoxWithConstraints`).

| Surface / Token | Standard Screen (`> 360dp`, e.g., `411dp`) | Compact / Narrow Screen (`<= 360dp`, e.g., `320dp`) |
|---|---|---|
| `WizardStepLayout` horizontal padding | `MaterialTheme.spacing.Large` (`20.dp`) | `MaterialTheme.spacing.Default` (`16.dp`) |
| `EntitySplitRow` expanded subunit card padding | `MaterialTheme.spacing.Default` (`16.dp`) | `MaterialTheme.spacing.Medium` (`12.dp`) |
| `ShareLockButton` touch target size | `40.dp` (`18.dp` icon) | `36.dp` (`18.dp` icon) |
| `CurrencyConversionCard` input layout | Side-by-side `Row` (`0.6f` rate / `0.4f` amount) when `maxWidth >= 280.dp` | Stacked `Column` only when container `maxWidth < 280.dp` |
| `ArchiveSummaryStep` metric card inner padding | `MaterialTheme.spacing.Medium` (`12.dp`) | `MaterialTheme.spacing.Small` (`8.dp`) |

