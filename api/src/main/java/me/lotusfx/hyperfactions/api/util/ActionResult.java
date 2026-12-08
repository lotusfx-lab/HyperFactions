package me.lotusfx.hyperfactions.api.util;

/**
 * Represents the result of an action operation.
 * Contains success/failure status and optional result data.
 * 
 * @author lotusfx-lab
 * @version 1.0.0
 */
public final class ActionResult {

    private final boolean success;
    private final Object value;
    private final OperationResult result;

    private ActionResult(boolean success, Object value, OperationResult result) {
        this.success = success;
        this.value = value;
        this.result = result;
    }

    public static ActionResult success() {
        return new ActionResult(true, null, OperationResult.SUCCESS);
    }

    public static ActionResult failure(OperationResult result) {
        return new ActionResult(false, null, result);
    }

    public static ActionResult success(Object value) {
        return new ActionResult(true, value, OperationResult.SUCCESS);
    }

    public static ActionResult failure() {
        return new ActionResult(false, null, OperationResult.ERROR);
    }

    public boolean isSuccess() {
        return success;
    }

    public Object getValue() {
        return value;
    }

    public OperationResult getResult() {
        return result;
    }

    @Override
    public String toString() {
        return "ActionResult{" + "success=" + success + ", value=" + value + ", result=" + result + '}';
    }
}
