package com.example.androidchallenge.data;

import androidx.annotation.VisibleForTesting;

import com.example.androidchallenge.grpc.GreeterGrpc;
import com.example.androidchallenge.grpc.HelloReply;
import com.example.androidchallenge.grpc.HelloRequest;
import com.example.androidchallenge.model.GreetingError;

import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;

public class GrpcGreeterRepository implements GreeterRepository {

    private static final long DEADLINE_SECONDS = 5;

    private final ManagedChannel channel;
    private final GreeterGrpc.GreeterStub stub;

    public GrpcGreeterRepository(ManagedChannel channel) {
        this.channel = channel;
        this.stub = GreeterGrpc.newStub(channel);
    }

    @Override
    public void sayHello(String name, GreetingCallback callback) {
        HelloRequest request = HelloRequest.newBuilder()
                .setName(name)
                .build();

        stub.withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                .sayHello(request, new StreamObserver<HelloReply>() {

                    private boolean finished = false;

                    @Override
                    public void onNext(HelloReply reply) {
                        if (finished) return;
                        finished = true;
                        callback.onSuccess(reply.getMessage());
                    }

                    @Override
                    public void onError(Throwable t) {
                        if (finished) return;
                        finished = true;
                        callback.onError(toGreetingError(t));
                    }

                    @Override
                    public void onCompleted() {
                        // Unary call: the reply already arrived in onNext.
                    }
                });
    }

    @Override
    public void shutdown() {
        channel.shutdownNow();
    }

    @VisibleForTesting
    static GreetingError toGreetingError(Throwable t) {
        if (t instanceof StatusRuntimeException statusException) {
            Status.Code code = statusException.getStatus().getCode();
            switch (code) {
                case UNAVAILABLE:
                    return GreetingError.SERVER_UNREACHABLE;
                case DEADLINE_EXCEEDED:
                    return GreetingError.TIMEOUT;
                default:
                    return GreetingError.UNKNOWN;
            }
        }
        return GreetingError.UNKNOWN;
    }
}