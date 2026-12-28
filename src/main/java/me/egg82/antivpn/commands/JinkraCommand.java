package me.egg82.antivpn.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandIssuer;
import co.aikar.commands.annotation.*;
import co.aikar.taskchain.TaskChainFactory;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import me.egg82.antivpn.api.VPNAPIProvider;
import me.egg82.antivpn.api.model.ip.AlgorithmMethod;
import me.egg82.antivpn.api.model.ip.IPManager;
import me.egg82.antivpn.commands.internal.ReloadCommand;
import me.egg82.antivpn.config.IPWhitelist;
import me.egg82.antivpn.utils.StatisticsManager;
import me.egg82.antivpn.utils.ValidationUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.checkerframework.checker.nullness.qual.NonNull;

/**
 * Jinkra VPN Management Commands
 * Main command handler for administrative features
 */
@CommandAlias("jinkra")
public class JinkraCommand extends BaseCommand {
    private final Plugin plugin;
    private final TaskChainFactory taskFactory;
    private final CommandIssuer console;

    public JinkraCommand(@NonNull Plugin plugin, @NonNull TaskChainFactory taskFactory, @NonNull CommandIssuer console) {
        this.plugin = plugin;
        this.taskFactory = taskFactory;
        this.console = console;
    }

    @Default
    @CatchUnknown
    @Subcommand("help")
    @CommandPermission("jinkra.admin")
    @Description("显示 Jinkra VPN 帮助信息")
    public void onHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "========== Jinkra VPN 管理 ==========");
        sender.sendMessage(ChatColor.YELLOW + "/jinkra check <玩家名|IP> " + ChatColor.GRAY + "- 检查 VPN 状态");
        sender.sendMessage(ChatColor.YELLOW + "/jinkra whitelist add <IP|CIDR|在线玩家> " + ChatColor.GRAY + "- 添加白名单");
        sender.sendMessage(ChatColor.YELLOW + "/jinkra whitelist remove <IP|CIDR|在线玩家> " + ChatColor.GRAY + "- 移除白名单");
        sender.sendMessage(ChatColor.YELLOW + "/jinkra whitelist list " + ChatColor.GRAY + "- 查看白名单");
        sender.sendMessage(ChatColor.YELLOW + "/jinkra stats " + ChatColor.GRAY + "- 查看统计信息");
        sender.sendMessage(ChatColor.YELLOW + "/jinkra reload " + ChatColor.GRAY + "- 重新加载配置");
        sender.sendMessage(ChatColor.GOLD + "====================================");
    }

    @Subcommand("check")
    @CommandPermission("jinkra.check")
    @Description("检查指定玩家或 IP 的 VPN 状态")
    @Syntax("<玩家名|IP>")
    @CommandCompletion("@players")
    public void onCheck(CommandSender sender, String target) {
        String ip = resolveIp(target);
        if (ip == null || !ValidationUtil.isValidIp(ip)) {
            sender.sendMessage(ChatColor.RED + "玩家未在线，且不是有效的 IP: " + target);
            return;
        }

        long start = System.currentTimeMillis();
        isVpn(ip).whenComplete((vpn, ex) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (ex != null || vpn == null) {
                sender.sendMessage(ChatColor.RED + "检查失败: " + (ex == null ? "所有检测源都没有返回结果，请查看控制台" : rootMessage(ex)));
                return;
            }
            if (!target.equals(ip)) {
                sender.sendMessage(ChatColor.GREEN + "玩家: " + target);
            }
            sender.sendMessage(ChatColor.YELLOW + "  IP: " + ip);
            sender.sendMessage((vpn ? ChatColor.RED : ChatColor.GREEN) + "  VPN: " + (vpn ? "是" : "否"));
            StatisticsManager.recordManualCheck(sender.getName(), ip, vpn, System.currentTimeMillis() - start);
        }));
    }

    @Subcommand("whitelist add")
    @CommandPermission("jinkra.whitelist.manage")
    @Description("添加 IP 到白名单")
    @Syntax("<IP|CIDR|在线玩家>")
    @CommandCompletion("@players")
    public void onWhitelistAdd(CommandSender sender, String target) {
        String entry = resolveIp(target);
        if (entry == null || !IPWhitelist.isValid(entry)) {
            sender.sendMessage(ChatColor.RED + "不是有效的 IP、CIDR 或在线玩家: " + target);
            return;
        }
        try {
            if (IPWhitelist.add(entry)) {
                sender.sendMessage(ChatColor.GREEN + "已将 " + entry + " 添加到白名单");
                StatisticsManager.recordWhitelistChange("ADD", entry, sender.getName());
            } else {
                sender.sendMessage(ChatColor.YELLOW + entry + " 已在白名单中");
            }
        } catch (IOException ex) {
            sender.sendMessage(ChatColor.RED + "添加白名单失败: " + ex.getMessage());
        }
    }

    @Subcommand("whitelist remove")
    @CommandPermission("jinkra.whitelist.manage")
    @Description("从白名单移除 IP")
    @Syntax("<IP|CIDR|在线玩家>")
    @CommandCompletion("@players")
    public void onWhitelistRemove(CommandSender sender, String target) {
        String entry = resolveIp(target);
        try {
            if (entry != null && IPWhitelist.remove(entry)) {
                sender.sendMessage(ChatColor.GREEN + "已将 " + entry + " 从白名单移除");
                StatisticsManager.recordWhitelistChange("REMOVE", entry, sender.getName());
            } else {
                sender.sendMessage(ChatColor.YELLOW + target + " 不在白名单中");
            }
        } catch (IOException ex) {
            sender.sendMessage(ChatColor.RED + "移除白名单失败: " + ex.getMessage());
        }
    }

    @Subcommand("whitelist list")
    @CommandPermission("jinkra.whitelist.manage")
    @Description("查看当前白名单")
    public void onWhitelistList(CommandSender sender) {
        Set<String> whitelist = IPWhitelist.getEntries();
        sender.sendMessage(ChatColor.GOLD + "========== IP 白名单 ==========");
        if (whitelist.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "白名单为空");
        }
        for (String ip : whitelist) {
            sender.sendMessage(ChatColor.GREEN + "  " + ip);
        }
        sender.sendMessage(ChatColor.GOLD + "==============================");
    }

    @Subcommand("stats")
    @CommandPermission("jinkra.stats")
    @Description("查看 VPN 检测统计信息")
    public void onStats(CommandSender sender) {
        StatisticsManager.Stats stats = StatisticsManager.getStats();
        sender.sendMessage(ChatColor.GOLD + "========== VPN 检测统计 ==========");
        sender.sendMessage(ChatColor.YELLOW + "总检查次数: " + ChatColor.GREEN + stats.getTotalChecks());
        sender.sendMessage(ChatColor.YELLOW + "VPN 检测数: " + ChatColor.RED + stats.getVpnDetected());
        sender.sendMessage(ChatColor.YELLOW + "玩家被拦截: " + ChatColor.RED + stats.getPlayersBlocked());
        sender.sendMessage(ChatColor.YELLOW + "缓存命中率: " + ChatColor.GREEN + String.format("%.2f%%", stats.getCacheHitRate() * 100));
        sender.sendMessage(ChatColor.YELLOW + "平均响应时间: " + ChatColor.GREEN + stats.getAverageResponseTime() + "ms");
        sender.sendMessage(ChatColor.GOLD + "==================================");
    }

    @Subcommand("reload")
    @CommandPermission("jinkra.admin")
    @Description("重新加载配置文件")
    public void onReload(CommandIssuer issuer) {
        new ReloadCommand(issuer, taskFactory, plugin.getDataFolder(), console, plugin).run();
    }

    /** 在线玩家名换成其 IP，其他输入原样返回。 */
    private String resolveIp(String target) {
        Player player = Bukkit.getPlayerExact(target);
        if (player == null) {
            return target;
        }
        return player.getAddress() == null ? null : player.getAddress().getAddress().getHostAddress();
    }

    private CompletableFuture<Boolean> isVpn(String ip) {
        IPManager ipManager = VPNAPIProvider.getInstance().getIPManager();
        if (ipManager.getCurrentAlgorithmMethod() == AlgorithmMethod.CONSESNSUS) {
            return ipManager.consensus(ip, true).thenApply(v -> v == null ? null : v >= ipManager.getMinConsensusValue());
        }
        return ipManager.cascade(ip, true);
    }

    private static String rootMessage(Throwable ex) {
        while (ex instanceof CompletionException && ex.getCause() != null) {
            ex = ex.getCause();
        }
        return ex.getMessage();
    }
}
