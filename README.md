# NewbieProtection

A Paper 1.21.4 plugin that gives new players PvP protection for a configurable duration. New players cannot attack or be attacked by other players, but can still take damage from mobs, environment, etc. — perfect for "grind safely" servers.

## Features

- 🛡️ **PvP-only protection** - Blocks player-vs-player damage both ways
- ⚔️ **Mobs still work** - Players can grind, farm, fight mobs normally
- ⏱️ **Configurable duration** - Set protection time in minutes (default: 120 = 2 hours)
- 👑 **OP-only config** - Only operators can change settings
- 💾 **Persists across logout** - Protection time continues when player rejoins
- 🌍 **Per-world control** - Disable in specific worlds via config
- 🎨 **Customizable messages** - All messages support color codes (`&a`, `&c`, etc.)
- ⌨️ **Tab completion** - Full command autocomplete support

## Quick Start

### Download Pre-built JAR
1. Go to [Releases](../../releases) and download the latest `NewbieProtection-1.0.0.jar`
2. Place in your server's `plugins/` folder
3. Restart server

### Build Yourself
```bash
git clone https://github.com/YOUR_USERNAME/NewbieProtection.git
cd NewbieProtection
mvn clean package
# JAR at target/NewbieProtection-1.0.0.jar
```

## Commands

| Command | Aliases | Permission | Description |
|---------|---------|------------|-------------|
| `/newbie` | `/np`, `/newbiestatus` | `newbieprotection.check` (default: everyone) | Check your protection status |
| `/newbieprotection reload` | `/np reload` | `newbieprotection.admin` (default: OP) | Reload config |
| `/newbieprotection settime <minutes>` | `/np settime` | `newbieprotection.admin` | Set protection duration |
| `/newbieprotection check <player>` | `/np check` | `newbieprotection.admin` | Check another player's status |
| `/newbieprotection status` | `/np status` | `newbieprotection.check` | Same as `/newbie` |

## Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `newbieprotection.admin` | OP | Admin commands (reload, settime, check others) |
| `newbieprotection.check` | Everyone | Check own protection status |
| `newbieprotection.bypass` | OP | Bypass protection entirely |

## Configuration

Generated at `plugins/NewbieProtection/config.yml` on first run:

```yaml
protection-duration-minutes: 120  # Protection time in minutes

messages:
  protection-active: "&aYou have newbie protection for %time%! You cannot attack or be attacked by players."
  protection-expired: "&cYour newbie protection has expired. You can now PvP!"
  cannot-attack: "&cYou cannot attack players while under newbie protection!"
  cannot-be-attacked: "&cYou cannot attack %player% - they have newbie protection!"
  status-active: "&aNewbie Protection: &eActive &7(%time% remaining)"
  status-expired: "&cNewbie Protection: &eExpired"
  config-reloaded: "&aNewbieProtection config reloaded!"
  time-set: "&aNewbie protection duration set to %time% minutes."
  no-permission: "&cYou don't have permission to use this command!"

show-status-on-join: true

disabled-worlds: []  # Add world names to disable protection (e.g., "world_nether")
```

## How It Works

1. **First Join**: Brand new players (never played before) get protection automatically
2. **Duration**: Protection lasts for configured minutes (survives logout/restart)
3. **Scope**: 
   - ✅ Blocked: Player damaging player, player being damaged by player
   - ❌ Allowed: Mobs, fall damage, lava, drowning, etc.
4. **Expiration**: Auto-expires, player notified
5. **Ops bypass**: Players with `newbieprotection.bypass` ignore protection

## Changing Protection Time

**In-game (OP):**
```
/np settime 60     # 1 hour
/np settime 480    # 8 hours  
/np settime 1440   # 24 hours
/np reload         # Apply config changes
```

**Via config.yml:** Edit `protection-duration-minutes` then `/np reload`

## Requirements

- Paper 1.21.4+ (or any 1.21.x Paper/Spigot)
- Java 21+

## License

MIT - Feel free to use, modify, distribute.