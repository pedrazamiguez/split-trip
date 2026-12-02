# Google Play Store Listing Metadata & Compliance Guide

> [!IMPORTANT]
> **Source of Truth:** This document is the single source of truth for Google Play Console store listing copy, categorization, Data Safety declarations, and graphic asset specifications for **SplitTrip**.
> For the step-by-step developer execution runbook in Google Play Console, see [`docs/release/play-console-sdd-runbook.md`](play-console-sdd-runbook.md).
> **Zero-Emoji & Punctuation Policy:** Per [`docs/design-system/tone-of-voice.md`](../design-system/tone-of-voice.md), all titles, short descriptions, full descriptions, and screenshot captions MUST contain zero emojis and zero em-dashes (`—`). Verified automatically by `scripts/validate_store_listing.py`.

---

## 1. Application Identity & Categorization

| Field | Production Value | Guidelines / Notes |
| :--- | :--- | :--- |
| **Package Name** | `es.pedrazamiguez.splittrip` | Defined in `:app/build.gradle.kts` |
| **Primary Category** | `Finance` | Financial management, group expense splitting |
| **Secondary Category** | `Travel & Local` | Vacation budget planning, multi-currency trips |
| **Default Language** | English (`en-GB`) | European English baseline locale |
| **Additional Languages** | Spanish (`es-ES`) | European Castilian Spanish (Tone of Voice compliant) |
| **Content Rating** | PEGI 3 / ESRB Everyone | Contains ads (Free tier). No offensive content, violence, or gambling |
| **Target Audience** | 18+ (General Audience) | Everyday groups, couples, flatmates, families, and travellers |
| **Privacy Policy URL** | `https://splittrip.eu/privacy-policy.html` | Public web-accessible URL |
| **Developer Contact** | `support@splittrip.eu` | Official support inbox |
| **Website** | `https://splittrip.eu` | Official developer website & web presence |

---

## 2. English Store Listing (`en-GB` / `en-US`)

> [!NOTE]
> Per [#1691](https://github.com/pedrazamiguez/split-trip/issues/1691), all English copy is standardised to British English (`en-GB`) to align with SplitTrip's primary European market (everyday shared groups and travellers) and `splittrip.eu` identity. Both `en-GB` and `en-US` listings use this unified copy.

### App Title (25 / 30 characters)
```text
SplitTrip: Group Expenses
```

### Short Description (79 / 80 characters)
```text
Split group & travel expenses offline, multi-currency. Fair debts, zero stress.
```

### Full Description (3,079 / 4,000 characters)
```text
Sharing expenses with friends, flatmates, your partner, or family should be about enjoying time together, not doing accounting gymnastics in messy spreadsheets. SplitTrip is the modern, offline-first group expense manager built for everyday shared life and travellers who cross borders.

Whether you are splitting household bills with flatmates, managing a couple's monthly budget, planning a weekend getaway, or backpacking across continents, SplitTrip handles complex currencies, group pockets, and debt settlements effortlessly.

TRUE OFFLINE-FIRST ARCHITECTURE
Log expenses anywhere: at a restaurant, at the supermarket, on a flight, or in remote areas with zero mobile reception. SplitTrip writes all transactions instantly to your local device database. When internet connection is restored, background synchronisation reconciles changes across your entire group automatically.

MULTI-CURRENCY & REAL-TIME EXCHANGE RATES
Spend in Japanese Yen, pay back in Euros, or split in US Dollars. SplitTrip supports 150+ global currencies with live exchange rates and captures immutable rate snapshots at the moment of each transaction so past calculations never shift unexpectedly.

SETTLEMENT CONSENSUS ("YOUR POSITION")
Eliminate awkwardness when settling up. SplitTrip simplifies tangled balances into the fewest possible transactions. Propose settlements directly within the app, review pending payments, request a review if something looks off, and track mutual confirmation in real time.

GROUP POCKETS & FIFO CASH TRANCHES
Keep shared virtual group funds separate from physical cash in hand. Track contributions into the group pocket and log cash withdrawals with First-In, First-Out (FIFO) currency tracking to ensure exact multi-currency precision down to the cent.

SUBUNITS FOR COUPLES & FAMILIES
Sharing expenses as a couple or family within a larger group? Create subunits to aggregate balances or split bills proportionally between units without tedious manual recalculations.

SPENDING INSIGHTS & LEDGER EXPORTS
Understand where your shared budget goes with interactive category breakdowns, daily spending pace, and per-member charts. Export clean PDF summaries on Free, or unlock unlimited itemised PDF and CSV ledger exports with SplitTrip Pro.

SMART ON-DEVICE RECEIPT SCANNING
Snap a photo or select a PDF of your dining, grocery, or taxi receipt on compatible devices. SplitTrip uses on-device AI to extract the total, currency, and line items automatically, letting you assign specific items or add-ons to group members in seconds. Includes a monthly Free allowance, with higher limits on SplitTrip Pro.

AD-FREE WITH PRO & PRIVACY-FIRST
Your financial data belongs to you. No bank linking or credit cards required. SplitTrip is a dedicated shared-expense ledger: we never access your personal bank accounts or process money transfers. SplitTrip Pro offers an entirely ad-free experience alongside expanded limits, while the Free tier includes non-intrusive banner and occasional interstitial ads. SplitTrip never sells your transaction history to data brokers.
```


---

## 3. Spanish Store Listing (`es-ES`)

> [!NOTE]
> All Spanish copy follows SplitTrip's **Tone of Voice & Verbal Identity Guide** (`docs/design-system/tone-of-voice.md`) and **Ubiquitous Language** standards: adult elegance, conversational warmth, and precise shared-expense terminology (*Pocket del grupo*, *Acuerdo de pago*, *Aportación*, *Retirada de efectivo*, *Reparto*).

### App Title (29 / 30 characters)
```text
SplitTrip: Gastos compartidos
```

### Short Description (75 / 80 characters)
```text
Divide gastos en grupo y viajes sin conexión y multidivisa. Cuentas claras.
```

### Full Description (3,375 / 4,000 characters)
```text
Compartir gastos con amigos, en pareja, en piso compartido o en familia consiste en disfrutar juntos, no en pelear con hojas de cálculo ni acumular recibos arrugados. SplitTrip es el gestor inteligente de gastos compartidos pensado para grupos del día a día y viajeros que cruzan fronteras.

Tanto si repartes facturas de casa con compañeros de piso, gestionas el presupuesto en pareja, organizas una escapada de fin de semana o recorres varios países, SplitTrip resuelve los cambios de moneda, los pockets del grupo y los acuerdos de pago con total claridad y elegancia.

FUNCIONAMIENTO REAL SIN CONEXIÓN (OFFLINE-FIRST)
Añade gastos en cualquier lugar: en un restaurante, en el supermercado, en un vuelo o en zonas de montaña sin cobertura. SplitTrip registra todas las transacciones de forma instantánea en la base de datos local de tu móvil. En cuanto recuperes la conexión, la sincronización en segundo plano actualiza los datos del grupo de forma automática y transparente.

MULTIDIVISA Y TIPOS DE CAMBIO OFICIALES
Paga en yenes, aporta en dólares o acuerda pagos en euros. Compatible con más de 150 divisas internacionales con tipos de cambio actualizados. SplitTrip almacena una instantánea inmutable del cambio oficial en cada gasto para que las cuentas nunca varíen con el tiempo.

ACUERDOS DE PAGO Y CONSENSO ("TU POSICIÓN")
Olvídate de las tensiones al ajustar cuentas. SplitTrip simplifica las deudas cruzadas para saldarlas con el menor número de transferencias posible. Propón acuerdos de pago, revisa transferencias pendientes, pide revisión si algo no cuadra y confirma recepciones con un sistema de consenso claro y transparente.

POCKET DEL GRUPO Y RETIRADAS DE EFECTIVO
Gestiona el fondo virtual compartido separado del dinero físico. Registra aportaciones al pocket del grupo y retiradas de efectivo con trazabilidad FIFO de divisas, garantizando precisión exacta hasta el último céntimo.

SUBUNIDADES PARA PAREJAS Y FAMILIAS
¿Compartes gastos en pareja o en familia dentro de un grupo grande? Agrupa miembros en subunidades para repartir costes de forma conjunta o proporcional sin necesidad de hacer cálculos manuales.

ANÁLISIS DE GASTOS Y EXPORTACIÓN DE INFORMES
Descubre en qué se va el presupuesto compartido con gráficos interactivos por categoría, ritmo diario de gasto y desglose por participante. Exporta resúmenes en PDF con el plan gratuito o desbloquea informes completos en PDF y CSV con SplitTrip Pro.

ESCANEO INTELIGENTE DE TIQUES EN EL DISPOSITIVO
Fotografía o selecciona el PDF de un tique de supermercado, cena o transporte en dispositivos compatibles. SplitTrip utiliza IA en el dispositivo para detectar importes, divisa y conceptos automáticamente, permitiéndote asignar extras o consumiciones individuales en segundos. Incluye un cupo mensual gratuito y límites ampliados con SplitTrip Pro.

SIN PUBLICIDAD CON PRO Y MÁXIMA PRIVACIDAD
Tus datos financieros son únicamente tuyos. Sin necesidad de vincular cuentas bancarias ni tarjetas de crédito. SplitTrip es un registro de gastos compartidos independiente: nunca accedemos a tus cuentas bancarias personales ni gestionamos transferencias monetarias. SplitTrip Pro elimina por completo la publicidad y amplía los límites, mientras que la versión gratuita incluye banners y anuncios intersticiales puntuales y no intrusivos. SplitTrip jamás comercializa tus registros financieros.
```

---

## 4. Google Play Data Safety Declarations

Every declaration below directly maps to Google Play Console's Data Safety questionnaire requirements, verified against our codebase architecture (Room local database, Firebase Auth, Cloud Firestore, Firebase Storage, Firebase Crashlytics):

| Data Category | Specific Data Type | Collected? | Shared? | Stored Ephemerally? | Required or Optional? | Purpose | Security & Deletion |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Personal Info** | Name | **Yes** | **No** | No | Required | App functionality, Account management | Encrypted in transit (TLS 1.3). Deletion supported in-app & via email. |
| **Personal Info** | Email address | **Yes** | **No** | No | Required | App functionality, Account management | Encrypted in transit (TLS 1.3). Deletion supported in-app & via email. |
| **Personal Info** | User IDs | **Yes** | **No** | No | Required | App functionality (Firebase Auth UID) | Encrypted in transit (TLS 1.3). Deletion supported in-app & via email. |
| **Financial Info** | User payment info (Credit cards, bank accounts) | **No** | **No** | N/A | N/A | Not collected (SplitTrip does not process payments or request banking credentials) | N/A |
| **Financial Info** | Other financial info | **Yes** | **No** | No | Required | App functionality (Shared expense tracking, balances, settlements) | Encrypted in transit (TLS 1.3). Deletion supported in-app & via email. |
| **Photos & Videos** | Photos | **Yes** | **No** | No | Optional | App functionality (Receipt images, group avatars) | Encrypted in transit (TLS 1.3). Deletion supported in-app & via email. |
| **App Info & Performance** | Crash logs | **Yes** | **No** | No | Required | Analytics & Performance (Firebase Crashlytics) | Encrypted in transit (TLS 1.3). Automatically purged after 90 days. |
| **App Info & Performance** | Diagnostics | **Yes** | **No** | No | Required | Analytics & Performance (Performance Monitoring) | Encrypted in transit (TLS 1.3). Automatically purged after 90 days. |
| **Device or other IDs** | Device or other IDs (Advertising ID / AAID) | **Yes** | **Yes** | No | Optional (Consent-based) | Advertising or marketing, Analytics (Google AdMob) | Encrypted in transit (TLS 1.3). User can reset or opt out via device settings or UMP consent. |
| **Location** | Coarse location | **Yes** | **Yes** | No | Optional (Consent-based) | Advertising or marketing (Google AdMob) | Encrypted in transit (TLS 1.3). Derived from IP address by Google AdMob. |

### Data Safety Form Summary Answers
- **Does your app collect or share any of the required user data types?** -> **Yes**
- **Does your app collect financial info like credit cards or bank account details?** -> **No** (SplitTrip only collects user-entered expense amounts, category names, and friend-to-friend settlement calculations under "Other financial info"; no banking credentials, payment processing, or Open Banking integrations exist)
- **Is all of the user data collected by your app encrypted in transit?** -> **Yes** (HTTPS / TLS 1.3 enforced)
- **Do you provide a way for users to request that their data be deleted?** -> **Yes** (Direct self-service account deletion in-app at `Settings > Account Status` and via `support@splittrip.eu`)
- **Is personal data sold to any third party?** -> **No** (Zero monetization or third-party sharing of transaction data)
- **Is personal data used for advertising or marketing?** -> **Yes** (Google Mobile Ads / AdMob SDK collects Advertising ID and coarse IP location for ad serving on Free tier, subject to user consent via User Messaging Platform)

---

## 5. Graphic Assets & Screenshots Specification

### Core Store Assets

| Asset Name | Dimensions | Format | Max File Size | Specification Details |
| :--- | :--- | :--- | :--- | :--- |
| **App Icon** | 512 x 512 px | 32-bit PNG | 1,024 KB | `docs/release/assets/icon.png`. Square icon, full bleed, no pre-rounded corners (Play Store applies corner masks automatically). Transparent or solid Horizon slate/teal background. |
| **Feature Graphic** | 1024 x 500 px | 24-bit PNG or JPG | 15 MB | `docs/release/assets/en-GB/billboard_en.png` and `docs/release/assets/es-ES/billboard_es.png`. Landscape presentation banner with no transparency. Visualizes the Horizon Narrative palette, app logo, and localized tagline (*"Split expenses without borders"* / *"Divide gastos sin fronteras"*). |

---

### Phone Screenshots Checklist (1080 x 2160 px PNG, 1:2 Portrait Aspect Ratio)

A minimum of 4 and maximum of 8 screenshots are required per locale (`docs/release/assets/en-GB/phone_screenshot_01_en.png`..`06_en.png` and `docs/release/assets/es-ES/phone_screenshot_01_es.png`..`06_es.png`, plus optional `07_en.png` / `07_es.png`). All posters MUST show the current Horizon Narrative UI, mixed everyday + travel sample data, and zero emojis:

| Slot | File (`en-GB` / `es-ES`) | Screen & Sample Data | EN Headline & Subheadline | ES Headline & Subheadline |
| :---: | :--- | :--- | :--- | :--- |
| **01** | `phone_screenshot_01_{en,es}.png` | **Groups Hub (`GroupsScreen`)**: Mixed everyday + travel groups (e.g., active `"Flatshare · Calle Mayor"` / `"Piso compartido"`, `"Home & Couple Budget"` / `"Gastos en pareja"`, `"Lisbon Weekend"` / `"Escapada a Lisboa"`, `"Vietnam & Cambodia"` / `"Vietnam y Camboya"`). Semantic `PassportTag` (`Active` in `SUCCESS` sage green, no bright cyan), neutral `"X members"` / `"X miembros"`, `"Shared groups"` / `"Grupos compartidos"` subtitle. | **Organise shared groups & track costs effortlessly**<br>*Instant offline logging for everyday groups and trips.* | **Organiza grupos y gastos compartidos sin estrés**<br>*Registro local instantáneo para el día a día y tus viajes.* |
| **02** | `phone_screenshot_02_{en,es}.png` | **Multi-Currency Expense Log (`ExpensesScreen`)**: Multi-currency group displaying current Horizon expense cards, category icons, live currency conversions (e.g., EUR + JPY/USD or EUR + GBP), and search/filter bar. | **150+ global currencies with live exchange rates**<br>*Immutable rate snapshots captured on every transaction.* | **Más de 150 divisas con cambio oficial al día**<br>*Tipos de cambio inmutables guardados en cada gasto.* |
| **03** | `phone_screenshot_03_{en,es}.png` | **Fair Expense Splits & Subunits (`AddExpenseScreen` — Split step)**: Equal / Exact / Percentage selector with `Split by subunit` enabled and an expanded couple/family subunit on an everyday or group expense. | **Fair splits by person, share, or subunit**<br>*Split equally, by exact amount, or by couples and families.* | **Repartos por persona, pareja o subunidad**<br>*Reparte a partes iguales, por importes exactos o en pareja.* |
| **04** | `phone_screenshot_04_{en,es}.png` | **Group Pocket & Cash Tracking (`BalancesScreen`)**: Current Horizon Balances dashboard (`"Group pocket overview"` / `"Resumen del grupo"`), showing virtual pocket totals and multi-currency cash in hand. | **Shared group pocket & physical cash tracking**<br>*Track pocket contributions and cash withdrawals down to the cent.* | **Pocket virtual del grupo y control de efectivo**<br>*Controla aportaciones al pocket y retiradas de efectivo al céntimo.* |
| **05** | `phone_screenshot_05_{en,es}.png` | **Settlement Consensus (`YourPositionScreen`)**: Current `"Your Position"` / `"Tu posición"` screen showing simplified bilateral debt cards with `"Mark as paid"` / `"He pagado"` and `"Request review"` / `"Pedir revisión"` CTAs (replacing legacy `"Dispute"` / `"Disputar"`), plus semantic status `PassportTag`s. | **Settle debts with minimal transfers**<br>*Tangled balances simplified into clear mutual agreements.* | **Salda cuentas con el menor número de pagos**<br>*Deudas cruzadas resueltas en acuerdos claros y transparentes.* |
| **06** | `phone_screenshot_06_{en,es}.png` | **Spending Insights (`SpendingInsightsScreen` — #2022)**: Current Spending Insights dashboard showing the interactive category donut chart, period filter, daily spending pace, and per-member breakdown (everyday or mixed group; removes legacy *"by travel category"*). | **Visual spending insights & category breakdown**<br>*Interactive charts to see where your shared budget goes.* | **Análisis visual de gastos por categoría**<br>*Gráficos interactivos para ver en qué se va el presupuesto.* |
| **07** *(Optional)* | `phone_screenshot_07_{en,es}.png` | **Smart On-Device Receipt Scanning (`AddExpenseScreen` — AI scan / itemisation)**: Receipt extraction preview showing extracted total, currency, and line-item assignment. *(Google Play supports up to 8 phone screenshots.)* | **Scan & itemise receipts with on-device AI**<br>*Extract totals, currency, and line items in seconds.* | **Escanea y desglosa tiques con IA al instante**<br>*Detecta importes, divisa y conceptos en segundos.* |

---

### Tablet Screenshots Specification
- **7-inch Tablet:** Minimum 1 screenshot (min 1200 x 1920 or 1920 x 1200), max 8 screenshots. Recommended: Groups Hub & Balances Dashboard in 2-pane master-detail layout.
- **10-inch Tablet:** Minimum 1 screenshot (min 1600 x 2560 or 2560 x 1600), max 8 screenshots. Recommended: Expense Log with side-by-side expense preview.

---

### Promotional Video (YouTube URL)

- **Google Play Field Status:** **Optional** (unstarred).
- **v1.0.0 Launch Strategy:** Leave empty for initial MVP submission to unblock closed testing and production rollout without video production lead time.
- **Policy Requirements for Future Updates:**
  - Standard YouTube video URL (`https://www.youtube.com/watch?v=...`).
  - Video must be Public or Unlisted.
  - Ads and monetization must be disabled.
  - Landscape 16:9 orientation (1920 x 1080).
- **Target 30-Second Storyboard (Post-MVP):**
  - `00:00–00:05`: Group arriving in Tokyo / Barcelona — split-second expense entry in JPY/EUR with zero cell coverage (*"Offline-First Ledger"*).
  - `00:05–00:12`: Multi-currency receipt scan with AI itemization assigning dishes to individuals and couples (*"Smart Receipt OCR"*).
  - `00:12–00:20`: Group pocket fund tracking & cash withdrawal with FIFO multi-currency precision (*"Virtual Pocket & Cash"*).
  - `00:20–00:26`: "Your Position" consensus matrix reducing 15 debts to 2 simple transfers (*"Settlement Consensus"*).
  - `00:26–00:30`: Horizon branding, tagline *"Split expenses without borders"*, and call-to-action on Google Play.
