package com.example.androidchallenge;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.androidchallenge.data.GreeterRepository;
import com.example.androidchallenge.data.GreetingCallback;
import com.example.androidchallenge.model.GreetingError;
import com.example.androidchallenge.model.UiState;

public class GreetingViewModel extends ViewModel {

    private final GreeterRepository repository;

    private final MutableLiveData<UiState> state = new MutableLiveData<>(UiState.idle());

    private String lastName = "";

    public GreetingViewModel(@NonNull GreeterRepository repository) {
        this.repository = repository;
    }

    public LiveData<UiState> getState() {
        return state;
    }

    public void sendGreeting(String name) {
        String trimmed = name == null ? "" : name.trim();

        if (trimmed.isEmpty()) {
            state.setValue(UiState.error(GreetingError.EMPTY_NAME));
            return;
        }

        UiState current = state.getValue();
        if (current != null && current.isLoading()) {
            return;
        }

        lastName = trimmed;
        state.setValue(UiState.loading());

        repository.sayHello(trimmed, new GreetingCallback() {
            @Override
            public void onSuccess(String greeting) {
                state.postValue(UiState.success(greeting));
            }

            @Override
            public void onError(GreetingError error) {
                state.postValue(UiState.error(error));
            }
        });
    }

    public void retry() {
        sendGreeting(lastName);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        repository.shutdown();
    }
}