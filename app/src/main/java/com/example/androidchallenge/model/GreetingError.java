package com.example.androidchallenge.model;

import androidx.annotation.StringRes;

import com.example.androidchallenge.R;

public enum GreetingError {

    EMPTY_NAME(R.string.error_empty_name),
    SERVER_UNREACHABLE(R.string.error_unavailable),
    TIMEOUT(R.string.error_timeout),
    UNKNOWN(R.string.error_generic);

    private final int messageRes;

    GreetingError(@StringRes int messageRes) {
        this.messageRes = messageRes;
    }

    @StringRes
    public int getMessageRes() {
        return messageRes;
    }
}