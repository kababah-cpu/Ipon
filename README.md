# Ipon Camera

Ipon is being rebuilt as a native Android camera app. The Android application now lives in `android-native/` and uses CameraX directly — it does not render the camera through a WebView.

## Native Android build

The APK is built by GitHub Actions:

1. Open the [Android build workflow](https://github.com/kababah-cpu/Ipon/actions/workflows/android-apk.yml).
2. Select the latest successful run.
3. Download the `ipon-camera-native-debug-apk` artifact and extract `app-debug.apk`.

The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Java 17 and CameraX 1.4.1.

## Native camera pipeline

- CameraX PreviewView for the live camera feed.
- CameraX ImageCapture for JPEG capture saved to Pictures/Ipon.
- CameraX ImageAnalysis on a low-resolution YUV stream, using latest-frame backpressure and sparse luminance sampling.
- Highlight-aware exposure compensation: bright percentile measurements apply a small negative exposure correction when highlights approach clipping. A modest positive correction is allowed only in clearly dark scenes.
- Hardware AE remains active; this is exposure bias, not fabricated HDR or a brightness filter.
- Native camera switching, zoom and torch controls when supported by the selected lens.

## Exposure philosophy

The goal is a natural photograph, not an aggressively lifted image. The app protects bright detail first and avoids global shadow lifting that makes the image look flat or washed out. A single exposure cannot recover detail that the sensor has already clipped; multi-frame HDR would need to be implemented separately and is hardware/scene dependent.

## Legacy prototype

`index.html` remains in the repository as the original browser prototype for reference. It is no longer used to build the Android APK.
