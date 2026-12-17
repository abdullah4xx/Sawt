# Contributing to Sawt

Sawt is a GPL-3.0 Android music player built on the [Auxio](https://github.com/OxygenCobalt/Auxio) codebase by OxygenCobalt. Contributions are welcome, with the understanding that the code stays under the GPL-3.0 and the upstream copyright notices stay in place.

## Bugs and crashes

Report them in the [Issues](https://github.com/abdullah4xx/Sawt/issues) tab. Before you open one:

- **Has it been reported?** Search the open and closed issues first.
- **Is it still there in the latest build?** Reproduce it on the current `dev` branch or the newest APK.

A useful report has a description of what happened, the steps that lead to it, and a logcat or stack trace if you can get one.

## Feature requests

Also in the [Issues](https://github.com/abdullah4xx/Sawt/issues) tab. Say what you want, what problem it solves, and why it helps more than your own setup. Requests are read, but not every one fits the scope of the app.

## Pull requests

- Open an issue first for anything larger than a bug fix, so we agree on the approach before you spend the time.
- Target the `dev` branch.
- Kotlin only, except where a UI component has to be vendored.
- No binary blobs and no non-free dependencies.
- Run `./gradlew spotlessApply` before you push; `./gradlew spotlessCheck` is what CI runs.
- Test your change on a real device or emulator. Untested code does not get merged.
- Keep the licence header in `NOTICE` at the top of any file you add.

## Translations

String resources live in `app/src/main/res/values-*/strings.xml`. Add or fix a locale there and open a pull request. Only edit a locale you can actually read.

## Code that comes from upstream

Sawt tracks Auxio. If a fix belongs upstream as well, mention it in your pull request so it can be offered back to the original project instead of drifting apart.
