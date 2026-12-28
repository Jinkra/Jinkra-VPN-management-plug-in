package me.egg82.antivpn.compat;

import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.plugin.Plugin;

/** 替代已下线的 ninja.egg82:event-chain-bukkit，只实现本插件用到的部分。 */
public final class BukkitEvents {
    private BukkitEvents() { }

    public static <T extends Event> BukkitEventSubscriber<T> subscribe(Plugin plugin, Class<T> event, EventPriority priority) {
        return new BukkitEventSubscriber<>(plugin, event, priority);
    }
}
