package me.egg82.antivpn.utils;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.Plugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.configurate.ConfigurationNode;

/**
 * Jinkra VPN Statistics Manager
 * Tracks VPN detection metrics and writes the check log
 */
public class StatisticsManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(StatisticsManager.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final AtomicLong totalChecks = new AtomicLong(0);
    private static final AtomicLong vpnDetected = new AtomicLong(0);
    private static final AtomicLong playersBlocked = new AtomicLong(0);
    private static final AtomicLong webLookups = new AtomicLong(0);
    private static final AtomicLong totalResponseTime = new AtomicLong(0);

    private static volatile Plugin plugin;
    private static volatile File logFile;
    private static volatile boolean logAllChecks;
    private static volatile boolean notifyAdmins;

    private StatisticsManager() { }

    /** 读取 config.yml 的 jinkra 段；启动和重载时都会调用。 */
    public static void configure(Plugin owner, ConfigurationNode config) {
        plugin = owner;
        logAllChecks = config.node("jinkra", "log-all-checks").getBoolean(false);
        notifyAdmins = config.node("jinkra", "real-time-monitoring").getBoolean(true);

        logFile = null;
        if (config.node("jinkra", "advanced-logging").getBoolean(true)) {
            File file = new File(config.node("jinkra", "log-file").getString("plugins/Jinkra-VPN/logs/vpn-check.log"));
            try {
                if (file.getAbsoluteFile().getParentFile() != null) {
                    Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
                }
                logFile = file;
            } catch (IOException ex) {
                LOGGER.error("无法创建日志目录: " + file, ex);
            }
        }
    }

    /** 玩家进服时的一次检查。 */
    public static void recordCheck(String playerName, String ip, boolean isVPN, long responseTime) {
        count(isVPN, responseTime);
        if (isVPN || logAllChecks) {
            log(isVPN ? "VPN_DETECTED" : "CHECK", playerName, ip, "Response: " + responseTime + "ms");
        }
    }

    /** 管理员手动检查。 */
    public static void recordManualCheck(String admin, String ip, boolean isVPN, long responseTime) {
        count(isVPN, responseTime);
        log("ADMIN_CHECK", admin, ip, "VPN: " + isVPN + " - Response: " + responseTime + "ms");
    }

    /** 实际向检测源发起了网络请求（即没有命中缓存）。 */
    public static void recordWebLookup() { webLookups.incrementAndGet(); }

    public static void recordWhitelistChange(String action, String target, String admin) { log("WHITELIST_" + action, admin, target, "Action by: " + admin); }

    public static void recordPlayerBlocked(String playerName, String ip, String reason) {
        playersBlocked.incrementAndGet();
        log("PLAYER_BLOCKED", playerName, ip, "Kicked: " + reason);
        Plugin p = plugin;
        if (notifyAdmins && p != null && p.isEnabled()) {
            Bukkit.getScheduler().runTask(p, () -> Bukkit.getOnlinePlayers().stream()
                    .filter(o -> o.hasPermission("jinkra.stats"))
                    .forEach(o -> o.sendMessage(ChatColor.RED + "[Jinkra VPN] 已拦截 " + playerName + " (" + ip + ")")));
        }
    }

    public static Stats getStats() {
        long total = totalChecks.get();
        return new Stats(
                total,
                vpnDetected.get(),
                playersBlocked.get(),
                total > 0 ? Math.max(0.0d, 1.0d - (double) webLookups.get() / total) : 0.0d,
                total > 0 ? totalResponseTime.get() / total : 0
        );
    }

    private static void count(boolean isVPN, long responseTime) {
        totalChecks.incrementAndGet();
        totalResponseTime.addAndGet(responseTime);
        if (isVPN) {
            vpnDetected.incrementAndGet();
        }
    }

    private static void log(String type, String name, String ip, String details) {
        String line = "[" + LocalDateTime.now().format(FORMATTER) + "] " + type + " - " + name + " (" + ip + ") - " + details;
        File file = logFile;
        if (file == null) {
            return;
        }
        synchronized (StatisticsManager.class) {
            try {
                Files.write(file.toPath(), (line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ex) {
                LOGGER.error("无法写入日志: " + file, ex);
            }
        }
    }

    public static class Stats {
        private final long totalChecks;
        private final long vpnDetected;
        private final long playersBlocked;
        private final double cacheHitRate;
        private final long averageResponseTime;

        Stats(long totalChecks, long vpnDetected, long playersBlocked, double cacheHitRate, long averageResponseTime) {
            this.totalChecks = totalChecks;
            this.vpnDetected = vpnDetected;
            this.playersBlocked = playersBlocked;
            this.cacheHitRate = cacheHitRate;
            this.averageResponseTime = averageResponseTime;
        }

        public long getTotalChecks() { return totalChecks; }
        public long getVpnDetected() { return vpnDetected; }
        public long getPlayersBlocked() { return playersBlocked; }
        public double getCacheHitRate() { return cacheHitRate; }
        public long getAverageResponseTime() { return averageResponseTime; }
    }
}
