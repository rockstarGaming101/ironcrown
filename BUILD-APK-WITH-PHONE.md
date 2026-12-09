# Build Iron Crown APK using only an Android phone

This project includes a GitHub Actions workflow at `.github/workflows/android.yml`.
GitHub's cloud runner builds the APK; Android Studio is not needed.

## Steps
1. In your phone browser, sign in to GitHub and create a **private** repository named `ironcrown`.
2. Upload the contents of this project (not the outer ZIP folder) to the repository, keeping folder paths. Make sure `.github/workflows/android.yml` is included. GitHub's mobile website may be awkward for uploading folders; use GitHub's browser site in Desktop site mode if needed.
3. Open the repository's **Actions** tab. If asked, enable workflows.
4. Select **Build Iron Crown APK** and tap **Run workflow** (or wait for the first push build).
5. When the run finishes successfully, open that run, scroll to **Artifacts**, and download `ironcrown-debug-apk`.
6. Extract the downloaded artifact ZIP on your phone. Tap the `.apk` file and allow your browser/file manager to install apps from that source if Android asks.

The output is a debug-signed APK for testing and personal installation, not a Play Store release.
