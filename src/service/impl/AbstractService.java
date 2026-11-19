package service.impl;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import entity.User;
import entity.UserRole;
import exception.PermissionDeniedException;
import utils.Result;

// Compiled and verified with Temurin JDK 8 (1.8.0_504).
public abstract class AbstractService {
    protected void requireRole(User user, String message, UserRole... allowedRoles) {
        for (UserRole role : allowedRoles) {
            if (user != null && role == user.getRole()) {
                return;
            }
        }
        throw new PermissionDeniedException(message);
    }

    protected <T> Result<List<T>> collectQuery(Stream<T> stream,
            String successMsg, String emptyMsg) {
        List<T> matched = stream.collect(Collectors.toList());
        return Result.success(matched.isEmpty() ? emptyMsg : successMsg, matched);
    }
}
