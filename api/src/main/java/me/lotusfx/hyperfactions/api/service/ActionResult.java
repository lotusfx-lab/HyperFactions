package me.lotusfx.hyperfactions.api.service;

import java.util.Objects;

/**
 * A service result with an optional value. Use {@link #success(Object)} or
 * {@link #failure(OperationResult)} rather than exposing a bare boolean.
 */
public final class ActionResult<T> {
    private final OperationResult result;
    private final T value;

    private ActionResult(final OperationResult result, final T value) {
        this.result = Objects.requireNonNull(result, "result");
        this.value = value;
    }

    public static <T> ActionResult<T> success(final T value) {
        return new ActionResult<>(OperationResult.SUCCESS, value);
    }

    public static <T> ActionResult<T> success() {
        return new ActionResult<>(OperationResult.SUCCESS, null);
    }

    public static <T> ActionResult<T> failure(final OperationResult result) {
        return new ActionResult<>(result, null);
    }

    public OperationResult getResult() {
        return result;
    }

    public T getValue() {
        return value;
    }

    public boolean isSuccess() {
        return result.isSuccess();
    }

    @Override
    public String toString() {
        return "ActionResult{" + result + ", " + value + '}';
    }
}
