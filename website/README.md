# Cadence Download Website ($0 GitHub Pages Setup)

A zero-dependency static download site matching **Cadence's** Daylight Alabaster & Focus Room aesthetic, bundled fonts, ambient scenes, live Focus Timer demo, **Donation Center** (`ayush..badmosh@fam` + cropped QR), and automatic **GitHub Releases** sync.

## Go Live in 5 Minutes (Free)

1. **Create a public GitHub repository** (for example: `ayushdev677/cadence`).
2. **Connect the website to your repo:**
   - Open `website/app.js` and set `githubRepo: "your-username/your-repo"`.
   - Open `app/src/main/java/com/example/domain/AppUpdateEngine.kt` and set `DEFAULT_GITHUB_REPO = "your-username/your-repo"`.
3. **Host the site on GitHub Pages:**
   - Push the contents of `website/` to the `main` branch of a repo (or set GitHub Pages source to the `website` / `docs` folder or Cloudflare Pages output directory `website`).
   - GitHub Pages automatically serves it over free HTTPS.
4. **Publish a signed release APK:**
   - Build a **signed release APK** (keep your `.jks` keystore backed up safely offline).
   - Register that release keystore's **SHA-1 & SHA-256** fingerprints in your Firebase project so Google Sign-In works for real users.
   - Create a GitHub Release tagged `v1.0.0`, attach the `.apk` file, and optionally paste its SHA-256 checksum into the release notes.
5. **How updates work later:**
   - Bump `versionCode` and `versionName` in `app/build.gradle.kts`, export your signed APK using the *same* keystore, and publish a new GitHub Release (e.g. `v1.1.0`).
   - Both the website download button **and** Cadence's in-app update checker pick it up automatically — zero code edits needed on the website!
   - *(Tip: Users who want hands-free background updates can paste your GitHub repo link into **Obtainium** on Android.)*

## Updating Your Google Play Console Fund Progress
In `website/app.js`, update `playConsoleRaisedInr` whenever voluntary tips arrive.
