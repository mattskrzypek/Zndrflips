<p align="center">
  <img src="play-store-assets/feature-graphic-1024x500.png" alt="Zndrflips — Tabletop Coin-Flip Companion for Zndrsplt & Okaun" width="100%" />
</p>

# Zndrflips

**Zndrflips** is a fast, offline Android coin-flip companion built for *Magic: The Gathering* Commander players piloting **Zndrsplt, Eye of Wisdom** & **Okaun, Eye of Chaos** (plus coin-flip staples like **Krark's Thumb** and **Yusri, Fortune's Flame**).

It replaces slow physical coin flipping and error-prone mental exponential math (`3 × 2^N`) with a stage-first tabletop interface, cryptographic `SecureRandom` flips, arbitrary-precision Okaun doubling, and a synchronized home-screen widget.

- **Android 8.0+ (API 26–36)** · Native Kotlin, Jetpack Compose (Material 3), and Jetpack Glance
- **100% Offline & Private** · Zero network permissions, no ads, no tracking ([Privacy Policy](play-store-assets/PRIVACY_POLICY.md))

---

## Screenshots

| Coin Stage & Turn HUD | Okaun P/T & Spell Buffs | Chain & Krark's Thumb | Lab Log & History | Settings & Tabletop |
| :---: | :---: | :---: | :---: | :---: |
| <img src="play-store-assets/screenshots/01-coin-stage.png" alt="Coin Stage" width="190" /> | <img src="play-store-assets/screenshots/02-okaun-buffs.png" alt="Okaun P/T and Buffs" width="190" /> | <img src="play-store-assets/screenshots/03-chain-setup.png" alt="Chain Reaction and Krark's Thumb" width="190" /> | <img src="play-store-assets/screenshots/04-lab-log.png" alt="Lab Log" width="190" /> | <img src="play-store-assets/screenshots/05-settings.png" alt="Settings" width="190" /> |

---

## How It Works

### 1. Choose Your Flip Mode
Switch modes at the top of the screen, call **Heads** or **Tails** in the bottom dock, and tap the coin (or **Flip Coin**) to roll:
- **Quick:** Single coin flip against your called side. Every toss animates and increments the visible sequence counter (`Flip 001`, `Flip 002`, …) so opponents across the table can verify consecutive identical results.
- **Chain Reaction:** Flip-until-loss mode for Zndrsplt & Okaun triggers:
  - **Step-by-step:** Tap through each flip one at a time until you lose.
  - **Auto-chain:** Resolves up to 200 flips per tap, stopping immediately on the first loss.
  - **2× Combat Trigger:** Dedicated state machine for Zndrsplt + Okaun's simultaneous beginning-of-combat triggers — runs **Trigger 1** until the first loss, pauses in a **Priority Window** so players can resolve draws/doublings and responses, then runs **Trigger 2**.
- **Batch:** Roll **1–200** independent flips in one go with presets for **5 · Yusri**, **10**, **25**, or a custom count, plus an expandable per-flip breakdown.

### 2. Krark's Thumb (`0–10` Thumbs)
Open **Setup** to dial in anywhere from `0` to `10` copies of **Krark's Thumb**, rolling `2^n` physical coins per logical flip (up to 1,024 coins):
- **Auto-Win:** Automatically keeps a winning face if at least one rolled coin matches your call.
- **Manual Choice:** Pauses after each roll so you can inspect the rolled coins (individual mini-coins up to 8, exact counts above 8) and choose which face to keep — letting you deliberately take a loss to avoid decking out from Zndrsplt's draw trigger.

### 3. Live Turn HUD & Okaun P/T Buffs
The Turn HUD tracks **Turn Wins**, **Zndrsplt Draws (`+N`)**, and **Okaun's Power/Toughness** using `BigInteger` doubling (`base × 2^wins`) that never overflows — formatting exact values up to `999,999`, compact suffixes (`M`, `B`, `T`), and scientific notation for astronomical streaks.

Tap **Okaun P/T** to open the **Okaun P/T & Buffs** sheet:
- **Turn Spell Buffs (Until End of Turn):** One-tap buttons for power-only buffs (`+1/+0`, `+2/+0`, `+3/+0`, `+5/+0`) and P/T buffs (`+1/+1`, `+2/+2`, `+3/+3`, `+5/+5`), plus fine `-`/`+` steppers. Choose **Add after doubling** (default, for post-flip pump spells) or **Doubles with flips** (for pre-doubling buffs). Turn buffs clear automatically when you tap **Reset turn**.
- **Base P/T (Counters / Equipment):** Permanent base adjustments that persist across turns, with a one-tap **Reset 3/3** button.

### 4. Tabletop Controls, Lab Log & Home-Screen Widget
- **Lab Log:** View session stats (Total Flips, Win Rate, Best Streak), grouped Turn / Chain / 2× Combat history, **Undo Last**, **Clear Log**, or **Reset All** to start a fresh game.
- **Settings:** Toggle **Keep screen on**, **Tabletop flip** (rotates the coin stage and readout 180° toward opponents), **Overclock** (faster toss animations), **Sound effects** (procedural PCM bronze ping, streak-climbing chime, and loss fizzle), **Haptic feedback**, **Blueprint grid**, and **Reset Everything (New Game)**.
- **Home-Screen Widget:** Resizable Jetpack Glance widget synchronized live with the app's DataStore state — switch Heads/Tails, cycle Krark's Thumb (`0–4`), and flip directly from your home screen.

---

## Architecture

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for full details.

```text
app/src/main/java/ca/skrzypek/zndrflips/play/
├── domain/        # Pure Kotlin rules engine (CoinEngine, OkaunCalculator, SecureCoinRng)
├── data/          # Preferences DataStore + Kotlinx Serialization snapshot & shared reducer
├── ui/            # CoinViewModel (StateFlow), Compose screens, CoinStage, sheets, audio & haptics
└── widget/        # Synchronized Jetpack Glance home-screen widget & ActionCallbacks
```

---

## Building & Testing Locally

Requires **JDK 17 or 21** and **Android SDK Platform 36**.

```bash
# Run JUnit 5 unit tests and build debug APK
./gradlew testDebugUnitTest assembleDebug

# Build signed release Android App Bundle (.aab) and run release lint
./gradlew lintRelease bundleRelease
```

Release signing reads keystore credentials from `~/.config/zndrflips-signing/play-upload.properties` (or the `ZNDRFLIPS_SIGNING_PROPS` environment variable), keeping all keys out of version control.

---

## Privacy & Legal

- **Privacy:** Zndrflips is 100% offline and collects no user data. See [PRIVACY_POLICY.md](play-store-assets/PRIVACY_POLICY.md).
- **Wizards of the Coast Fan Content Policy:** Zndrflips is unofficial Fan Content permitted under the Fan Content Policy. Not approved/endorsed by Wizards. Portions of the materials used are property of Wizards of the Coast. ©Wizards of the Coast LLC.
- **Typography:** Display headings use [Instrument Serif](app/src/main/assets/licenses/Instrument-Serif.txt) under the SIL Open Font License 1.1.
