package com.example.androidchallenge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.example.androidchallenge.data.GreeterRepository;
import com.example.androidchallenge.data.GreetingCallback;
import com.example.androidchallenge.model.GreetingError;
import com.example.androidchallenge.model.UiState;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

/**
 * Covers the ViewModel's behaviour against a fake repository. No Android framework, no gRPC and
 * no server are involved, which is the payoff of depending on {@link GreeterRepository} rather
 * than on a concrete networking class.
 */
public class GreetingViewModelTest {

    /** Makes LiveData's setValue/postValue run synchronously on the test thread. */
    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private FakeGreeterRepository repository;
    private GreetingViewModel viewModel;

    @Before
    public void setUp() {
        repository = new FakeGreeterRepository();
        viewModel = new GreetingViewModel(repository);
    }

    private UiState currentState() {
        return viewModel.getState().getValue();
    }

    @Test
    public void startsIdle() {
        assertEquals(UiState.Status.IDLE, currentState().getStatus());
    }

    @Test
    public void successfulCallShowsGreeting() {
        repository.replyWith("Hello, Dagm!");

        viewModel.sendGreeting("Dagm");

        assertEquals(UiState.Status.SUCCESS, currentState().getStatus());
        assertEquals("Hello, Dagm!", currentState().getGreeting());
        assertNull(currentState().getError());
    }

    @Test
    public void failedCallShowsError() {
        repository.failWith(GreetingError.SERVER_UNREACHABLE);

        viewModel.sendGreeting("Dagm");

        assertEquals(UiState.Status.ERROR, currentState().getStatus());
        assertEquals(GreetingError.SERVER_UNREACHABLE, currentState().getError());
        assertNull(currentState().getGreeting());
    }

    @Test
    public void blankNameIsRejectedWithoutCallingRepository() {
        viewModel.sendGreeting("   ");

        assertEquals(GreetingError.EMPTY_NAME, currentState().getError());
        assertEquals(0, repository.callCount);
    }

    @Test
    public void nullNameIsRejectedWithoutCallingRepository() {
        viewModel.sendGreeting(null);

        assertEquals(GreetingError.EMPTY_NAME, currentState().getError());
        assertEquals(0, repository.callCount);
    }

    @Test
    public void nameIsTrimmedBeforeBeingSent() {
        repository.replyWith("Hello, Dagm!");

        viewModel.sendGreeting("  Dagm  ");

        assertEquals("Dagm", repository.lastName);
    }

    @Test
    public void repeatedTapsWhileLoadingAreIgnored() {
        repository.neverReply();

        viewModel.sendGreeting("Dagm");
        viewModel.sendGreeting("Dagm");
        viewModel.sendGreeting("Dagm");

        assertTrue(currentState().isLoading());
        assertEquals(1, repository.callCount);
    }

    @Test
    public void retryResendsTheLastName() {
        repository.failWith(GreetingError.TIMEOUT);
        viewModel.sendGreeting("Dagm");

        repository.replyWith("Hello, Dagm!");
        viewModel.retry();

        assertEquals("Hello, Dagm!", currentState().getGreeting());
        assertEquals("Dagm", repository.lastName);
        assertEquals(2, repository.callCount);
    }

    @Test
    public void clearingTheViewModelShutsDownTheRepository() {
        viewModel.onCleared();

        assertTrue(repository.shutdownCalled);
    }

    /** Records what it was asked for, and replies however the test told it to. */
    private static class FakeGreeterRepository implements GreeterRepository {

        int callCount = 0;
        String lastName;
        boolean shutdownCalled = false;

        private String greeting;
        private GreetingError error;

        void replyWith(String greeting) {
            this.greeting = greeting;
            this.error = null;
        }

        void failWith(GreetingError error) {
            this.error = error;
            this.greeting = null;
        }

        /** Leaves the call in flight, so the ViewModel stays in its loading state. */
        void neverReply() {
            this.greeting = null;
            this.error = null;
        }

        @Override
        public void sayHello(String name, GreetingCallback callback) {
            callCount++;
            lastName = name;
            if (greeting != null) {
                callback.onSuccess(greeting);
            } else if (error != null) {
                callback.onError(error);
            }
        }

        @Override
        public void shutdown() {
            shutdownCalled = true;
        }
    }
}
