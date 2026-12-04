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
| **Category** | `Finance` | Single app category supported by Google Play (financial management, group expense splitting) |
| **Google Play Tags (Max 5)** | `Personal finance`, `Budgeting`, `Expense tracking`, `Travel & local`, `Accounting` | Selected from Google Play Console's predefined tag picker under `Finance` |
| **Default Language** | `English (en-GB)` | United Kingdom baseline / default store listing |
| **Additional Languages** | `English (en-US)`, `Spanish (es-ES)`, `Spanish - Latin America (es-419)` | Four ASO-localized store listings (supersedes #1691 byte-identical English store-listing parity) |
| **Content Rating** | PEGI 3 / ESRB Everyone | Contains ads (Free tier). No offensive content, violence, or gambling |
| **Target Audience** | 18+ (General Audience) | Everyday groups, couples, flatmates, families, and travellers |
| **Privacy Policy URL** | `https://splittrip.eu/privacy-policy.html` | Public web-accessible URL |
| **Developer Contact** | `support@splittrip.eu` | Official support inbox |
| **Website** | `https://splittrip.eu` | Official developer website & web presence |

---

## 2. English - United Kingdom Store Listing (`en-GB`, Default Locale)

> [!NOTE]
> Per [#2252](https://github.com/pedrazamiguez/split-trip/issues/2252) (superseding [#1691](https://github.com/pedrazamiguez/split-trip/issues/1691) store-listing parity), `en-GB` targets UK and European English search intent (*flatmates*, *flatshares*, *holidays*, *direct debits*, *penny*) while aligning with SplitTrip's `splittrip.eu` identity and `res/values/strings.xml`.

### App Title (30 / 30 characters)
```text
SplitTrip: Group Bill Splitter
```

### Short Description (78 / 80 characters)
```text
Split bills, shared & travel expenses offline. Multi-currency receipt scanner.
```

### Full Description (3,532 / 4,000 characters)
```text
Split bills and track shared expenses with friends, flatmates, your partner, or family without messy spreadsheets. SplitTrip is a fast, offline-first group expense tracker and bill splitter built for everyday shared living and multi-currency travel.

Whether you are splitting household bills and direct debits in a flatshare, managing a couple's monthly budget, organising a weekend getaway, or travelling across continents, SplitTrip calculates who owes whom and simplifies every settlement automatically.

IDEAL FOR EVERY SHARED GROUP
- Flatshares and household bills: split rent, utilities, groceries, and recurring direct debits fairly.
- Couples and families: track everyday shared budgets and group members into subunits for proportional splits.
- Group travel and holidays: log travel expenses in 150+ currencies with live exchange rates, even without internet.
- Dinners, nights out, and events: scan receipts and assign individual items in seconds.

WORKS COMPLETELY OFFLINE
Add shared expenses anywhere: at a restaurant, in the supermarket, on a flight, or in remote areas with zero mobile reception. SplitTrip writes every entry instantly to your local device database and runs automatic background synchronisation across your group as soon as you are back online.

MULTI-CURRENCY EXPENSE TRACKER (150+ CURRENCIES)
Pay in Japanese Yen, split in British Pounds, and settle up in Euros. SplitTrip supports over 150 global currencies with live exchange rates and captures an immutable rate snapshot on every transaction so past balances never shift unexpectedly.

SMART AI RECEIPT SCANNER (ON-DEVICE)
Snap a photo or select a PDF of a restaurant, grocery, or taxi receipt on compatible devices. SplitTrip uses on-device AI to extract the total, currency, and line items automatically, letting you assign individual dishes or shared extras to group members in seconds. Includes a monthly Free allowance, with higher limits on SplitTrip Pro.

CLEAR SETTLEMENTS ("YOUR POSITION")
Take the awkwardness out of settling up. SplitTrip simplifies tangled group balances into the fewest possible transfers. Propose settlements directly in the app, review pending payments, request a review if something looks off, and confirm payments mutually in real time.

SHARED GROUP POCKET & CASH TRACKING
Manage a shared group fund or travel kitty separately from physical cash in hand. Track contributions to the group pocket and log cash withdrawals with First-In, First-Out (FIFO) currency tracking for exact multi-currency precision down to the penny.

FLEXIBLE SPLITS & SUBUNITS FOR COUPLES
Split bills equally, by exact amounts, by percentages, or by shares. Travelling or sharing a home as a couple or family inside a larger group? Create subunits to aggregate balances and split costs proportionally without manual recalculations.

SPENDING INSIGHTS, FILTERS & PDF / CSV EXPORTS
See where your shared budget goes with interactive category charts, daily spending pace, per-member breakdowns, and smart filters by payment method or status. Export clean PDF summaries on Free, or unlock unlimited itemised PDF and CSV ledger exports with SplitTrip Pro.

PRIVACY-FIRST & AD-FREE WITH PRO
Your financial data belongs to you. No bank linking or credit cards required. SplitTrip is an independent shared-expense ledger: we never access your bank accounts, process money transfers, or sell your transaction history. SplitTrip Pro offers an entirely ad-free experience alongside expanded limits, while the Free tier includes non-intrusive ads.
```

---

## 3. English - United States Store Listing (`en-US`)

> [!NOTE]
> `en-US` targets US English search queries (*bill splitter*, *roommates*, *vacations*, *recurring bills*, *cent*) under the [Google Play Store ASO Metadata Exception](../design-system/tone-of-voice.md#google-play-store-aso-metadata-exception) and initially reuses `en-GB` graphic assets.

### App Title (30 / 30 characters)
```text
SplitTrip: Group Bill Splitter
```

### Short Description (78 / 80 characters)
```text
Split bills, shared & travel expenses offline. Multi-currency receipt scanner.
```

### Full Description (3,499 / 4,000 characters)
```text
Split bills and track shared expenses with friends, roommates, your partner, or family without messy spreadsheets. SplitTrip is a fast, offline-first group expense tracker and bill splitter built for everyday shared living and multi-currency travel.

Whether you are splitting rent and recurring bills with roommates, managing a couple's monthly budget, organizing a weekend getaway, or traveling across continents, SplitTrip calculates who owes whom and simplifies every settlement automatically.

IDEAL FOR EVERY SHARED GROUP
- Roommates and shared apartments: split rent, utilities, groceries, and recurring bills fairly.
- Couples and families: track everyday shared budgets and group members into subunits for proportional splits.
- Group travel and vacations: log travel expenses in 150+ currencies with live exchange rates, even without internet.
- Dinners, nights out, and events: scan receipts and assign individual items in seconds.

WORKS COMPLETELY OFFLINE
Add shared expenses anywhere: at a restaurant, at the grocery store, on a flight, or in remote areas with zero cell reception. SplitTrip writes every entry instantly to your local device database and runs automatic background synchronization across your group as soon as you are back online.

MULTI-CURRENCY EXPENSE TRACKER (150+ CURRENCIES)
Pay in Japanese Yen, split in Euros, and settle up in US Dollars. SplitTrip supports over 150 global currencies with live exchange rates and captures an immutable rate snapshot on every transaction so past balances never shift unexpectedly.

SMART AI RECEIPT SCANNER (ON-DEVICE)
Snap a photo or select a PDF of a restaurant, grocery, or rideshare receipt on compatible devices. SplitTrip uses on-device AI to extract the total, currency, and line items automatically, letting you assign individual dishes or shared extras to group members in seconds. Includes a monthly Free allowance, with higher limits on SplitTrip Pro.

CLEAR SETTLEMENTS ("YOUR POSITION")
Take the awkwardness out of settling up. SplitTrip simplifies tangled group balances into the fewest possible transfers. Propose settlements directly in the app, review pending payments, request a review if something looks off, and confirm payments mutually in real time.

SHARED GROUP POCKET & CASH TRACKING
Manage a shared group fund separately from physical cash on hand. Track contributions to the group pocket and log cash withdrawals with First-In, First-Out (FIFO) currency tracking for exact multi-currency precision down to the cent.

FLEXIBLE SPLITS & SUBUNITS FOR COUPLES
Split bills equally, by exact amounts, by percentages, or by shares. Traveling or sharing a home as a couple or family inside a larger group? Create subunits to aggregate balances and split costs proportionally without manual recalculations.

SPENDING INSIGHTS, FILTERS & PDF / CSV EXPORTS
See where your shared budget goes with interactive category charts, daily spending pace, per-member breakdowns, and smart filters by payment method or status. Export clean PDF summaries on Free, or unlock unlimited itemized PDF and CSV ledger exports with SplitTrip Pro.

PRIVACY-FIRST & AD-FREE WITH PRO
Your financial data belongs to you. No bank linking or credit cards required. SplitTrip is an independent shared-expense ledger: we never access your bank accounts, process money transfers, or sell your transaction history. SplitTrip Pro offers an entirely ad-free experience alongside expanded limits, while the Free tier includes non-intrusive ads.
```

---

## 4. Spanish - Spain Store Listing (`es-ES`)

> [!NOTE]
> Applies the documented Play Store ASO exception in [`docs/design-system/tone-of-voice.md`](../design-system/tone-of-voice.md#google-play-store-aso-metadata-exception) (using *tickets* and *bote común* for Spanish search discoverability alongside branded in-app terminology *pocket del grupo*, *tu posición*, and *acuerdos de pago*).

### App Title (29 / 30 characters)
```text
SplitTrip: Gastos compartidos
```

### Short Description (79 / 80 characters)
```text
Divide gastos en grupo y viajes sin conexión. Multidivisa y escáner de tickets.
```

### Full Description (3,701 / 4,000 characters)
```text
Divide y reparte gastos compartidos con amigos, en pareja, en piso compartido o en familia sin pelear con hojas de cálculo ni acumular recibos. SplitTrip es una app para dividir gastos en grupo que funciona sin conexión, pensada tanto para la convivencia diaria como para viajes en varias divisas.

Tanto si repartes facturas y domiciliaciones con compañeros de piso, gestionas el presupuesto en pareja, organizas una cena o recorres varios países, SplitTrip calcula automáticamente quién debe a quién y resuelve los acuerdos de pago con claridad.

IDEAL PARA TODO TIPO DE GRUPOS
- Piso compartido y hogar: reparte alquiler, suministros, compras del supermercado y recibos o domiciliaciones recurrentes.
- Parejas y familias: lleva un presupuesto compartido y agrupa miembros en subunidades para hacer repartos proporcionales.
- Viajes y escapadas: registra gastos de viaje en más de 150 divisas con cambio oficial, incluso sin internet.
- Cenas, planes y eventos: escanea tickets y asigna consumiciones individuales en segundos.

FUNCIONA SIN CONEXIÓN (SIN INTERNET)
Añade gastos compartidos en cualquier lugar: en un restaurante, en el supermercado, en un vuelo o en zonas de montaña sin cobertura. SplitTrip registra cada gasto al instante en la base de datos local de tu móvil y sincroniza el grupo automáticamente en segundo plano en cuanto recuperas la conexión.

GASTOS MULTIDIVISA EN MÁS DE 150 MONEDAS
Paga en yenes, aporta en dólares o acuerda pagos en euros. Compatible con más de 150 divisas internacionales con tipos de cambio oficiales actualizados. SplitTrip almacena una instantánea inmutable del cambio en cada transacción para que las cuentas nunca varíen con el tiempo.

ESCÁNER DE TICKETS CON IA EN EL DISPOSITIVO
Fotografía o selecciona el PDF de un ticket o recibo de supermercado, restaurante o transporte en dispositivos compatibles. SplitTrip utiliza IA en el dispositivo para detectar importe total, divisa y conceptos automáticamente, permitiéndote asignar extras o consumiciones individuales en segundos. Incluye un cupo mensual gratuito y límites ampliados con SplitTrip Pro.

ACUERDOS DE PAGO Y CONSENSO ("TU POSICIÓN")
Olvídate de las tensiones al ajustar cuentas. SplitTrip simplifica las deudas cruzadas para saldarlas con el menor número de transferencias posible. Propón acuerdos de pago, revisa transferencias pendientes, pide revisión si algo no cuadra y confirma recepciones con consenso mutuo.

POCKET DEL GRUPO, BOTE COMÚN Y EFECTIVO
Gestiona el fondo común compartido separado del dinero físico. Registra aportaciones al pocket del grupo y retiradas de efectivo con trazabilidad FIFO de divisas, garantizando precisión exacta hasta el último céntimo.

REPARTOS FLEXIBLES Y SUBUNIDADES
Reparte gastos a partes iguales, por importes exactos, por porcentajes o por cuotas. Si compartes gastos en pareja o en familia dentro de un grupo grande, crea subunidades para agrupar balances y calcular el reparto sin cuentas manuales.

ANÁLISIS DE GASTOS, FILTROS Y EXPORTACIÓN A PDF Y CSV
Descubre en qué se va el presupuesto compartido con gráficos por categoría, ritmo diario de gasto, desglose por participante y filtros por método de pago o estado. Exporta resúmenes en PDF con el plan gratuito o desbloquea informes completos en PDF y CSV con SplitTrip Pro.

MÁXIMA PRIVACIDAD Y SIN PUBLICIDAD CON PRO
Tus datos financieros son únicamente tuyos, sin vincular cuentas bancarias ni tarjetas. SplitTrip es un registro independiente de gastos compartidos: nunca accedemos a tu banco, no gestionamos transferencias ni comercializamos tus datos. SplitTrip Pro elimina por completo la publicidad y amplía los límites; la versión gratuita se sostiene con anuncios discretos.
```

---

## 5. Spanish - Latin America Store Listing (`es-419`)

> [!NOTE]
> `es-419` targets Latin American Spanish search intent (*dividir cuentas*, *roomies*, *pagos recurrentes*, *recibos y boletas*, *fondo común*, *centavo*, *celular*) under the [Google Play Store ASO Metadata Exception](../design-system/tone-of-voice.md#google-play-store-aso-metadata-exception) and initially reuses `es-ES` graphic assets.

### App Title (26 / 30 characters)
```text
SplitTrip: Dividir cuentas
```

### Short Description (77 / 80 characters)
```text
Divide cuentas y gastos sin internet. Viajes, roomies, multidivisa y recibos.
```

### Full Description (3,724 / 4,000 characters)
```text
Divide cuentas y organiza gastos compartidos con amigos, roomies, tu pareja o tu familia sin pelear con hojas de cálculo ni acumular comprobantes. SplitTrip es una app para dividir gastos en grupo que funciona sin internet, pensada tanto para la convivencia diaria como para viajes en varias monedas.

Ya sea que dividas la renta y los pagos recurrentes con tus roomies, lleves el presupuesto en pareja, organices una cena o viajes por varios países, SplitTrip calcula automáticamente quién le debe a quién y resuelve los acuerdos de pago con total claridad.

IDEAL PARA TODO TIPO DE GRUPOS
- Roomies y hogar compartido: divide renta, servicios, compras del supermercado y pagos recurrentes de forma justa.
- Parejas y familias: lleva un presupuesto compartido y agrupa integrantes en subunidades para hacer repartos proporcionales.
- Viajes y escapadas: registra gastos de viaje en más de 150 monedas con tipo de cambio oficial, incluso sin internet.
- Cenas, salidas y eventos: escanea recibos o boletas y asigna consumos individuales en segundos.

FUNCIONA SIN CONEXIÓN A INTERNET
Agrega gastos compartidos en cualquier lugar: en un restaurante, en el supermercado, en un vuelo o en zonas sin señal. SplitTrip guarda cada registro al instante en la base de datos local de tu celular y sincroniza el grupo automáticamente en segundo plano en cuanto recuperas la conexión.

GASTOS MULTIDIVISA EN MÁS DE 150 MONEDAS
Paga en yenes, aporta en euros o liquida en dólares o en tu moneda local. Compatible con más de 150 divisas internacionales con tipos de cambio actualizados. SplitTrip guarda una instantánea inmutable del cambio en cada gasto para que las cuentas nunca se alteren con el tiempo.

ESCÁNER DE RECIBOS Y BOLETAS CON IA EN EL DISPOSITIVO
Toma una foto o selecciona el PDF de un recibo, boleta o factura de restaurante, supermercado o transporte en dispositivos compatibles. SplitTrip usa IA en el dispositivo para detectar monto total, moneda y conceptos automáticamente, permitiéndote asignar extras o consumos individuales en segundos. Incluye un límite mensual gratuito y límites ampliados con SplitTrip Pro.

ACUERDOS DE PAGO Y CONSENSO ("TU POSICIÓN")
Olvídate de las incomodidades al ajustar cuentas. SplitTrip simplifica las deudas cruzadas para liquidarlas con el menor número de transferencias posible. Propón acuerdos de pago, revisa transferencias pendientes, solicita revisión si algo no cuadra y confirma pagos con consenso mutuo.

POCKET DEL GRUPO, FONDO COMÚN Y EFECTIVO
Administra la caja o fondo común compartido por separado del dinero en efectivo. Registra aportes al pocket del grupo y retiros de efectivo con trazabilidad FIFO de divisas, garantizando precisión exacta hasta el último centavo.

REPARTOS FLEXIBLES Y SUBUNIDADES
Divide cuentas en partes iguales, por montos exactos, por porcentajes o por cuotas. Si compartes gastos en pareja o en familia dentro de un grupo más grande, crea subunidades para agrupar balances y calcular el reparto sin cuentas manuales.

ANÁLISIS DE GASTOS, FILTROS Y EXPORTACIÓN A PDF Y CSV
Descubre en qué se va el presupuesto compartido con gráficos por categoría, ritmo diario de gasto, desglose por integrante y filtros por método de pago o estado. Exporta resúmenes en PDF con el plan gratuito o desbloquea reportes completos en PDF y CSV con SplitTrip Pro.

MÁXIMA PRIVACIDAD Y SIN ANUNCIOS CON PRO
Tus datos financieros son únicamente tuyos, sin vincular cuentas bancarias ni tarjetas. SplitTrip es un registro independiente de gastos compartidos: nunca accedemos a tu banco, no procesamos transferencias ni vendemos tu información. SplitTrip Pro elimina por completo la publicidad y amplía los límites; la versión gratuita incluye anuncios discretos.
```

---

## 6. Google Play Data Safety Declarations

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

## 7. Graphic Assets & Screenshots Specification

### Core Store Assets

| Asset Name | Dimensions | Format | Max File Size | Specification Details |
| :--- | :--- | :--- | :--- | :--- |
| **App Icon** | 512 x 512 px | 32-bit PNG | 1,024 KB | `docs/release/assets/icon.png`. Square icon, full bleed, no pre-rounded corners (Play Store applies corner masks automatically). Transparent or solid Horizon slate/teal background. |
| **Feature Graphic** | 1024 x 500 px | 24-bit PNG or JPG | 15 MB | `docs/release/assets/en-GB/billboard_en.png` and `docs/release/assets/es-ES/billboard_es.png`. Landscape presentation banner with no transparency. Visualizes the Horizon Narrative palette, app logo, and localized tagline (*"Split expenses without borders"* / *"Divide gastos sin fronteras"*). |

---

### Phone Screenshots Checklist (1080 x 2160 px PNG, 1:2 Portrait Aspect Ratio)

A minimum of 4 and maximum of 8 screenshots are required per locale (`docs/release/assets/en-GB/phone_screenshot_01_en.png`..`06_en.png` and `docs/release/assets/es-ES/phone_screenshot_01_es.png`..`06_es.png`, plus optional `07_en.png` / `07_es.png`). `en-US` initially reuses `en-GB` screenshots and feature graphic, and `es-419` initially reuses `es-ES` screenshots and feature graphic. All posters MUST show the current Horizon Narrative UI, mixed everyday + travel sample data, and zero emojis:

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
