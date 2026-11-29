package com.example.androidchallenge.data;

import static org.junit.Assert.assertEquals;

import com.example.androidchallenge.model.GreetingError;

import org.junit.Test;

import io.grpc.Status;

/**
 * Checks the translation from gRPC status codes to the app's own error type. Lives in the same
 * package as the repository so it can reach the package-private mapping method directly.
 */
public class GrpcGreeterRepositoryMappingTest {

    @Test
    public void unavailableMapsToServerUnreachable() {
        assertEquals(
                GreetingError.SERVER_UNREACHABLE,
                GrpcGreeterRepository.toGreetingError(Status.UNAVAILABLE.asRuntimeException()));
    }

    @Test
    public void deadlineExceededMapsToTimeout() {
        assertEquals(
                GreetingError.TIMEOUT,
                GrpcGreeterRepository.toGreetingError(
                        Status.DEADLINE_EXCEEDED.asRuntimeException()));
    }

    @Test
    public void unhandledStatusCodesFallBackToUnknown() {
        assertEquals(
                GreetingError.UNKNOWN,
                GrpcGreeterRepository.toGreetingError(Status.INTERNAL.asRuntimeException()));
        assertEquals(
                GreetingError.UNKNOWN,
                GrpcGreeterRepository.toGreetingError(
                        Status.PERMISSION_DENIED.asRuntimeException()));
        assertEquals(
                GreetingError.UNKNOWN,
                GrpcGreeterRepository.toGreetingError(Status.UNIMPLEMENTED.asRuntimeException()));
    }

    @Test
    public void nonGrpcThrowableMapsToUnknown() {
        assertEquals(
                GreetingError.UNKNOWN,
                GrpcGreeterRepository.toGreetingError(new IllegalStateException("boom")));
    }
}
