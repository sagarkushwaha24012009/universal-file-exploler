# Contributing to File Studio

Thank you for your interest in contributing! Whether you're fixing a bug, improving a viewer, adding Robolectric tests, or sharing real device screenshots, your help is appreciated.

## Development Workflow

1. **Fork & Branch**: Create a descriptive branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   # or fix/short-bug-description
   # or docs/update-screenshots
   ```
2. **Keep Changes Focused**: One logical change per pull request makes review fast and safe.
3. **Verify Locally**: Before pushing, run the unit tests and build check:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```
4. **Open a Pull Request**: Describe *what* changed, *why* it matters, and include before/after screenshots for any UI updates.

## Code & Design Standards

- **Language & UI**: Kotlin exclusively with Jetpack Compose and Material 3. Keep composables modular and files reasonably concise.
- **State & Concurrency**: Use `ViewModel`, `StateFlow` (`collectAsStateWithLifecycle`), and Kotlin Coroutines (`Dispatchers.IO` for file/XML/PDF work).
- **Theme Tokens**: Use `MaterialTheme.colorScheme` and `LocalStudioTokens.current` rather than hardcoding hex colors inside composables.
- **Accessibility**: Keep interactive touch targets at least `48.dp × 48.dp`, provide meaningful `contentDescription` values on icons/images, and add `Modifier.testTag(...)` on primary interactive controls.
- **Honesty Over Stubs**: Never add dead-end buttons, fake AI responses, or fabricated file-format claims. If a capability is partial or read-only, label it clearly.

## Security & Privacy Rules

- **Never commit secrets**: Do not commit `.env`, API keys, keystores, or personal `google-services.json` files.
- **Least-privilege permissions**: Avoid adding broad gallery permissions (`READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO`); prefer the Android Photo Picker (`PickVisualMedia`) and `FileProvider` for sharing.
- **Safe file handling**: Always preserve zip-slip canonical path checks and size caps when parsing archives or OOXML documents.
- **Auth invariants**: Keep Firestore reads/writes scoped to `request.auth.uid` via Google Sign-In (Credential Manager) and never re-introduce anonymous auth.

## Commit Message Convention

We follow [Conventional Commits](https://www.conventionalcommits.org/):

- `feat:` — new user-facing capability (e.g., `feat: add PiP mode to Media3 video player`)
- `fix:` — bug fix (e.g., `fix: clamp photo pan offset after rotation`)
- `docs:` — documentation or screenshot updates
- `test:` — unit or Robolectric test additions
- `refactor:` — internal cleanup without behavior changes

## Reporting Issues

When filing a bug report, please include:
- Android version & device model
- File extension / MIME type (if viewer- or player-related)
- Steps to reproduce and expected vs. actual behavior
- Relevant logcat stack trace (with personal paths/data redacted)
