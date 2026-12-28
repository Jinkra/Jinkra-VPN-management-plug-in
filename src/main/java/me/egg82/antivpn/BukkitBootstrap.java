package me.egg82.antivpn;

import org.bukkit.plugin.java.JavaPlugin;

/** 依赖已全部打进插件 jar，不再在启动时联网下载。 */
public class BukkitBootstrap extends JavaPlugin {
    private AntiVPN concrete;

    @Override
    public void onLoad() {
        concrete = new AntiVPN(this);
        withPluginClassLoader(concrete::onLoad);
    }

    @Override
    public void onEnable() { withPluginClassLoader(concrete::onEnable); }

    @Override
    public void onDisable() { withPluginClassLoader(concrete::onDisable); }

    // Ebean 通过线程上下文类加载器查找服务
    private void withPluginClassLoader(Runnable action) {
        ClassLoader original = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(getClassLoader());
        try {
            action.run();
        } finally {
            Thread.currentThread().setContextClassLoader(original);
        }
    }
}
