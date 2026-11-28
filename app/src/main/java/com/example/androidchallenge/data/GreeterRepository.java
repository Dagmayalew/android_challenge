package com.example.androidchallenge.data;

public interface GreeterRepository {

    void sayHello(String name, GreetingCallback callback);

    void shutdown();
}