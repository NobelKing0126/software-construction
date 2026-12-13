package common.util;
import java.beans.Introspector;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
// Target runtime: Temurin JDK 8 (1.8.0_504).
public final class ObjectReflectUtil {
    private static final int MAX_DEPTH = 4;
    private ObjectReflectUtil() {
    }
    public static String objectToString(Object obj) {
        return objectToString(obj, java.util.Collections.<String>emptySet());
    }
    public static String objectToString(Object obj, Set<String> maskedFields) {
        if (obj == null) {
            return "";
        }
        return describe(obj, maskedFields, new IdentityHashMap<Object, Boolean>(), 0);
    }
    private static String describe(Object value, Set<String> maskedFields,
            IdentityHashMap<Object, Boolean> visiting, int depth) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String || value instanceof Character) {
            return "'" + value + "'";
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof Enum<?>
                || value instanceof TemporalAccessor || value instanceof Date || value instanceof UUID) {
            return String.valueOf(value);
        }
        if (depth >= MAX_DEPTH || visiting.containsKey(value)) {
            return "<" + value.getClass().getSimpleName() + ">";
        }
        visiting.put(value, Boolean.TRUE);
        try {
            Map<String, Method> getters = getters(value.getClass());
            if (getters.isEmpty()) {
                return safeFallback(value);
            }
            StringBuilder result = new StringBuilder(value.getClass().getSimpleName()).append('{');
            boolean first = true;
            for (Map.Entry<String, Method> entry : getters.entrySet()) {
                if (!first) {
                    result.append(", ");
                }
                first = false;
                result.append(entry.getKey()).append('=');
                if (maskedFields.contains(entry.getKey())) {
                    result.append("***");
                    continue;
                }
                try {
                    result.append(describe(entry.getValue().invoke(value), maskedFields,
                            visiting, depth + 1));
                } catch (IllegalAccessException | InvocationTargetException | RuntimeException failure) {
                    return safeFallback(value);
                }
            }
            return result.append('}').toString();
        } catch (RuntimeException failure) {
            return safeFallback(value);
        } finally {
            visiting.remove(value);
        }
    }
    private static String safeFallback(Object value) {
        try {
            if (value.getClass().getMethod("toString").getDeclaringClass() == Object.class
                    && value.getClass().getMethod("hashCode").getDeclaringClass() == Object.class) {
                return value.getClass().getName() + "@"
                        + Integer.toHexString(System.identityHashCode(value));
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // An unverified toString may contain credentials or throw another exception.
        }
        return "<" + value.getClass().getSimpleName() + ": unreadable>";
    }
    private static Map<String, Method> getters(Class<?> type) {
        Map<String, Method> selected = new TreeMap<String, Method>();
        for (Method method : type.getMethods()) {
            if (method.isBridge() || method.isSynthetic() || Modifier.isStatic(method.getModifiers())
                    || method.getParameterTypes().length != 0 || method.getReturnType() == Void.TYPE) {
                continue;
            }
            String name = method.getName();
            boolean isBoolean = name.startsWith("is") && name.length() > 2
                    && Character.isUpperCase(name.charAt(2)) && method.getReturnType() == Boolean.TYPE;
            boolean isGet = name.startsWith("get") && name.length() > 3
                    && Character.isUpperCase(name.charAt(3)) && !"getClass".equals(name);
            if (!isBoolean && !isGet) {
                continue;
            }
            String property = Introspector.decapitalize(name.substring(isBoolean ? 2 : 3));
            Method old = selected.get(property);
            if (old == null || isBoolean && old.getName().startsWith("get")) {
                selected.put(property, method);
            }
        }
        return selected;
    }
    public static <T> T copyProperties(Object source, Class<T> targetCls) {
        if (source == null || targetCls == null) {
            throw new IllegalArgumentException("复制对象和目标类型不能为空。");
        }
        final T target;
        try {
            Constructor<T> constructor = targetCls.getConstructor();
            target = constructor.newInstance();
        } catch (ReflectiveOperationException | RuntimeException failure) {
            throw new IllegalArgumentException("无法创建目标对象。");
        }
        try {
            Map<String, Method> sourceGetters = getters(source.getClass());
            for (Map.Entry<String, Method> entry : sourceGetters.entrySet()) {
                Method setter = matchingSetter(targetCls, entry.getKey(), entry.getValue().getReturnType());
                if (setter == null) {
                    continue;
                }
                Object value = entry.getValue().invoke(source);
                if (value != null || !setter.getParameterTypes()[0].isPrimitive()) {
                    setter.invoke(target, value);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException failure) {
            throw new IllegalArgumentException("对象属性复制失败。");
        }
        return target;
    }
    private static Method matchingSetter(Class<?> type, String property, Class<?> sourceType) {
        String name = "set" + Character.toUpperCase(property.charAt(0)) + property.substring(1);
        Method exact = null;
        Method compatible = null;
        boolean ambiguous = false;
        for (Method candidate : type.getMethods()) {
            if (!candidate.getName().equals(name) || Modifier.isStatic(candidate.getModifiers())
                    || candidate.isBridge() || candidate.isSynthetic() || candidate.getParameterTypes().length != 1
                    || candidate.getReturnType() != Void.TYPE) {
                continue;
            }
            Class<?> parameter = candidate.getParameterTypes()[0];
            if (parameter == sourceType) {
                exact = candidate;
                break;
            }
            if (boxed(parameter) == boxed(sourceType)) {
                exact = candidate;
                continue;
            }
            if (boxed(parameter).isAssignableFrom(boxed(sourceType))) {
                if (compatible != null) {
                    ambiguous = true;
                }
                compatible = candidate;
            }
        }
        return exact != null ? exact : ambiguous ? null : compatible;
    }
    private static Class<?> boxed(Class<?> type) {
        if (type == boolean.class) return Boolean.class;
        if (type == byte.class) return Byte.class;
        if (type == short.class) return Short.class;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == float.class) return Float.class;
        if (type == double.class) return Double.class;
        if (type == char.class) return Character.class;
        return type;
    }
    public static boolean isAllFieldNull(Object obj) {
        if (obj == null) {
            return true;
        }
        try {
            for (Class<?> type = obj.getClass(); type != null && type != Object.class;
                    type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                        continue;
                    }
                    if (field.getType().isPrimitive()) {
                        return false;
                    }
                    field.setAccessible(true);
                    if (field.get(obj) != null) {
                        return false;
                    }
                }
            }
            return true;
        } catch (RuntimeException | IllegalAccessException failure) {
            throw new IllegalStateException("无法检查对象字段。");
        }
    }
}
