# Iron Crown — Android source project

This is the complete Android Studio/Gradle project. Upload the extracted contents
(including `.github/`) to the root of the `main` branch of the Iron Crown repository.

## Build APK on GitHub

1. Extract this archive.
2. Replace the repository contents with the extracted project contents.
3. Commit and push to `main`.
4. Open GitHub → Actions → **Build Iron Crown APK**.
5. Open the successful run and download the `iron-crown-debug-apk` artifact.

The workflow runs `testDebugUnitTest` before `:app:assembleDebug`.

See `OVERHAUL_CHANGELOG_2026-12-17.txt` for the exact scope and the remaining work.

## Latest overhaul increment

See `OVERHAUL_PROGRESS_REPORT.txt` for the exact implementation status and
remaining work. This increment connects authored GLB settlement and siege
structures to the live OpenGL renderers, improves static GLB node transforms
and generated normals, refreshes campaign/siege/tavern artwork, and makes daily
settlement economy rolls deterministic.

To use this source replacement, extract the ZIP and upload its contents to the
root of your GitHub repository, including `.github/workflows/android.yml`. Push
to `main`; download `iron-crown-debug-apk` from the successful Actions run.

## Animated battle assets and validation

Living battle troops now use the rigged GLB library through `GlbSkeletalRuntime`; role/culture models are loaded lazily and instanced. The renderer uses idle clips while paused/deploying and walk/gallop clips during battle. See `SKELETAL_RUNTIME_IMPLEMENTATION.txt` for limitations and tuning notes.

Run `python3 tools/validate_glb_assets.py` to validate the character/horse GLB skin attributes, joint indices, normalized weights, animation targets and clip structure. GitHub Actions runs this validation before Gradle tests and APK assembly.
