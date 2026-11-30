# Zndrflips for Android

The release application is `ca.skrzypek.zndrflips.play`, version 2.0.0 (5). The debug variant adds `.debug` to the package so both builds can be installed together. The app targets Android 15 (API 35) and runs on API 26 or newer.

## Gameplay and state

- `domain/` contains the Kotlin flip rules, the injected `CoinRng`, roll records and Okaun’s arbitrary-precision power/toughness calculation. A logical flip samples one side for each of the `2^thumbs` coins. Up to eight faces retain their individual indices. Larger rolls retain exact face counts.
- `data/` holds the atomic Preferences DataStore updates shared by the activity and widget. The preference file is `zndrflips_prefs` and its `zndrflips_state_json` key holds a Kotlinx Serialization snapshot with schema version 2. The snapshot contains the call, settings, counters, recent results and up to 250 history records. Version 1 logs retain their entries and gain the individual rolls from retained batches and chains in the flip counter. Older rolls that were already cleared or evicted cannot be reconstructed. Unsupported or malformed saves raise a read error before any write.
- `ui/CoinViewModel.kt` combines that snapshot with the in-progress operation in a `StateFlow`. Manual Choice pauses before counting the result. A manual batch commits once all choices are made. The two combat triggers use separate states and require an explicit action to pass the priority window. Long automatic chains resolve up to 200 flips per tap and stay active until a loss. Pending choices and combat priority survive configuration changes in the ViewModel. Android process death ends an unfinished operation.
- `widget/` uses Glance to render the same stored call, Thumb count, recent flips and result. Widget flips are Quick rolls with Auto-Win. A widget action runs the same roll reducer inside a DataStore edit. On commit, the repository requests a refresh of all widget instances. The activity and active widget compositions also observe the DataStore flow.

## Play screen

The Material 3 activity handles system-bar insets. Quick, Chain and Batch share a coin stage, turn readout and flip dock. Setup holds mode-specific rules and Thumb choices. Portrait reserves the bottom of the viewport for the call and flip controls. Landscape places the coin alongside the controls. Scrollable content keeps settings and history reachable on short displays and at larger text sizes.

`CoinStage.kt` draws the orbital dial in Compose Canvas. A new flip sequence drives the Y-axis rotation and toss arc, including repeated outcomes. The renderer switches coin faces edge-on and corrects the reverse face’s orientation. Overclock shortens the toss. Tabletop mode rotates the stage and result together. The displayed sequence counts logical flips, including all the rolls in a batch or chain.

## Artwork and typography

The 512 × 512 alpha WebP drawables in `res/drawable-nodpi/` are shared by the activity and widget. These matched illustrations were created for the project because the original reference files were unavailable. The adaptive launcher uses the vector drake crest. The activity bundles Instrument Serif with its OFL license in `assets/licenses/`; counters use tabular monospace numerals.

## Build and install

With a compatible JDK (17 or 21) and Android SDK platform 35 installed, run the following from the project root.

```sh
./gradlew testDebugUnitTest assembleDebug lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`assembleRelease` runs R8 and resource shrinking. Publishing the unsigned release build requires the app owner's signing key.
