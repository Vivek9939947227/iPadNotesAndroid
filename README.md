# iPad Notes for Android (Kotlin + Jetpack Compose)

A native Android Notes app modeled after Apple iPadOS Notes with Liquid Glass floating pills, PencilKit-inspired drawing, offline ML Kit OCR, full-screen PDF markup, and Room SQLite persistence.

## Features Included
- **Adaptive iPad Split View & Phone Layout**: 3-pane Split View on tablets/landscape, clean folder/note navigation on phones.
- **Liquid Glass UI**: Frosted translucent floating toolbars, Apple Notes gold accent, Light & Dark themes.
- **PencilKit Drawing Canvas**: Pen, Highlighter, Pencil, Eraser, 3-pass Bezier smoothing, Shape Snap (lines & circles), 100%–400% pinch-to-zoom, Palm Rejection (stylus-only mode), Auto-Minimize floating palette, and Undo/Redo.
- **Offline Handwriting-to-Text & Photo OCR**: Powered by on-device Google ML Kit Text Recognition.
- **Full-Screen PDF Markup**: Native Android `PdfRenderer` with per-page drawing annotations.
- **Rich Formatting (`Aa` Sheet)**: Title, Heading, Subheading, Body, Monospaced, Bold, Italic, Strikethrough, and 8-color accent palette.
- **Lines & Grids**: Live preview selector for Blank, Small/Medium/Large Ruled Lines & Grids.
- **Interactive Checklists & EXIF-Aware Photo Attachments**.

## How to Get the APK (Zero Android Studio Needed)
1. Unzip `iPadNotesAndroid.zip`.
2. Create a new repository on GitHub and upload all extracted files (including `.github/workflows/build-apk.yml`).
3. Open the **Actions** tab on GitHub -> wait ~3 minutes for **Build iPadNotes Android APK** to finish.
4. Click the completed run -> download **iPadNotes-Debug-APK** from **Artifacts** -> install `app-debug.apk` on your Android phone!
