package me.egg82.antivpn.compat;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/** 替代已下线的 ninja.egg82:service-locator，只实现本插件用到的部分。 */
public final class ServiceLocator {
    private static final List<Object> SERVICES = new CopyOnWriteArrayList<>();

    private ServiceLocator() { }

    public static synchronized void register(Object service) {
        // 同一个类重复注册时以新的为准（重载配置会用到）
        SERVICES.removeIf(s -> s.getClass() == service.getClass());
        SERVICES.add(service);
    }

    public static <T> Optional<T> getOptional(Class<T> clazz) throws InstantiationException, IllegalAccessException {
        for (Object service : SERVICES) {
            if (clazz.isInstance(service)) {
                return Optional.of(clazz.cast(service));
            }
        }
        return Optional.empty();
    }

    public static synchronized <T> Set<T> remove(Class<T> clazz) {
        Set<T> removed = new LinkedHashSet<>();
        for (Object service : SERVICES) {
            if (clazz.isInstance(service)) {
                removed.add(clazz.cast(service));
            }
        }
        SERVICES.removeAll(removed);
        return removed;
    }
}
