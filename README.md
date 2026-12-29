# InkNote

An early Android handwriting-notes prototype for testing stylus input, pressure response, basic drawing tools, undo, and local autosave.

## Build

The GitHub Actions workflow in `.github/workflows/build-apk.yml` builds a debug APK on pushes to `main` or `master` and uploads it as the `InkNote-debug-APK` artifact.

This is a prototype, not a full Noteshelf replacement. It currently lacks notebooks, page navigation, zoom, lasso selection, PDF import/export, and editable stroke erasing. Stylus pressure and palm rejection should be tested on the target tablet.
