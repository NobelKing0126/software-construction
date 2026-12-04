package controller;

import java.util.function.Supplier;

import common.BusinessException;
import common.DataAccessException;
import common.Result;

abstract class ControllerSupport {
    protected <T> Result<T> execute(Supplier<Result<T>> action) {
        try {
            return action.get();
        } catch (BusinessException | DataAccessException e) {
            return common.Result.fail(e.getMessage());
        }
    }

    protected common.Result<Void> check(Runnable action) {
        return execute(() -> {
            action.run();
            return Result.<Void>success("校验通过。");
        });
    }
}
