# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Magic: The Gathering Commander (EDH) players piloting **Zndrsplt, Eye of Wisdom** & **Okaun, Eye of Chaos** (and coin-flip decks using **Krark's Thumb** and **Yusri, Fortune's Flame**) at physical tabletop game nights — phone held one-handed or lying flat on the playmat across from three opponents.

## Product Purpose

**Zndrflips** replaces slow, error-prone physical coin flipping and mental exponential math (`3 × 2^N`) with a tactile, table-verifiable coin-flip companion and synchronized home-screen widget. Success means a player can execute single flips, multi-thumb rolls, flip-until-loss chains, and 2× beginning-of-combat triggers one-handed in seconds while every opponent across the table can immediately read the outcome, flip sequence number, Zndrsplt draw count, and Okaun P/T.

## Positioning

Unlike generic random-coin utilities or cluttered spreadsheet life counters, Zndrflips pairs MTG-accurate Commander rules execution (2^n Krark's Thumb with deliberate Manual Choice to avoid decking out, 2× Combat Trigger Priority Window separation, arbitrary-precision BigInteger Okaun doubling) with an expressive **Stage-first** tabletop instrument built specifically for the Izzet League's Zndrsplt & Okaun duo.

## Operating Context

- Played at dimly lit game stores, kitchen tables, and Commander pods; both the pilot (close, one-handed) and opponents (across the playmat, optionally via 180° Tabletop Flip) read the screen.
- High-repetition interaction: chains of 5–20+ flips per combat step require zero friction, unmistakable visual confirmation on consecutive identical outcomes (`Heads → Heads`), and optional Overclock speed.
- Stage-first layout priority (confirmed): a huge interactive coin stage leads the viewport, paired with a compact live Zndrsplt/Okaun telemetry bar and a one-thumb bottom flip dock; advanced Batch presets, Chain options, and Krark's Thumb resolution settings tuck cleanly into quick drawers/sheets rather than stacking rectangular cards over the stage.

## Capabilities and Constraints

- **Package & Version:** `ca.skrzypek.zndrflips.play`, `versionName = "2.0.0"`, `versionCode = 5`, `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`.
- **Architecture:** Kotlin, Jetpack Compose + Material 3 (`enableEdgeToEdge()`, full `WindowInsets`), MVVM/MVI (`StateFlow`), pure Kotlin domain layer (`CoinEngine`, `OkaunCalculator`, `CoinRng` backed by `SecureRandom`), `DataStore<Preferences>` JSON persistence via Kotlinx Serialization, and synchronized Jetpack Glance home-screen widget (`CoinWidget`, resizable 3×3 to 4×4+).
- **MTG Rules Scope:** Call Selector (Heads/Tails), Flip Modes (Quick, Chain Reaction Step-by-Step & Auto-Chain, 2× Combat Trigger with Priority Window pause, Batch `1–200` with `5 · Yusri`, `10`, `25` presets), Krark's Thumb (`0..10` thumbs rolling $2^n$ coins; individual mini-coins up to 8, count summary above 8; Auto-Win vs. Manual Choice), live Turn HUD (Turn Wins, Zndrsplt Draws, editable-base BigInteger Okaun P/T, Reset Turn), Lab Log (`ModalBottomSheet` with grouped history, session stats, Undo Last, Clear Log), Settings (Keep Screen On, 180° Tabletop Flip, Overclock, Sound mute), and tactile haptics + optional audio.

## Brand Commitments

- **Name:** Zndrflips.
- **Guild & Aesthetic Anchor:** Izzet League (Ravnica's red/blue guild of overclocked mad-science brilliance and controlled chaos), reimagined with an unmistakable **Web 3.0** spatial/tactile interaction model and visual world (confirmed redesign: replace stacked rectangular cards with a stage-first layout + bold new Web 3.0 Izzet visual world).
- **Signature Coin Artwork (preserve):** `app/src/main/res/drawable-nodpi/heads.webp` (512×512 cartoon-illustrated Zndrsplt & Okaun in an antique bronze rim) and `app/src/main/res/drawable-nodpi/tails.webp` (512×512 matched reverse Izzet storm drake crest), plus adaptive launcher vector crest (`icon_mark.xml` / `icon_mono.xml`).
- **Voice:** Crystal-clear MTG gameplay labels (`Heads`, `Tails`, `Flip`, `Draw`, `Okaun P/T`) accented with concise Izzet flavor (`Lab Log`, `Chain Reaction`, `Overclock`, `Aether Surge`, `Short-circuited`).

## Evidence on Hand

- Production Kotlin domain engine, DataStore JSON persistence, Glance widget, and 19 passing JUnit 5 unit tests exist in `app/src/`.
- Processed 512×512 circular alpha coin drawables live at `app/src/main/res/drawable-nodpi/heads.webp` and `app/src/main/res/drawable-nodpi/tails.webp`.
- Local Android 16.0 emulator (`zfold`) is available for real device screenshot verification.

## Product Principles

1. **The coin is the theater.** The physical coin stage owns the viewport; controls orbit at thumb reach instead of burying the stage in stacked form cards.
2. **Table-verifiable trust.** Every flip visibly animates and increments a clear sequence counter so opponents across the playmat never doubt back-to-back identical results.
3. **One-thumb velocity, full MTG depth.** Common actions (Call, Flip, Thumb quick-adjust, Reset) are zero-friction single taps; deep workflows (Manual Choice, 2× Priority Window, Batch breakdown, Lab Log) expand on demand without cluttering resting state.
4. **Overflow-proof Commander math.** Okaun P/T and Krark's Thumb counts use exact math and tabular numerals that never jitter or overflow at 20+ wins.

## Accessibility & Inclusion

- Minimum 48×48 dp touch targets across all interactive controls, clear `contentDescription` / semantic roles, high-contrast text (≥4.5:1 body, ≥3:1 large), tabular numeric stability, and graceful support for portrait, landscape, compact screens, and 1.3×+ system font scaling.
