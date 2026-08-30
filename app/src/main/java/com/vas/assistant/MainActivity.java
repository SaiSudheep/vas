package com.vas.assistant;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ai.moonshine.voice.MicTranscriber;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_TRANSCRIPT = "transcript";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final StringBuilder committedTranscript = new StringBuilder();

    private MicTranscriber mic;
    private TextView statusText;
    private TextInputEditText transcriptInput;
    private MaterialButton startButton;
    private MaterialButton stopButton;
    private MaterialButton clearButton;
    private MaterialButton copyButton;

    private boolean modelLoaded;
    private boolean loadingModel;
    private boolean starting;
    private boolean listening;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        applySystemBarInsets(findViewById(R.id.root));

        statusText = findViewById(R.id.statusText);
        transcriptInput = findViewById(R.id.transcriptInput);
        startButton = findViewById(R.id.startButton);
        stopButton = findViewById(R.id.stopButton);
        clearButton = findViewById(R.id.clearButton);
        copyButton = findViewById(R.id.copyButton);

        if (savedInstanceState != null) {
            String restored = savedInstanceState.getString(STATE_TRANSCRIPT, "");
            committedTranscript.append(restored);
            transcriptInput.setText(restored);
        }

        transcriptInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
                renderControls();
            }
        });

        startButton.setOnClickListener(view -> startListening());
        stopButton.setOnClickListener(view -> stopListening());
        clearButton.setOnClickListener(view -> clearTranscript());
        copyButton.setOnClickListener(view -> copyPrompt());

        createTranscriber();
        loadSpeechModel();
    }

    private void createTranscriber() {
        mic = new MicTranscriber(this)
                .onText(this::renderLiveText)
                .onLine(line -> commitLine(line.text))
                .onProgress((fraction, file) -> statusText.setText(
                        getString(R.string.status_downloading, (int) (fraction * 100))))
                .onError(this::handleMicrophoneError);
    }

    private void loadSpeechModel() {
        if (loadingModel || modelLoaded) {
            return;
        }

        loadingModel = true;
        statusText.setText(R.string.status_preparing);
        renderControls();

        worker.execute(() -> {
            try {
                mic.load();
                runOnUiThread(() -> {
                    loadingModel = false;
                    modelLoaded = true;
                    statusText.setText(R.string.status_ready);
                    renderControls();
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    loadingModel = false;
                    statusText.setText(getString(
                            R.string.status_model_error, readableMessage(error)));
                    renderControls();
                });
            }
        });
    }

    private void startListening() {
        if (!modelLoaded || starting || listening) {
            return;
        }

        syncEditsToCommittedTranscript();
        starting = true;
        statusText.setText(R.string.status_requesting_microphone);
        renderControls();

        worker.execute(() -> {
            try {
                mic.start();
                runOnUiThread(() -> {
                    starting = false;
                    listening = true;
                    statusText.setText(R.string.status_listening);
                    renderControls();
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    starting = false;
                    statusText.setText(getString(
                            R.string.status_start_error, readableMessage(error)));
                    renderControls();
                });
            }
        });
    }

    private void stopListening() {
        if (!listening) {
            return;
        }

        mic.stop();
        listening = false;
        syncEditsToCommittedTranscript();
        statusText.setText(R.string.status_stopped);
        renderControls();
    }

    private void renderLiveText(String text) {
        transcriptInput.setText(committedTranscript.toString() + safeText(text));
        transcriptInput.setSelection(transcriptInput.length());
    }

    private void commitLine(String text) {
        String completedLine = safeText(text).trim();
        if (!completedLine.isEmpty()) {
            if (committedTranscript.length() > 0
                    && committedTranscript.charAt(committedTranscript.length() - 1) != '\n') {
                committedTranscript.append('\n');
            }
            committedTranscript.append(completedLine).append('\n');
        }
        transcriptInput.setText(committedTranscript.toString());
        transcriptInput.setSelection(transcriptInput.length());
    }

    private void clearTranscript() {
        if (listening || starting) {
            return;
        }
        committedTranscript.setLength(0);
        transcriptInput.setText("");
        statusText.setText(R.string.status_ready);
    }

    private void copyPrompt() {
        String prompt = currentTranscript().trim();
        if (prompt.isEmpty()) {
            return;
        }

        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.prompt_clip_label), prompt));
        Toast.makeText(this, R.string.prompt_copied, Toast.LENGTH_SHORT).show();
    }

    private void handleMicrophoneError(Throwable error) {
        starting = false;
        listening = false;
        statusText.setText(getString(R.string.status_microphone_error, readableMessage(error)));
        renderControls();
    }

    private void syncEditsToCommittedTranscript() {
        String text = currentTranscript().trim();
        committedTranscript.setLength(0);
        if (!text.isEmpty()) {
            committedTranscript.append(text).append('\n');
        }
    }

    private void renderControls() {
        boolean busy = starting || listening;
        boolean hasText = !currentTranscript().trim().isEmpty();

        startButton.setEnabled(modelLoaded && !busy);
        stopButton.setEnabled(listening);
        clearButton.setEnabled(hasText && !busy);
        copyButton.setEnabled(hasText && !busy);
        transcriptInput.setEnabled(!busy);
    }

    private String currentTranscript() {
        Editable editable = transcriptInput == null ? null : transcriptInput.getText();
        return editable == null ? "" : editable.toString();
    }

    private static String safeText(String text) {
        return text == null ? "" : text;
    }

    private String readableMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.trim().isEmpty()
                ? getString(R.string.unknown_error)
                : message;
    }

    private static void applySystemBarInsets(View root) {
        int initialLeft = root.getPaddingLeft();
        int initialTop = root.getPaddingTop();
        int initialRight = root.getPaddingRight();
        int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(
                    initialLeft + bars.left,
                    initialTop + bars.top,
                    initialRight + bars.right,
                    initialBottom + bars.bottom);
            return windowInsets;
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString(STATE_TRANSCRIPT, currentTranscript());
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onStop() {
        if (listening) {
            stopListening();
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (mic != null) {
            mic.close();
        }
        worker.shutdown();
        super.onDestroy();
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence text, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence text, int start, int before, int count) {
        }
    }
}
