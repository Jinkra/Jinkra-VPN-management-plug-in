# Jinkra VPN

Blocks VPN / proxy players on Bukkit, Spigot and Paper servers, with simple admin commands, an IP whitelist, statistics and logging.

[中文文档](README_ZH.md) · [Quick reference](QUICK_REFERENCE.txt) · [Install guide](INSTALL.txt)

## Install

1. Download `Jinkra-VPN-<version>.jar` from [Releases](../../releases) (or [build it](#build)).
2. Put it in the server's `plugins/` folder and restart.

Detection works immediately: the default source (proxycheck.io) needs no key. Everything is bundled in the jar (about 34 MB), so nothing is downloaded on start-up.

**Upgrading from 1.0.0:** replace the old jar. If your existing `config.yml` still has `iptrooper`, `teoh` or `vpnblocker` enabled, disable them: the first two services are offline and the last now needs a key.

## Commands

| Command | What it does | Permission |
|---|---|---|
| `/jinkra help` | Show help | none |
| `/jinkra check <player or IP>` | Check a player or an IP | `jinkra.check` |
| `/jinkra whitelist add <IP or CIDR>` | Always allow an IP or range | `jinkra.whitelist.manage` |
| `/jinkra whitelist remove <IP or CIDR>` | Remove it | `jinkra.whitelist.manage` |
| `/jinkra whitelist list` | List the whitelist | `jinkra.whitelist.manage` |
| `/jinkra stats` | Show statistics | `jinkra.stats` |
| `/jinkra reload` | Reload the configuration | `jinkra.admin` |

All permissions default to OP. `jinkra.bypass` (skip the check) is granted to nobody by default, OPs included. To honour it for players who are still logging in, a permissions plugin such as LuckPerms is needed.

## Detection sources

| Source | Status (checked December 2026) |
|---|---|
| proxycheck | Works without a key; **enabled by default** |
| getipintel | Needs your contact e-mail in `contact` |
| ipqualityscore, iphub, iphunter, vpnblocker, ip2proxy, shodan, ipinfo | Need an API key |
| iptrooper, teoh | Service offline, leave disabled |

- `cascade` (default) uses the first source that answers.
- `consensus` asks every enabled source and blocks when at least `min-consensus` of them agree.

If no source answers, players are allowed in, so an outage never locks everyone out.

The MCLeaks service is offline, so MCLeaks detection is no longer performed.

## Storage and multiple servers

H2 is the default and needs no setup. SQLite, MySQL, MariaDB and PostgreSQL can be selected in `config.yml`; Redis and RabbitMQ can share results between servers.

## Behind a proxy

With BungeeCord or Velocity, enable IP forwarding. Otherwise every player appears to come from the proxy's own address and nothing is detected.

## Requirements

Bukkit/Spigot/Paper 1.13+ and Java 8+. Tested on Paper 1.16.5 (Java 17) and 1.21.11 (Java 21), with H2, SQLite and MariaDB. PostgreSQL, Redis and RabbitMQ have not been re-tested in this version.

## Build

JDK 11 or newer and Maven:

```bash
mvn package
```

The plugin is written to `target/Jinkra-VPN-<version>.jar`.

## Credits

Based on [AntiVPN 6.4.13](https://github.com/egg82/AntiVPN) by egg82, MIT License, see [LICENSE-AntiVPN.txt](LICENSE-AntiVPN.txt). Jinkra added the `/jinkra` commands, IP whitelist, statistics, event log and Chinese messages, and removed the original's telemetry and update checks.
