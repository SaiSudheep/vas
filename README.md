# Vas

Vas is an Android-first offline voice assistant project. This first milestone captures microphone
audio and turns it into an editable prompt using Moonshine speech recognition on the phone.

## Current flow

1. On the first launch, the app downloads Moonshine's English streaming model into its private app
   cache. Later launches reuse the cached model.
2. Tap **Listen** and grant microphone access.
3. Speech is transcribed locally and streamed into the prompt field.
4. Tap **Stop**, edit the transcript if needed, then tap **Copy prompt**.

The app does not send audio or transcripts to a cloud service. An internet permission is currently
required only for the one-time model download. Bundling the model in the APK can make installation
fully offline in a later milestone.

## Run on a phone

1. Open this directory in Android Studio.
2. Allow Gradle to sync and download dependencies.
3. Enable Developer options and USB debugging on the Android phone.
4. Select the phone as the run target and run the `app` configuration.

The project targets Android 15, supports Android 8 and newer, and uses
`ai.moonshine:moonshine-voice:0.1.5` for on-device inference.

## Next milestone

Connect the finalized transcript to the Llama server running in Termux. That step will need the
server's bind address, port, and whether it exposes llama.cpp's `/completion` endpoint or an
OpenAI-compatible `/v1/chat/completions` endpoint.

Moonshine: https://github.com/moonshine-ai/moonshine
