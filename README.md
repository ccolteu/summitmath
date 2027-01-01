# Summit Math

Summit Math is the math edition of Summit, a middle-school app with lessons, examples, practice, and a timed test. The Android package is `com.cc.summitmath`.

The math course follows `Middle-School-Math-Reference-v2.pdf`. Each lesson has the definitions and reasons from that reference, worked examples, and original four-choice practice questions.

## Open the project

1. Open this folder in Android Studio.
2. Let Gradle sync.
3. Run the `app` configuration on a device or emulator.

From the command line:

```bash
./gradlew :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## How the app is organized

- **Home**: continue learning, jump to a quiz, or start a timed test
- **Learn**: 8 units and 37 lessons
- **Quiz**: mixed or unit sets of 12 questions, 4 easy, 4 medium, and 4 hard
- **Test**: 34 questions in 45 minutes
- **Progress**: lesson completion and recent test scores

Each lesson has three steps: Learn, Examples, and Practice.

## Content is separate from the UI

Lesson theory and exercises live in the `content/` folder as JSON. The screens only know how to render a course pack. That is what makes it possible to add reading, English, or science later, or to download a new pack.

See `content/SCHEMA.md` for the pack layout.

At build time, Gradle copies `content/` into the app assets. At runtime the app also looks in its private `files/content` folder, so a later cloud download can replace the bundled pack without changing the UI.

## Adding another subject

1. Add a course folder under `content/`, for example `content/reading/`.
2. Point `content/catalog.json` at that course and set `"status": "available"`.
3. Rebuild. The home screen already lists catalog subjects.
