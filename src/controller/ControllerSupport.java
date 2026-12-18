package controller;

import common.Result;
import common.exception.BusinessException;
import common.exception.DataAccessException;

import java.util.function.Supplier;

abstract class ControllerSupport {
    protected <T> Result<T> execute(Supplier<Result<T>> action) {
        try {
            return action.get();
        } catch (BusinessException | DataAccessException e) {
            return Result.fail(e.getMessage());
        }
    }

    protected Result<Void> check(Runnable action) {
        return execute(() -> {
            action.run();
            return Result.success("校验通过。");
        });
    }
}
