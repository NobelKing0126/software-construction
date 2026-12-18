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
 * Service 注册与获取工厂，并缓存带操作日志代理的服务实例。
 * <p>
 * 普通服务由各实现类的单例方法提供；带日志代理的服务通过 JDK 动态代理创建并缓存，
 * 用于拦截带 {@link common.annotation.OperationLog} 注解的方法。
 * 当前源码按 Temurin JDK 8（1.8.0_504）编译和验证。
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

    /**
     * 工具类禁止外部实例化。
     */
    private ServiceFactory() {
    }

    /**
     * 获取用户服务。
     *
     * @return 用户服务实例
     */
    public static UserService getUserService() {
        return getService(UserService.class);
    }

    /**
     * 获取校园资源服务。
     *
     * @return 校园资源服务实例
     */
    public static ResourceService getResourceService() {
        return getService(ResourceService.class);
    }

    /**
     * 获取预约记录服务。
     *
     * @return 预约记录服务实例
     */
    public static ReserveRecordService getReserveRecordService() {
        return getService(ReserveRecordService.class);
    }

    /**
     * 按服务接口类型获取未包装的原始服务实例。
     *
     * @param type 服务接口类型
     * @param <T> 服务接口类型
     * @return 服务实例
     * @throws IllegalArgumentException 未注册该服务类型时抛出
     */
    public static <T> T getService(Class<T> type) {
        Supplier<?> supplier = SERVICES.get(type);
        if (supplier == null) throw new IllegalArgumentException("未注册的 Service 类型：" + type.getName());
        return type.cast(supplier.get());
    }

    /**
     * 按服务接口类型获取带操作日志代理的服务实例。
     * <p>
     * 同一接口类型的代理只创建一次并缓存；调用被 {@link LogAspect} 拦截，
     * 带日志注解的方法会将操作记录提交到异步日志任务。
     *
     * @param type 服务接口类型
     * @param <T> 服务接口类型
     * @return 带日志代理的服务实例
     * @throws IllegalArgumentException 未注册该服务类型时抛出
     */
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
