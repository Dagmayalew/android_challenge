package com.example.androidchallenge;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.androidchallenge.data.GrpcGreeterRepository;
import com.example.androidchallenge.databinding.ActivityMainBinding;
import com.example.androidchallenge.model.GreetingError;
import com.example.androidchallenge.model.UiState;

import io.grpc.ManagedChannelBuilder;

/**
 * Single screen: takes a name, asks the Greeter service to say hello, renders the result.
 *
 * <p>Holds no state of its own. Everything observable lives in {@link GreetingViewModel}, so a
 * configuration change can destroy and recreate this Activity without losing an in-flight
 * request or the greeting already on screen.
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private GreetingViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();

        GreetingViewModelFactory factory = new GreetingViewModelFactory(
                () -> new GrpcGreeterRepository(
                        ManagedChannelBuilder
                                .forAddress(BuildConfig.GRPC_HOST, BuildConfig.GRPC_PORT)
                                .usePlaintext()
                                .build()));

        viewModel = new ViewModelProvider(this, factory).get(GreetingViewModel.class);

        binding.sendButton.setOnClickListener(v -> submit());
        binding.retryButton.setOnClickListener(v -> viewModel.retry());

        binding.nameInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submit();
                return true;
            }
            return false;
        });

        viewModel.getState().observe(this, this::render);
    }

    /**
     * targetSdk 35 forces edge-to-edge, so the layout is handed the whole screen including the
     * area behind the system bars. Pad the root by the system bar and keyboard insets, plus the
     * screen's own margin, so content clears the system UI without losing its gutter.
     *
     * <p>Padding is applied here rather than in the layout because {@code setPadding} replaces
     * any value set in XML.
     */
    private void applyWindowInsets() {
        int margin = getResources().getDimensionPixelSize(R.dimen.screen_padding);

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(
                    bars.left + margin,
                    bars.top + margin,
                    bars.right + margin,
                    bars.bottom + margin);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void submit() {
        CharSequence text = binding.nameInput.getText();
        viewModel.sendGreeting(text == null ? "" : text.toString());
    }

    /**
     * Applies a state to every view. Each call decides the visibility or content of all five
     * affected views, so no combination of states can leave a stale spinner or a dangling error
     * on screen.
     */
    private void render(UiState state) {
        boolean loading = state.getStatus() == UiState.Status.LOADING;

        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.sendButton.setEnabled(!loading);

        String greeting = state.getGreeting();
        binding.greetingText.setVisibility(greeting != null ? View.VISIBLE : View.GONE);
        binding.greetingText.setText(greeting != null ? greeting : "");

        GreetingError error = state.getError();
        if (error != null) {
            binding.errorText.setVisibility(View.VISIBLE);
            binding.errorText.setText(error.getMessageRes());
            // Retrying an empty name just fails again, so only offer retry for errors the user
            // can actually recover from.
            binding.retryButton.setVisibility(
                    error == GreetingError.EMPTY_NAME ? View.GONE : View.VISIBLE);
        } else {
            binding.errorText.setVisibility(View.GONE);
            binding.retryButton.setVisibility(View.GONE);
        }
    }
}
