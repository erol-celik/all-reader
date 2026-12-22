# All Reader

**English** · [Türkçe](README.tr.md)

A free, fully offline document reader for Android (Kotlin, Jetpack Compose). The app has **no INTERNET permission**, so no file ever leaves the device. The interface is in Turkish.

<p>
  <img src="docs/images/pdf.jpg" width="240" alt="Reading a PDF">
  <img src="docs/images/markdown.jpg" width="240" alt="Reading a Markdown file">
  <img src="docs/images/night.jpg" width="240" alt="Night mode">
</p>

## Features

- **Formats:** PDF, CBZ, images (JPG/PNG/WebP/GIF/BMP), TXT, Markdown, DOCX, XLSX, PPTX
- Library built from folders you pick, recent files, resume where you left off, cover thumbnails
- Text search, bookmarks, password-protected PDFs
- Zoom, night mode, scrolling or page-by-page reading for PDFs
- Edit TXT and Markdown files in the app (encoding and line endings are kept)
- Light, dark and sepia themes, text size, full-screen reading
- "Open with" support from file managers

The old binary Office formats (`.doc`, `.xls`, `.ppt`) are not supported. Office files are shown in a readable form, not as an exact copy of the Word or PowerPoint layout.

## Build

You need JDK 21 and the Android SDK (compileSdk 37). Put `sdk.dir` in `local.properties`.

```
git clone https://github.com/erol-celik/all-reader.git
cd all-reader
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # unit tests
./gradlew lintDebug
```

On Windows use `.\gradlew.bat`. For a signed release, put a `keystore.properties` file in the root (it is not committed):

```
storeFile=C:/path/key.jks
storePassword=...
keyAlias=...
keyPassword=...
```

and run `./gradlew assembleRelease`. Only the `arm64-v8a` ABI is packaged.

## Architecture

Every file goes to one of two engines:

- **Page engine** ([MuPDF](https://mupdf.com/)): PDF, CBZ and images, drawn as bitmaps.
- **Flow engine** (HTML in a WebView): TXT, MD, DOCX, XLSX, PPTX. Office files are turned into HTML with `ZipInputStream` and `XmlPullParser`, without extra libraries. JavaScript and network access are off in the WebView.

Files are reached only through the Storage Access Framework; the app does not ask for broad storage permission.

## License

[GNU AGPL-3.0](LICENSE). The app uses MuPDF, which is under the AGPL, so its source is shared under the same license.
