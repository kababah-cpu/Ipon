# Ipon — Computational Camera

A browser-based computational camera prototype with a matte-dark, iPhone-inspired viewfinder.

## Run locally

Camera access requires a secure context. Serve this directory over HTTPS or localhost. For a quick local preview:

```bash
python3 -m http.server 8000
```

Then open http://localhost:8000 and grant camera permission. Calibration scenes and photo upload work without camera permission.

## Included

- Live 48-bin luminance histogram, highlight clipping, shadow crush, dynamic-range estimate, subject/background metering and scene classification.
- Auto Balance and Pro Manual controls for EV, shutter reference, ISO reference, HDR strength, shadow lift, highlight guard and gray-world AWB toggle.
- WebGL edge-aware local tone-mapping preview with a CPU fallback for full-resolution still processing.
- Single-frame capture (uses ImageCapture.takePhoto() where supported; otherwise captures the current video frame), original and balanced JPEG exports, and a comparison wipe.
- Focus reticle, AE/AF hold, thirds grid, front/rear switch, torch and zoom controls where exposed by the device.
- Built-in calibration scenes and local image upload.

## Important browser and imaging limitations

This is a web prototype, not a native Camera2/AVFoundation implementation. Browser support for hardware exposure compensation, ISO, exposure time, focus and torch varies; unsupported controls remain software-side or best-effort. The shutter and ISO sliders are manual reference values in this web build, not guaranteed hardware settings. Browser scheduling, camera drivers and device performance mean the 200 ms analysis and 60 fps targets are goals, not guaranteed on every device. The preview shader uses a bilateral neighborhood approximation; the full-resolution export uses a CPU tone-mapping fallback. It does not perform multi-frame averaging.

Camera access requires HTTPS (except localhost). Images are processed locally in the browser; this app does not upload photos to a server.

## Project structure

- `index.html` — self-contained UI, camera handling, metering, WebGL preview and capture/export pipeline.
