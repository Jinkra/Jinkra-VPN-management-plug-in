package me.egg82.antivpn.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

public class BukkitEventSubscriber<T extends Event> implements Listener {
    private final Class<T> type;
    private final List<Predicate<T>> filters = new ArrayList<>();
    private Predicate<T> expire = e -> false;
    private volatile Consumer<? super T> handler;

    BukkitEventSubscriber(Plugin plugin, Class<T> type, EventPriority priority) {
        this.type = type;
        plugin.getServer().getPluginManager().registerEvent(type, this, priority, (l, e) -> call(e), plugin);
    }

    public BukkitEventSubscriber<T> filter(Predicate<T> filter) {
        filters.add(filter);
        return this;
    }

    /** 条件成立时，处理完这一次就取消订阅。 */
    public BukkitEventSubscriber<T> expireIf(Predicate<T> predicate) {
        expire = predicate;
        return this;
    }

    public BukkitEventSubscriber<T> handler(Consumer<? super T> handler) {
        this.handler = handler;
        return this;
    }

    public void cancel() { HandlerList.unregisterAll(this); }

    private void call(Event event) {
        // 父类事件的 HandlerList 可能送来其他子类
        if (handler == null || !type.isInstance(event)) {
            return;
        }
        T e = type.cast(event);
        for (Predicate<T> filter : filters) {
            if (!filter.test(e)) {
                return;
            }
        }
        handler.accept(e);
        if (expire.test(e)) {
            cancel();
        }
    }
}
