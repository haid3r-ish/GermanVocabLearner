# GermanTTS

GermanTTS is a specialized language-learning Android application designed to help users memorize German vocabulary through an advanced, hands-free Text-to-Speech (TTS) engine.

## Purpose
The primary goal of GermanTTS is to provide an immersive and highly customizable listening experience. Instead of manual flashcards, GermanTTS acts as a personal tutor that recites a German word, waits a configurable amount of time, and then speaks the English translation. It is built to run reliably in the background, allowing users to absorb the language while walking, commuting, or keeping their phone in their pocket.

## Key Features
- **Dynamic Background Playback**: A bulletproof foreground service utilizing Wakelocks ensures your TTS never stutters or stops when your screen turns off (bypassing Android Doze mode).
- **Audio Focus Aware**: It acts as a good citizen on your device. If you receive a phone call or open another media app (like Spotify or YouTube), GermanTTS instantly pauses itself.
- **Customizable Timings**: Precisely tune the millisecond pauses after the German word and after the English meaning.
- **Playback Modes**: Loop indefinitely, play exactly once, or repeat a fixed number of times. Supports both Sequential and True Random shuffling.
- **Test Mode**: Optionally hide the text of languages to test your visual memory, or mute specific languages to test your listening comprehension.
- **Custom Datasets via JSON**: Easily manage, select, and inject new vocabulary lists using raw JSON. It includes a built-in "Copy Prompt" generator to automatically instruct AI models to generate perfectly formatted vocabulary decks for you.

## How to Build

### Prerequisites
- [Android Studio](https://developer.android.com/studio) (Latest version recommended)
- JDK 17 or higher
- Android SDK (Target API 34+)

### Building from Source
1. **Clone the repository**:
   ```bash
   git clone <repository-url>
   cd GermanTTS
   ```
2. **Open in Android Studio**:
   - Open Android Studio and select **Open an existing Project**.
   - Navigate to and select the `GermanTTS` folder.
   - Allow Gradle a moment to sync the project dependencies.

3. **Build and Run**:
   - Connect your Android device via USB (with Developer Options and USB Debugging enabled) or start an Android Emulator.
   - Click the **Run 'app'** button (green play icon) in the Android Studio toolbar.
   
   *Alternatively, to build an APK via command line:*
   ```bash
   ./gradlew assembleDebug
   ```
   The generated APK will be located in `app/build/outputs/apk/debug/`.

## Dataset Format
The app reads datasets dynamically using a raw JSON array format. Example:
```json
[
  {
    "german": "Apfel",
    "meaning": "apple",
    "pronunciation": "ahp-fel"
  },
  {
    "german": "Tschüss",
    "meaning": "bye",
    "pronunciation": "choos"
  }
]
```
You can create, edit, and validate new datasets directly inside the app using the Dataset Editor.
