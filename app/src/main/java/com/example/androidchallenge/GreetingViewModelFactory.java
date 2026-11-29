package com.example.androidchallenge;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.androidchallenge.data.GreeterRepository;

import java.util.function.Supplier;

/**
 * Tells Android how to construct {@link GreetingViewModel}, which needs a repository and so
 * cannot be built by the default no-argument path.
 *
 * <p>The repository is supplied lazily: {@code onCreate} runs again on every configuration
 * change, so building the gRPC channel eagerly there would leak one channel per rotation.
 * {@link #create} only runs when a ViewModel genuinely needs creating.
 */
public class GreetingViewModelFactory implements ViewModelProvider.Factory {

    private final Supplier<GreeterRepository> repositoryFactory;

    public GreetingViewModelFactory(Supplier<GreeterRepository> repositoryFactory) {
        this.repositoryFactory = repositoryFactory;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(GreetingViewModel.class)) {
            return (T) new GreetingViewModel(repositoryFactory.get());
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
