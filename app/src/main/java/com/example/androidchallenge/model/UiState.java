package com.example.androidchallenge.model;

import androidx.annotation.Nullable;

public final class UiState {

    public enum Status { IDLE, LOADING, SUCCESS, ERROR }

    private final Status status;
    @Nullable private final String greeting;
    @Nullable private final GreetingError error;

    private UiState(Status status, @Nullable String greeting, @Nullable GreetingError error) {
        this.status = status;
        this.greeting = greeting;
        this.error = error;
    }

    public static UiState idle() {
        return new UiState(Status.IDLE, null, null);
    }

    public static UiState loading() {
        return new UiState(Status.LOADING, null, null);
    }

    public static UiState success(String greeting) {
        return new UiState(Status.SUCCESS, greeting, null);
    }

    public static UiState error(GreetingError error) {
        return new UiState(Status.ERROR, null, error);
    }

    public Status getStatus() {
        return status;
    }

    @Nullable
    public String getGreeting() {
        return greeting;
    }

    @Nullable
    public GreetingError getError() {
        return error;
    }

    public boolean isLoading() {
        return status == Status.LOADING;
    }
}