# Jinkra VPN 使用说明

拦截使用 VPN / 代理的玩家，支持 Bukkit、Spigot、Paper，带管理命令、IP 白名单、统计和日志。

[English](README.md) · [快速参考](QUICK_REFERENCE.txt) · [安装指南](INSTALL.txt)

## 安装

1. 从 [Releases](../../releases) 下载 `Jinkra-VPN-<版本>.jar`，或[自己构建](#构建)。
2. 放进服务器的 `plugins/` 文件夹，重启服务器。

装好即可用：默认检测源 proxycheck.io 不需要密钥。依赖已全部打包在 jar 里（约 34 MB），启动时不会再联网下载。

**从 1.0.0 升级**：直接替换旧 jar。如果旧的 `config.yml` 里还启用着 `iptrooper`、`teoh` 或 `vpnblocker`，请关掉：前两个服务已停，后一个现在必须填密钥。

## 命令

| 命令 | 作用 | 权限 |
|---|---|---|
| `/jinkra help` | 查看帮助 | 无 |
| `/jinkra check <玩家或 IP>` | 检查玩家或 IP | `jinkra.check` |
| `/jinkra whitelist add <IP 或网段>` | 加入白名单 | `jinkra.whitelist.manage` |
| `/jinkra whitelist remove <IP 或网段>` | 移出白名单 | `jinkra.whitelist.manage` |
| `/jinkra whitelist list` | 查看白名单 | `jinkra.whitelist.manage` |
| `/jinkra stats` | 查看统计 | `jinkra.stats` |
| `/jinkra reload` | 重新加载配置 | `jinkra.admin` |

网段使用 CIDR 写法，例如 `203.0.113.0/24`。

## 权限

以上权限默认 OP 拥有。`jinkra.admin` 包含其余管理权限；`jinkra.stats` 还会收到实时拦截通知。

`jinkra.bypass` 可以跳过检测，默认谁都没有，OP 也没有。玩家登录时还没进服，要让它生效需要 LuckPerms 之类的权限插件：

```
/lp user 玩家名 permission set jinkra.bypass true
```

## 检测源

| 检测源 | 状态（2026 年 12 月核对） |
|---|---|
| proxycheck | 免密钥可用，**默认启用** |
| getipintel | 需要在 `contact` 填自己的邮箱 |
| ipqualityscore、iphub、iphunter、vpnblocker、ip2proxy、shodan、ipinfo | 需要密钥 |
| iptrooper、teoh | 服务已停，请保持关闭 |

检测方式在 `action.vpn.algorithm.method` 里选：

- `cascade`（默认）：按顺序查询，采用第一个有结果的源。
- `consensus`：查询全部已启用的源，达到 `min-consensus` 的比例才拦截。

所有源都查不到结果时放行玩家，避免检测服务故障时谁都进不来。

MCLeaks 的查询服务已停，因此不再检测 MCLeaks 账号。

## 配置

配置文件是 `plugins/Jinkra-VPN/config.yml`，改完执行 `/jinkra reload`。

### 数据库

默认用 H2，不需要设置。换 MySQL 时改这一段，并把 `engine2` 的 `enabled` 改成 `false`：

```yaml
storage:
  engines:
    engine1:
      type: 'mysql'
      enabled: true
      connection:
        address: '127.0.0.1:3306'
        database: 'jinkra_vpn'
        username: '用户名'
        password: '密码'
        options: 'useSSL=false&useUnicode=true&characterEncoding=utf8'
```

`type` 还可以是 `mariadb`、`postgresql`、`h2`、`sqlite`。多个服务器可以在 `messaging` 里启用 Redis 或 RabbitMQ 共享检测结果。

### 日志与通知

```yaml
jinkra:
  advanced-logging: true       # 写入检测日志
  log-file: 'plugins/Jinkra-VPN/logs/vpn-check.log'
  log-all-checks: false        # 放行的检查也记录
  real-time-monitoring: true   # 拦截时通知有 jinkra.stats 权限的在线管理员
```

## 常见问题

**所有玩家的 IP 都一样，检测不到 VPN**

服务器在 BungeeCord 或 Velocity 后面时，需要先开启 IP 转发，否则看到的是代理端自己的 IP。

**检测没有反应**

先执行 `/jinkra check 185.220.101.1`（一个 Tor 出口）。如果提示没有检测源返回结果，请检查服务器能否联网，以及是否至少启用了一个可用的源。免费额度用完也会这样，可以去 proxycheck.io 申请免费密钥。

**误拦了正常玩家**

用 `/jinkra whitelist add <IP>` 放行。

## 运行要求

Bukkit / Spigot / Paper 1.13+，Java 8+。实测环境为 Paper 1.16.5（Java 17）和 1.21.11（Java 21），数据库为 H2、SQLite、MariaDB。PostgreSQL、Redis、RabbitMQ 本版没有重新实测。

## 构建

需要 JDK 11 或更高版本和 Maven：

```bash
mvn package
```

成品在 `target/Jinkra-VPN-<版本>.jar`。

## 更新日志

### 1.0.1

- 源码改为可以直接用 Maven 构建。
- 权限统一为文档里的 `jinkra.*`，OP 不再默认绕过检测。
- `/jinkra check` 支持 IP，白名单支持网段并能真正放行。
- 统计和日志改为记录真实数据。
- 停用已经失效的检测源和 MCLeaks 查询。
- 去掉原插件的数据上报、更新检查和启动时下载依赖。

### 1.0.0

- 首次发布。

## 许可与署名

基于 egg82 的 [AntiVPN 6.4.13](https://github.com/egg82/AntiVPN)，MIT 许可证，见 [LICENSE-AntiVPN.txt](LICENSE-AntiVPN.txt)。Jinkra 在其上增加了 `/jinkra` 命令、IP 白名单、统计、事件日志和中文提示。
