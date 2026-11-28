package com.example.androidchallenge.data;

import com.example.androidchallenge.model.GreetingError;

public interface GreetingCallback {

    void onSuccess(String greeting);

    void onError(GreetingError error);
}