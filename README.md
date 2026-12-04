# Bug Tracker — coursework prototype
Requirements: Android Studio, JDK 17, Android SDK 34, Gradle 8.7, Python 3. Start `python backend/server.py` from the project root. Open the root in Android Studio and sync Gradle. If a wrapper is needed, run `gradle wrapper --gradle-version 8.7` with installed Gradle. Run on an Android emulator (10.0.2.2 points to host). For a physical device use the host LAN IP in Data.kt. HTTP and unauthenticated API are for local development only. Android build has not been verified here.

## Git demonstration (execute locally)
Create an empty GitHub repository named bug-tracker, then:
```sh
git init -b main
git add settings.gradle.kts build.gradle.kts gradle.properties .gitignore
git commit -m "Initialize Android project configuration"
git remote add origin https://github.com/YOUR_USERNAME/bug-tracker.git
git push -u origin main
git switch -c feature/room-sync
git add app backend README.md
git commit -m "Implement offline CRUD and background synchronization"
git push -u origin feature/room-sync
git switch main
git merge --no-ff feature/room-sync
git tag -a v1.0 -m "Initial release"
git push origin main --tags
git switch -c hotfix/sync-retry
```
Make and test a real urgent fix (for example improve retry diagnostics), then:
```sh
git add app
git commit -m "Improve synchronization retry diagnostics"
git push -u origin hotfix/sync-retry
git switch main
git merge --no-ff hotfix/sync-retry
git tag -a v1.1 -m "Retry fix release"
git push origin main --tags
```
Do not tag releases until tested. Capture `git log --graph --oneline --all`, `git branch -a`, `git tag`, and GitHub branch/release pages.

## Test checklist (not yet executed on Android)
Create, edit, delete online; disable network and repeat; rotate during draft; restart after saving offline; stop backend, save, restart backend and observe eventual sync; verify server GET /issues and tombstones. Test a second emulator for remote pull. This prototype uses revision-based reconciliation and assumes one editing client per ticket; concurrent multi-device edits need server conflict detection. Tombstones are retained. Permanent HTTP errors retain pending data; manual Sync now retries after correction. Periodic refresh is approximate, not immediate. No authentication or production security.
