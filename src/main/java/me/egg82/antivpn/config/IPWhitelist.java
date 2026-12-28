package me.egg82.antivpn.config;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import me.egg82.antivpn.utils.ValidationUtil;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 由 /jinkra whitelist 管理的 IP / CIDR 白名单，保存在 whitelist.txt，与 config.yml 的 action.ignore 叠加生效。 */
public class IPWhitelist {
    private static final Logger logger = LoggerFactory.getLogger(IPWhitelist.class);

    private static File file;
    private static volatile Set<String> entries = Collections.emptySet();

    private IPWhitelist() { }

    public static synchronized void load(@NonNull File dataDirectory) {
        file = new File(dataDirectory, "whitelist.txt");
        Set<String> loaded = new LinkedHashSet<>();
        if (file.exists()) {
            try {
                for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                    line = line.trim();
                    if (line.isEmpty() || line.charAt(0) == '#') {
                        continue;
                    }
                    if (isValid(line)) {
                        loaded.add(line);
                    } else {
                        logger.warn("whitelist.txt 中的 \"" + line + "\" 不是有效的 IP 或 CIDR，已忽略。");
                    }
                }
            } catch (IOException ex) {
                logger.error("无法读取 whitelist.txt", ex);
                return;
            }
        }
        entries = loaded;
    }

    public static boolean isValid(@NonNull String entry) { return ValidationUtil.isValidIp(entry) || ValidationUtil.isValidIpRange(entry); }

    public static @NonNull Set<String> getEntries() { return entries; }

    /** @return 原先不存在并已写入磁盘时为 true */
    public static synchronized boolean add(@NonNull String entry) throws IOException {
        Set<String> updated = new LinkedHashSet<>(entries);
        if (!updated.add(entry)) {
            return false;
        }
        save(updated);
        return true;
    }

    /** @return 原先存在并已从磁盘移除时为 true */
    public static synchronized boolean remove(@NonNull String entry) throws IOException {
        Set<String> updated = new LinkedHashSet<>(entries);
        if (!updated.remove(entry)) {
            return false;
        }
        save(updated);
        return true;
    }

    private static void save(Set<String> updated) throws IOException {
        Files.write(file.toPath(), updated, StandardCharsets.UTF_8);
        entries = updated;
    }
}
