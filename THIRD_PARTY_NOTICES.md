# Third-party notices

This file documents third-party components redistributed with this project that AboutLibraries does not
find by itself. The app's *Open source licenses* page shows them too: the build reads the folders in
`third_party/`, and the notice files inside the Android libraries the app uses, into that page.

## libyuv

CameraX (`androidx.camera:camera-core`) states: "This library includes code from libyuv, which is licensed
under the BSD-3-Clause license."

- Source: https://android.googlesource.com/platform/external/libyuv
- License: its `LICENSE` is reproduced in full, unchanged, in
  [third_party/libyuv/LICENSE](third_party/libyuv/LICENSE)
- The license text reads: "Copyright 2011 The LibYuv Project Authors. All rights reserved."

## Jakarta Dependency Injection

Hilt uses `jakarta.inject:jakarta.inject-api`, licensed under the Apache License, Version 2.0. Its
`NOTICE.md` is reproduced in full, unchanged, in
[third_party/jakarta.inject/NOTICE.md](third_party/jakarta.inject/NOTICE.md).

## Material Symbols

The icons in `app/src/main/res/drawable/` are Material Symbols by Google, converted to Android vector
drawables, except for the launcher icon (`ic_launcher_foreground.xml` and `ic_launcher_monochrome.xml`),
which is the app's own.

- Source: https://fonts.google.com/icons
- License: Apache License, Version 2.0, whose text is on the app's *Open source licenses* page

## Barlow

The GitHub social media preview is lettered in Barlow. The fonts are not part of the app.

- Source: https://github.com/jpt/barlow
- License: SIL Open Font License, Version 1.1, reproduced in full, unchanged, in
  [artwork/fonts/OFL.txt](artwork/fonts/OFL.txt). It reads: "Copyright 2017 The Barlow Project Authors
  (https://github.com/jpt/barlow)"

## Android skills

`StatusBarProtection.kt` is adapted from the `edge-to-edge` skill by Google.

- Source: https://github.com/android/skills
- License: Apache License, Version 2.0
