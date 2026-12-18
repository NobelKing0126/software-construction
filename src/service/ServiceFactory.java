package service;

import common.LogAspect;
import service.impl.OperationLogServiceImpl;
import service.impl.ReserveRecordServiceImpl;
import service.impl.ResourceServiceImpl;
import service.impl.UserServiceImpl;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Service registry with cached logging proxies. Temurin JDK 8.
 */
public final class ServiceFactory {
    private static final Map<Class<?>, Supplier<?>> SERVICES =
            new HashMap<>();
    private static final Map<Class<?>, Object> LOGGED = new HashMap<>();

    static {
        SERVICES.put(UserService.class, UserServiceImpl::getInstance);
        SERVICES.put(ResourceService.class, ResourceServiceImpl::getInstance);
        SERVICES.put(ReserveRecordService.class, ReserveRecordServiceImpl::getInstance);
        SERVICES.put(OperationLogService.class, OperationLogServiceImpl::getInstance);
    }

    private ServiceFactory() {
    }

    public static UserService getUserService() {
        return getService(UserService.class);
    }

    public static ResourceService getResourceService() {
        return getService(ResourceService.class);
    }

    public static ReserveRecordService getReserveRecordService() {
        return getService(ReserveRecordService.class);
    }

    public static <T> T getService(Class<T> type) {
        Supplier<?> supplier = SERVICES.get(type);
        if (supplier == null) throw new IllegalArgumentException("未注册的 Service 类型：" + type.getName());
        return type.cast(supplier.get());
    }

    @SuppressWarnings("unchecked")
    public static synchronized <T> T getLoggedService(Class<T> type) {
        T service = (T) LOGGED.get(type);
        if (service == null) {
            service = LogAspect.proxy(type, getService(type));
            LOGGED.put(type, service);
        }
        return service;
    }
}
