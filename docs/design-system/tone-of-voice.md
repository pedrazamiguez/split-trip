# Tone of Voice & Verbal Identity Guide

This document establishes the verbal identity, tone of voice principles, and copywriting standards for **SplitTrip**. It defines how the app communicates across all user touchpoints, including UI copy, form validation errors, push notifications, wizards, empty states, and system dialogs.

---

## 1. Brand & Audience Persona

### Brand Persona: *The Reliable Shared-Group Companion*
SplitTrip is the reliable, worldly companion for shared groups who has everything under control, whether you are managing a flatshare, a couple's monthly budget, a dinner with friends, or a multi-currency trip abroad. Calm under pressure, transparent with the numbers, and always focused on the group rather than the bureaucracy of accounting.

- **Warm & Encouraging:** Welcomes group members without sounding forced, childish, or overly enthusiastic.
- **Competent & Direct:** Demystifies complex multi-currency splits and FIFO cash tranches with concise, clear prose.
- **Unobtrusive:** Steps back so groups can focus on their plans, from everyday shared life to trips abroad.

### Audience Persona: *Everyday Shared Groups & Modern Travellers*
Our users are couples, flatmates, households, families, friends, and travellers sharing expenses year-round, across the street or across borders. They value speed, transparency, and fairness. They appreciate clean design and clear explanations without slang or corporate jargon.

---

## 2. Core Tone Pillars

```
┌───────────────────────────┬───────────────────────────┐
│ 1. Approachable & Warm    │ 2. Clear & Group-Oriented │
│ Friendly, respectful,     │ Grounded in shared group  │
│ never patronizing.        │ life, not corporate banks.│
├───────────────────────────┼───────────────────────────┤
│ 3. Accurate & Empowering  │ 4. Purpose-Driven & Direct│
│ Technically exact math,   │ Concise microcopy, clear  │
│ plain-language clarity.   │ calls to action.          │
└───────────────────────────┴───────────────────────────┘
```

### Pillar 1: Approachable & Warm (Not Patronizing)
- **Do:** Use conversational phrasing and natural warmth (e.g., *"¡Listo! \"%1$s\" está preparado"*, *"Miembros del grupo"*).
- **Don't:** Use forced juvenile slang or overly casual language that patronizes adults (e.g., avoid *"Tus compis de aventura"*, *"ready para la aventura"*, *"la pasta"*).

### Pillar 2: Clear & Group-Oriented (Not Corporate Accounting)
- **Do:** Frame interactions around shared group experiences (everyday budgets and trips alike, e.g., *"Resumen del grupo"*, *"Registro de gastos"*).
- **Don't:** Use dry, corporate financial jargon (e.g., avoid *"Posición neta de balance general"*, *"Balance del grupo"* where *"Resumen del grupo"* or *"Estado de cuentas"* is clearer), and forbid trip-locked copy in generic group flows (e.g., avoid *"Finalizar viaje"*, *"Crea viajes ilimitados"*, *"Compañeros de viaje"*).
- **Store Listing Alignment:** Google Play Store titles, short descriptions, full descriptions, and screenshot captions (`docs/release/store-listing-metadata.md`) speak naturally to both everyday shared groups (couples, flatmates/roommates, households, friends) and multi-currency trips, matching the everyday-first in-app experience while applying the documented [Google Play Store ASO Metadata Exception](#google-play-store-aso-metadata-exception) for external search discoverability.

### Pillar 3: Accurate & Empowering (Not Overly Simplified)
- **Do:** Accurately reflect multi-currency, multi-subunit, and offline capabilities (e.g., *"Registro de gastos"*, *"Conversión de moneda"*).
- **Don't:** Oversimplify the app to a generic restaurant bill splitter (e.g., avoid *"¿Quién pagó qué?"* or *"¿En qué te gastaste la pasta?"*).

### Pillar 4: Purpose-Driven & Direct (Not Generic Clichés)
- **Do:** Use explicit, functional verbs and labels (e.g., *"Tus preferencias"*, *"Aportar al pocket"*, *"Retirar efectivo"*).
- **Don't:** Rely on vague marketing slogans (e.g., avoid *"Hazla tuya"*, *"Top up"*).

---

## 3. Ubiquitous Language & Terminology Mapping

All copy must align strictly with [`docs/domain/ubiquitous-language.md`](../domain/ubiquitous-language.md).

| Concept | English Preferred | Spanish Preferred | Forbidden / Deprecated |
| :--- | :--- | :--- | :--- |
| **Group Pool** | Group pocket / Virtual pocket | Pocket del grupo / Pocket virtual | *Bote*, *Bolsa*, *Fondo común*, *Cuenta* |
| **Debt Resolution** | Settlement | Acuerdo de pago | *Liquidación* (implies clearance sale), *Finiquito* |
| **Settlement Review** | Request review / Under review | Pedir revisión / Solicitar revisión / En revisión | *Disputar*, *Disputa*, *Disputado* |
| **Funding Inflow** | Contribution | Aportación | *Ingreso*, *Top-up*, *Recarga* |
| **Cash Outflow** | Cash withdrawal | Retirada de efectivo | *Retiro* (Latin American / retirement), *Saca* |
| **Expense Division** | Split / Entity split | Reparto / Divisiones | *Partición*, *Prorrateo* |
| **Extra Charges** | Add-on / Extra | Extra | *Recargo genérico*, *Plus* |
| **Extra Mode (On top)** | On top | Adicional | *Sumado*, *Plus*, *Añadido* |
| **Extra Mode (Included)** | Already included / Included | Ya incluido / Incluido | *Integrado*, *Dentro* |
| **Group Members** | Members / Group members | Miembros / Miembros del grupo | *Compis*, *Amigotes*, *Peña*, *Compañeros de viaje* (in generic group UI) |
| **Group Finalisation** | End Group | Finalizar grupo | *End Trip*, *Finalizar viaje*, *Archive*, *Archivar*, *Close*, *Cerrar* (in finalisation CTAs/body copy) |
| **Settings Subtitle** | Your preferences | Tus preferencias | *Hazla tuya*, *A tu gusto* |

---

## 4. Grammar, Formality, and Localization Rules

### Spanish (Castilian, `values-es/`)
- **Grammatical Person:** Use informal second-person singular (*tú* / *tuteo*), but with adult elegance.
- **Punctuation:** Always include opening exclamation and question marks (`¡`, `¿`).
- **Currency & Numbers:** Format numbers using European spacing and comma decimals (e.g., `1.250,50 €`). Handled by `FormattingHelper`.
- **Gender Inclusivity:** Use neutral group terms (*"Miembros del grupo"*, *"Personas"*, *"Participantes"*).

### English (`values/`)
- **Formality:** Modern, clean, conversational British English (en-GB) as the single baseline standard across default resource catalogs (`res/values/strings.xml`).
- **Spelling & Vocabulary:**
  - `-ise` / `-isation` / `-ising` / `-ised` suffixes instead of `-ize` / `-ization` / `-izing` / `-ized` (*organise*, *customise*, *synchronise*, *synchronisation*, *prioritise*, *recognise*, *monetise*, *authorise*, *normalise*, *finalise*, *neutralise*, *itemise*, *analyse*).
  - Double 'l' consonants (*cancelled*, *cancelling*, *labelled*, and *traveller* / *travelling* when travel is explicitly referenced).
  - `-our` endings (*colour*, *favourite*, *behaviour*).
  - `-re` endings (*centre*, *theatre*).
  - Noun / verb distinctions (*licence* [noun] vs. *license* [verb], *practise* [verb] vs. *practice* [noun]).
- **Sentence Case:** Use Sentence case for subtitles, helper text, and descriptions. Title Case is reserved for TopBar titles and formal modal headers.
- **Contractions:** Natural contractions (*"Couldn't"*, *"You'll"*, *"Don't"*) are encouraged in body and error copy to maintain warmth.
- **Punctuation Hygiene:** Avoid em-dashes (`—`) in user-facing UI copy, release copy, and web copy. Prefer commas, parentheses, colons, or short sentences (`·` may be used as a compact UI label separator).

### Zero-Emoji Policy (STRICT)
- **Prohibition:** Emojis are strictly forbidden across all user-facing surfaces: Android string resources (`res/values*/strings.xml`), Google Play Store metadata (app titles, short descriptions, full descriptions, and release notes / `whatsnew`), store screenshot captions, and public web/marketing copy.
- **Rationale:** Emojis conflict with SplitTrip's clean, adult editorial identity and render inconsistently across OEM fonts and store surfaces.
- **Approved Alternatives:** Use clean plain-text ALL-CAPS section headers in store descriptions, concise typography, and crisp vector iconography (`TablerIcons`) inside the app UI.
- **Automated Enforcement:** Enforced in CI via `.github/workflows/static-analysis.yml` (`no-emoji-in-strings` job covering both `strings.xml` and `docs/release/` store listing assets) and locally via `scripts/validate_store_listing.py`.

### Andalusian EPA (`values-es-rAN/`)
- Translations in `values-es-rAN/` are derived automatically via `./gradlew generateAndaluzStrings`.
- Base Spanish strings must adhere to standard spelling and phonetic conventions so the EPA transliteration engine can process them accurately without syntax errors.

### Google Play Store ASO Metadata Exception
1. **Scope:** This exception applies exclusively to external Google Play Store listing metadata (`docs/release/store-listing-metadata.md` and `docs/release/assets/{en-GB,en-US,es-ES,es-419}/*.txt`). In-app Android UI strings (`res/values*/strings.xml`), release notes, and domain artifacts remain strictly bound to Ubiquitous Language (*tique*, *pocket del grupo*, *acuerdo de pago*, *retirada de efectivo*).
2. **`es-ES` ASO Exception:** Use *tickets* instead of *tiques* in `es-ES` store copy to capture real Spanish Play Store search intent, and allow high-volume ASO synonyms (*bote común*, *fondo común*) alongside branded UI terms (*pocket del grupo*, *tu posición*, *acuerdos de pago*).
3. **`es-419` Localization Exception:** Allow Latin American Spanish vocabulary (*dividir cuentas*, *roomies*, *pagos recurrentes*, *recibos*, *boletas*, *liquidar*, *fondo común*, *centavo*, *celular*) exclusively in `es-419` store metadata; do not introduce `res/values-es-r419/` in-app overlays.
4. **`en-US` Localization Exception:** Superseding [#1691](https://github.com/pedrazamiguez/split-trip/issues/1691) for store listings only, allow US English spelling and terminology (*roommates*, *vacations*, *traveling*, *organizing*, *synchronization*, *itemized*, *recurring bills*, *cent*) in `en-US` store metadata while keeping `res/values/strings.xml` and `en-GB` store metadata in British English (`en-GB`).

---

## 5. Contextual Do's & Don'ts Matrix

| UI Context | Principle | ✅ Do | ❌ Don't |
| :--- | :--- | :--- | :--- |
| **Tab Subtitles** | Grounded in context | *"Shared groups"*, *"Expense log"*, *"Resumen del grupo"* | *"Your travel squad"*, *"Compañeros de viaje"*, *"Resumen del viaje"*, *"Who paid for what?"*, *"Balance del grupo"* |
| **Action Buttons** | Explicit verb + target | *"Aportar al pocket"*, *"Retirar efectivo"* | *"Añadir dinero"*, *"Sacar pasta"* |
| **Group Finalisation** | Direct, non-administrative | *"End Group"*, *"Finalizar grupo"* | *"End Trip"*, *"Finalizar viaje"*, *"Close Trip"*, *"Archivar grupo"* |
| **Form Validation** | Helpful, friendly guidance | *"¡Ey! Dale un nombre a tu grupo"*, *"¡Ey! ¿Para qué fue este gasto?"* | *"Error: nombre requerido"*, *"¿En qué te gastaste la pasta?"* |
| **Empty States** | Forward-looking invitation | *"Añade una aportación al pocket del grupo para empezar"* | *"Añade dinero a la cuenta del grupo para empezar"* |
| **Confirmation Dialogs**| Clear impact statement | *"¿Seguro que quieres eliminar \"%1$s\"? Se borrarán todos los gastos."* | *"¿Borrar esto para siempre?"* |
| **Success Feedback** | Crisp celebration | *"¡Listo! \"%1$s\" está preparado"* | *"¡Listo! \"%1$s\" está ready para la aventura"*, *"¡Listo! \"%1$s\" está preparado para el viaje"* |

---

## 6. Review Checklist for New Features

When writing or reviewing UI strings for SplitTrip:
1. **Pillars Check:** Is the copy warm, everyday-first (group-neutral, natural for both ongoing budgets and trips), technically accurate, and direct?
2. **Ubiquitous Language:** Does it use *Pocket*, *Acuerdo de pago*, *Aportación*, *Retirada de efectivo*?
3. **No Slang:** Are forced colloquialisms (*compis*, *pasta*, *ready*) eliminated?
4. **Bilingual Parity:** Does every string in `values/strings.xml` have an equivalent in `values-es/strings.xml`?
5. **EPA Synchronization:** Did you run `./gradlew generateAndaluzStrings` after updating Spanish strings?
6. **Zero Emojis & Punctuation Hygiene:** Does the copy contain zero emojis and zero em-dashes (`—`) across all UI strings, store metadata, and screenshot captions?
