package com.example.androidchallenge.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.androidchallenge.grpc.GreeterGrpc;
import com.example.androidchallenge.grpc.HelloReply;
import com.example.androidchallenge.grpc.HelloRequest;
import com.example.androidchallenge.model.GreetingError;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;

/**
 * Exercises the real repository against a real gRPC server running inside the test process, so
 * the request, the reply and the failure paths all go through actual gRPC machinery. No socket
 * is opened and no external server is required.
 */
@RunWith(AndroidJUnit4.class)
public class GrpcGreeterRepositoryTest {

    private Server server;
    private ManagedChannel channel;
    private GrpcGreeterRepository repository;

    private void startWith(GreeterGrpc.GreeterImplBase service) throws Exception {
        String serverName = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(serverName)
                .directExecutor()
                .addService(service)
                .build()
                .start();
        channel = InProcessChannelBuilder.forName(serverName)
                .directExecutor()
                .build();
        repository = new GrpcGreeterRepository(channel);
    }

    @After
    public void tearDown() throws Exception {
        if (repository != null) {
            repository.shutdown();
        }
        if (server != null) {
            server.shutdownNow();
            server.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    public void returnsTheGreetingFromTheServer() throws Exception {
        startWith(new GreeterGrpc.GreeterImplBase() {
            @Override
            public void sayHello(HelloRequest request, StreamObserver<HelloReply> observer) {
                observer.onNext(HelloReply.newBuilder()
                        .setMessage("Hello, " + request.getName() + "!")
                        .build());
                observer.onCompleted();
            }
        });

        Result result = call("Dagm");

        assertEquals("Hello, Dagm!", result.greeting);
        assertNull(result.error);
    }

    @Test
    public void unavailableFromServerBecomesServerUnreachable() throws Exception {
        startWith(new GreeterGrpc.GreeterImplBase() {
            @Override
            public void sayHello(HelloRequest request, StreamObserver<HelloReply> observer) {
                observer.onError(Status.UNAVAILABLE.asRuntimeException());
            }
        });

        Result result = call("Dagm");

        assertEquals(GreetingError.SERVER_UNREACHABLE, result.error);
        assertNull(result.greeting);
    }

    @Test
    public void serverSideFailureBecomesUnknown() throws Exception {
        startWith(new GreeterGrpc.GreeterImplBase() {
            @Override
            public void sayHello(HelloRequest request, StreamObserver<HelloReply> observer) {
                observer.onError(Status.INTERNAL.asRuntimeException());
            }
        });

        Result result = call("Dagm");

        assertEquals(GreetingError.UNKNOWN, result.error);
    }

    /**
     * The server accepts the call and then never answers, which is the only way to prove the
     * client-side deadline actually fires rather than leaving the user waiting forever.
     */
    @Test
    public void callThatIsNeverAnsweredTimesOut() throws Exception {
        startWith(new GreeterGrpc.GreeterImplBase() {
            @Override
            public void sayHello(HelloRequest request, StreamObserver<HelloReply> observer) {
                // Deliberately no response.
            }
        });

        Result result = call("Dagm");

        assertEquals(GreetingError.TIMEOUT, result.error);
    }

    /** Blocks until the repository calls back, so each test can assert on the outcome. */
    private Result call(String name) throws InterruptedException {
        Result result = new Result();
        CountDownLatch latch = new CountDownLatch(1);

        repository.sayHello(name, new GreetingCallback() {
            @Override
            public void onSuccess(String greeting) {
                result.greeting = greeting;
                latch.countDown();
            }

            @Override
            public void onError(GreetingError error) {
                result.error = error;
                latch.countDown();
            }
        });

        assertTrue("repository never called back", latch.await(15, TimeUnit.SECONDS));
        return result;
    }

    private static class Result {
        String greeting;
        GreetingError error;
    }
}
