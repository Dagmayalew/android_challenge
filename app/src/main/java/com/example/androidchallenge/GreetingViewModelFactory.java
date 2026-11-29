package com.example.androidchallenge;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.androidchallenge.data.GreeterRepository;

public class GreetingViewModelFactory implements ViewModelProvider.Factory {

    private final GreeterRepository repository;

    public GreetingViewModelFactory(GreeterRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(GreetingViewModel.class)) {
            return (T) new GreetingViewModel(repository);
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}