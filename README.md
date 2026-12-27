# IPWL - IP-Based Whitelist for Minecraft (Fabric)

**Minecraft:** 1.21.1-26.4.1 &nbsp;|&nbsp; **Loader:** Fabric &nbsp;|&nbsp; **Java:** 25 &nbsp;|&nbsp; **License:** GPL-3.0 &nbsp;|&nbsp; **[Documentation](docs.md)**

A server-side mod that adds a second security layer on top of Mojang authentication. Every player is bound to one or more approved IP addresses, even if someone has a valid account, they cannot join unless they are connecting from a pre-approved IP. Connections are blocked before authentication even completes, so rejected players consume minimal server resources.

---

## Version Branches

Each supported Minecraft version is maintained in its own dedicated branch:

| Minecraft Version | Branch | Status |
|---|---|---|
| **26.4.1** | [`26.4.1`](https://github.com/Dany0443/ipwl/tree/26.4.1) | Manual build |
| **26.4** | [`main`](https://github.com/Dany0443/ipwl/tree/main) / [`26.4`](https://github.com/Dany0443/ipwl/tree/26.4) | Active |
| **26.3** | [`26.3`](https://github.com/Dany0443/ipwl/tree/26.3) | Maintained |
| **26.2** | [`26.2`](https://github.com/Dany0443/ipwl/tree/26.2) | Maintained |
| **26.1** | [`26.1`](https://github.com/Dany0443/ipwl/tree/26.1) | Maintained |
| **1.21.11** | [`1.21.11`](https://github.com/Dany0443/ipwl/tree/1.21.11) | 1.5.6 backport |
| **1.21.10** | [`1.21.10`](https://github.com/Dany0443/ipwl/tree/1.21.10) | Paused |
| **1.21.9** | [`1.21.9`](https://github.com/Dany0443/ipwl/tree/1.21.9) | 1.5.6 backport |
| **1.21.8** | [`1.21.8`](https://github.com/Dany0443/ipwl/tree/1.21.8) | Paused |
| **1.21.7** | [`1.21.7`](https://github.com/Dany0443/ipwl/tree/1.21.7) | 1.5.6 backport |
| **1.21.6** | [`1.21.6`](https://github.com/Dany0443/ipwl/tree/1.21.6) | Paused |
| **1.21.5** | [`1.21.5`](https://github.com/Dany0443/ipwl/tree/1.21.5) | Paused |
| **1.21.4** | [`1.21.4`](https://github.com/Dany0443/ipwl/tree/1.21.4) | Paused |
| **1.21.3** | [`1.21.3`](https://github.com/Dany0443/ipwl/tree/1.21.3) | Paused |
| **1.21.2** | [`1.21.2`](https://github.com/Dany0443/ipwl/tree/1.21.2) | Paused |
| **1.21.1** | [`1.21.1`](https://github.com/Dany0443/ipwl/tree/1.21.1) | 1.5.6 backport |

---

IPWL 1.5.6 includes the same temporary-ban controls for Minecraft 1.21.1, 1.21.7, 1.21.9, 1.21.11, 26.1, 26.2, 26.3 and 26.4.

## Building from Source

```bash
git clone https://github.com/Dany0443/ipwl.git
cd ipwl

# Build and test Minecraft 26.4 on main with Java 25
./gradlew build
```

Each version branch defaults to its own Minecraft release. For older versions, switch to the matching branch and run `./gradlew build`. The installable jars are in `build/libs/`. Skip the `-sources.jar` files.

---

## Contributing and Commit Convention

Please see [CONTRIBUTING.md](CONTRIBUTING.md) for branch workflow, Conventional Commit guidelines (`chore:`, `fix:`, `security:`, `feat:`), and pull request instructions.

---

## Installation

For IPWL 1.5.6, use Java 25 and [Fabric Loader](https://fabricmc.net/use/server/) 0.20.1 or newer. Choose the row that matches your server.

| Minecraft | IPWL jar | Tested Fabric API |
|---|---|---|
| 26.4.1 (manual build) | `ipwhitelist-1.5.6-mc26.4.1.jar` | [0.170.1+26.4.1](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.170.1+26.4.1/fabric-api-0.170.1+26.4.1.jar) |
| 26.4 | `ipwhitelist-1.5.6-mc26.4.jar` | [0.169.4+26.4](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.169.4+26.4/fabric-api-0.169.4+26.4.jar) |
| 26.3 | `ipwhitelist-1.5.6-mc26.3.jar` | `0.162.0+26.3` |
| 26.2 | `ipwhitelist-1.5.6-mc26.2.jar` | `0.152.1+26.2` |
| 26.1 | `ipwhitelist-1.5.6-mc26.1.jar` | `0.145.1+26.1` |
| 1.21.11 | `ipwhitelist-1.5.6-mc1.21.11.jar` | `0.141.4+1.21.11` |
| 1.21.9 | `ipwhitelist-1.5.6-mc1.21.9.jar` | `0.134.1+1.21.9` |
| 1.21.7 | `ipwhitelist-1.5.6-mc1.21.7.jar` | `0.129.0+1.21.7` |
| 1.21.1 | `ipwhitelist-1.5.6-mc1.21.1.jar` | `0.116.11+1.21.1` |

1. Place one IPWL jar and the matching Fabric API jar in the server's `mods/` folder. Clients need neither mod.
2. Start the server. IPWL creates `config/ipwl.json` automatically.
3. In the server console, run `ipwl add <player> <ip>` to allow your login and `ipwl admin add <player>` to manage IPWL in game.

---

## Admin Setup

The console, server operators and listed IPWL admins can run IPWL commands. IPWL admins do not need OP. During lockdown, only listed IPWL admins can join, and the usual whitelist checks still apply.

```
/ipwl admin add <player>     - Grant IPWL access (saved to config immediately)
/ipwl admin remove <player>  - Revoke access instantly, refreshes their command tree
/ipwl admin list             - Show all current IPWL admins
```

Removing an admin refreshes their commands immediately. Server operators retain access through OP.

---

## Whitelist Commands

```
/ipwl add <player>           - Allow player from any IP
/ipwl add <player> <ip>      - Allow player from a specific IP
/ipwl addip <player> <ip>    - Add a second allowed IP to an existing player
/ipwl removeip <player> <ip> - Remove one specific IP from a player
/ipwl remove <player>        - Remove player entirely and kick them if online
/ipwl list                   - Show all whitelisted players and their IPs
/ipwl reload                 - Reload config and whitelist from disk
```

**IP formats supported:**
- Exact: `192.168.1.5`
- Wildcard suffix: `192.168.1.*` (matches any IP starting with that prefix)
- CIDR notation: `192.168.1.0/24` (works for both IPv4 and IPv6)
- Any IP: `*` (player can join from anywhere)

---

## Temporary Access

```
/ipwl tempadd <player> <ip> <duration>
```

Grants access for a limited time without modifying the permanent whitelist. Duration examples: `30m`, `2h`, `1d`, `3600s`. When the time expires, all online admins are notified automatically.

---

## IP Bans

```
/ipwl banip <ip>       - Permanently ban an IP (blocks all accounts from it)
/ipwl unbanip <ip>     - Lift a permanent ban
/ipwl banip list       - Show all permanently banned IPs
/ipwl tempban list     - Show temporary bans, reasons and seconds remaining
/ipwl tempban remove <ip> - Clear a temporary ban immediately
```

Permanent bans are saved to `config/ipwl.json` and survive server restarts.

---

## Security Tools

```
/lockdown on     - Block all new connections immediately (admins still allowed)
/lockdown off    - Resume normal operation
/seen <player>   - Show last known IP and timestamp for a player
/connections     - List all currently active connections
/security status - Show live security stats (blocked, allowed, temp bans, etc.)
```

---

## Unknown Player Alerts

When someone tries to join and is not on the whitelist, every online admin receives a chat message with two clickable buttons:

- **[Accept]** - runs `/ipwl add <player> <ip>` instantly
- **[Ban IP]** - runs `/ipwl banip <ip>` instantly

At the same time, the server console prints a clearly visible block:

```
[IPWL] ====================================================
[IPWL]   !! UNKNOWN CONNECTION ATTEMPT !!
[IPWL] ====================================================
[IPWL]   Name   : Steve
[IPWL]   IP     : 192.168.1.100
[IPWL]   To add : /ipwl add Steve 192.168.1.100
[IPWL]   To ban : /ipwl banip 192.168.1.100
[IPWL] ====================================================
```

All admin actions (accept, ban, remove) are broadcast to every online admin so no one acts on stale information.

---

## Bruteforce & Rate Limiting

IPWL uses these defaults for new connections. Change the settings in `config/ipwl.json` and run `/ipwl reload`. Active bans keep their original expiry.

| Pattern | Action |
|---|---|
| Same IP tries 3+ different usernames within 60 seconds | **1-hour ban** (bot / credential stuffing) |
| Same IP hammers the server too fast (rate limit threshold) | **5-minute ban** (configurable) |
| Permanent ban in config | Blocked forever |

Temporary bans apply until expiry, manual removal or server restart. Clearing a temporary ban resets the attempt counters for that IP. Permanent bans and whitelist rules still apply.

---

## Logging

```
/ipwl logs verbose   - Log all attempts, retries, and debug info
/ipwl logs silent    - Log only kicks and critical security events (default)
```

The console always shows unknown-player alerts and bruteforce detections regardless of log level.

---

## Configuration

Located at `config/ipwl.json`. Created automatically on first run.

| Field | Default | Description |
|---|---|---|
| `maxConnectionsPerIp` | `2` | Max simultaneous sessions from one IP |
| `rateLimitWindowMs` | `1000` | Minimum ms between connections from same IP |
| `maxFailuresBeforeTempBan` | `5` | Rate limit failures before 5-min temp ban |
| `tempBanDurationMs` | `300000` | Rate-limit ban duration (ms) |
| `bruteforceWindowMs` | `60000` | Sliding window for counting names per IP (ms) |
| `bruteforceNameThreshold` | `3` | Distinct names that trigger a ban, ignoring case |
| `bruteforceBanMs` | `3600000` | Brute-force ban duration (ms) |
| `enableRateLimit` | `true` | Toggle rate limiting |
| `enableDuplicateCheck` | `true` | Block duplicate logins for the same username |
| `enableJoinAlerts` | `true` | Send admin alerts for unknown players |
| `alertCooldownMs` | `30000` | Minimum ms between alerts for the same IP |
| `verboseLogging` | `false` | Mirrors `/ipwl logs verbose` |
| `allowWildcardIps` | `true` | Allow `*` as a wildcard IP entry |
| `allowSubnetPatterns` | `true` | Allow `192.168.1.*` style patterns |
| `admins` | `[]` | List of IPWL admin usernames |
| `bannedIps` | `[]` | Permanently banned IPs |

---

## Data Files

| File | Contents |
|---|---|
| `config/ipwl.json` | All settings, admin list, permanent IP bans |
| `config/ipwl_whitelist.json` | Player -> IP mappings |
| `config/ipwl-stats.json` | Persistent connection statistics (survives restarts) |
| `config/ipwl-seen.json` | Last-seen data for `/seen` command |
| `config/ipwl-lang.json` | Optional message overrides (no rebuild needed) |

To customise any in-game message, create `config/ipwl-lang.json` on the server and add only the keys you want to change. This file takes priority over the built-in strings.

---

## How It Works (Brief)

IPWL intercepts the login hello packet (`ServerboundHelloPacket`) before Mojang authentication starts. The checks run in this order:

1. Lockdown mode -> block non-admins
2. Permanent IP ban -> block
3. Temp ban (rate limit or bruteforce escalation) -> block
4. Brute-force detection -> temporary ban at the configured name threshold
5. Rate limit (too fast) -> block, escalate to temp ban after threshold
6. Duplicate login check -> block
7. Whitelist IP check -> block + fire admin alert if not listed
8. Max connections per IP -> block
9. Allow - secondary async re-verification runs post-join as a safety net
