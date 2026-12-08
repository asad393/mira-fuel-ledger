ZIP_FILE=$(ls *.zip | head -n 1)
mkdir -p _tmp_unpack && unzip -o "$ZIP_FILE" -d _tmp_unpack
if [ -d _tmp_unpack/app ]; then cp -rf _tmp_unpack/* .; else cp -rf _tmp_unpack/*/* .; fi
rm -rf _tmp_unpack "$ZIP_FILE"
mkdir -p .github/workflows
cat << 'EOF' > .github/workflows/build-apk.yml
name: Build Debug APK
on: [push, workflow_dispatch]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: 8.9
      - run: gradle testDebugUnitTest assembleDebug
      - uses: actions/upload-artifact@v4
        with:
          name: MiraFuelLedger-debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk
EOF
git add . && git commit -m "Build new version" && git push