# Med Check

> **Disclaimer:** This project is vibe coded for personal use.

Local-only Android medicine tracker (calendar, widget, daily reminder, light and dark themes). Plain Java, no libraries, no internet permission.

- Build: `./build.sh` (packages are listed at the top of the script).
- Test: `javac -d /tmp/t src/com/medcheck/app/Tracker.java test/TrackerTest.java && java -cp /tmp/t TrackerTest`
- Keep `medcheck.keystore` and `keystore.pass` private and backed up. An update must be signed with the same key,
  otherwise Android makes you uninstall first, which erases the history. Both are git-ignored.
- minSdk 26, targetSdk 35.
