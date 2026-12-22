# Changelog

All notable changes to jLock are listed here. Versions follow [semantic versioning](https://semver.org): MAJOR.MINOR.PATCH.

## [1.1.0] - 2026-12-23

### Added
- Scrambled PIN keys: the digits change places every time the lock opens, so nobody can work out your PIN from where you tap. It is on by default, on every PIN screen of jLock. To turn it off, open Settings › Scramble PIN keys.

### Fixed
- **Fingerprint prompt:** Android's prompt sometimes came late, closed again or never came, and you had to tap the fingerprint button. This happened mostly with apps that open with a splash screen, right after unlocking the phone, and when switching apps through Recents. It now opens by itself each time. In split screen you still tap the button.
- **Split screen** (Usage Access mode): with two locked apps side by side, unlocking one with a PIN, pattern or password also opened the other.
- **After a restart** (Usage Access mode): a locked app opened right after the phone's first unlock could stay open without a lock. In Accessibility mode, a locked app that was already open when Android started jLock stayed open too.
- **Recents** (Usage Access mode): with the lock on screen, opening Recents and picking the same app again opened it without a lock. "As soon as I leave the app" didn't lock again on this way either.
- A locked app that opened a second copy of the same screen, such as a chat from its notification, could lose its lock (Usage Access mode).
- A locked app could show behind a permission question of its own.
- The locked app no longer shows for a moment as the fingerprint prompt opens.

## [1.0.1] - 2026-11-19

### Fixed
- Usage Access mode stopped locking after the phone's clock was set back (by hand or by a network time correction), until the clock caught up again.
- Android 16: Back on the lock screen over Settings (Usage Access mode) closed the lock for a moment instead of going to the home screen.
- Android 15 and newer: the lock screen over Settings (Usage Access mode) could sit under the navigation bar.
- A password could be saved with characters the lock screen's keyboard can't type, so it could never be entered there. Setup now accepts only those characters.
- A pattern of fewer than 4 dots (a slip of the finger) counted as a wrong try and could lead to the waiting time. It now just asks for at least 4 dots.
- Saving a PIN, pattern or password no longer freezes the screen for a moment, and the app list scrolls smoothly while icons load.

### Changed
- The download is about a third of the size: the APK leaves out the emulator-only processor type and stores its code compressed.
- jLock's own screens close two minutes after you leave them, so the memory they used is freed. The lock itself keeps running.

## [1.0.0] - 2026-10-30

First public release.

### Added
- Lock any app with a PIN, pattern, password or fingerprint. One method is shown first; the others are under "More options".
- Two ways to watch apps: Usage Access (default, works with banking apps) and Accessibility (fastest, also locks chat heads).
- Native lock screen that is up before the locked app shows.
- Lock again when the screen turns off, or as soon as you leave the app.
- jLock locks itself.
- Growing wait after 5 wrong tries (30 seconds up to 5 minutes) that can't be skipped by changing the clock or reopening the app.
- Hidden notifications: chosen apps show only "New notification", with sound and vibration kept.
- Activity log of failed unlocks and hidden notifications.
- Bluetooth, Wi‑Fi and other Settings popups are never locked, so system prompts keep working.
- Starts right after a restart, and drops the lock instead of getting stuck if something goes wrong.
- Setup wizard, six themes, pattern path and vibration options.
- Check for updates: opens the latest release in your browser. jLock itself stays offline.
- Works fully offline: no account, no ads, no tracking and no internet permission.

[1.1.0]: https://github.com/JulfikarHDinar/jlock/releases/tag/v1.1.0
[1.0.1]: https://github.com/JulfikarHDinar/jlock/releases/tag/v1.0.1
[1.0.0]: https://github.com/JulfikarHDinar/jlock/releases/tag/v1.0.0
