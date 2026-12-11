# Building NewbieProtection Plugin

## Prerequisites
- Java 21+ (required for Paper 1.21.4)
- Maven 3.8+

## Build Steps

### Option 1: Using Maven (Recommended)

```bash
# Navigate to the plugin directory
cd NewbieProtection

# Clean and package
mvn clean package
```

The compiled JAR will be at: `target/NewbieProtection-1.0.0.jar`

### Option 2: Using the Maven Wrapper (if you want to commit it)

```bash
# Generate wrapper (run once)
mvn wrapper:wrapper

# Then use wrapper
./mvnw clean package
```

## Installation

1. Copy `target/NewbieProtection-1.0.0.jar` to your Paper server's `plugins/` folder
2. Restart the server (or use `/plugman load NewbieProtection` if you have PlugMan)
3. The plugin will generate `config.yml` in `plugins/NewbieProtection/`

## Configuration

Edit `plugins/NewbieProtection/config.yml`:

```yaml
protection-duration-minutes: 120  # Change protection time (in minutes)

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

disabled-worlds: []  # Add world names to disable protection in specific worlds
```

## Commands

| Command | Permission | Description |
|---------|------------|-------------|
| `/newbie` or `/np` | `newbieprotection.check` (default: everyone) | Check your protection status |
| `/newbieprotection reload` | `newbieprotection.admin` (default: OP) | Reload config |
| `/newbieprotection settime <minutes>` | `newbieprotection.admin` | Set protection duration |
| `/newbieprotection check <player>` | `newbieprotection.admin` | Check another player's status |
| `/newbieprotection status` | `newbieprotection.check` | Same as `/newbie` |

## Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `newbieprotection.admin` | OP | Admin commands (reload, settime, check others) |
| `newbieprotection.check` | Everyone | Check own protection status |
| `newbieprotection.bypass` | OP | Bypass protection (can attack/be attacked during protection) |

## Features

✅ **PvP-only protection** - New players can't attack or be attacked by other players  
✅ **Mobs can still kill them** - Environmental/mob damage works normally  
✅ **Configurable duration** - Set protection time in minutes via config or command  
✅ **OP-only config changes** - Only players with `newbieprotection.admin` (default OP) can modify settings  
✅ **Persistence** - Protection survives logout/restart (based on playtime)  
✅ **World-specific** - Disable in specific worlds via config  
✅ **Tab completion** - Full command tab completion support  
✅ **Color-coded messages** - All messages support `&` color codes  

## How It Works

1. **First Join**: When a brand new player joins (never played before), they get protection
2. **Duration**: Protection lasts for the configured minutes (default 120 = 2 hours)
3. **Protection Scope**: 
   - ✅ Protected from PvP damage (both dealing and receiving)
   - ❌ NOT protected from mobs, fall damage, lava, etc.
4. **Expiration**: Protection expires automatically, player gets a message
5. **Returning Players**: If they log out and back in, remaining time continues
6. **Ops**: Players with `newbieprotection.bypass` (default OP) ignore protection entirely

## Updating Protection Time

**Via Config:**
1. Edit `plugins/NewbieProtection/config.yml`
2. Change `protection-duration-minutes: 120`
3. Run `/np reload` in-game

**Via Command (OP only):**
```
/np settime 60    # 1 hour
/np settime 480   # 8 hours
/np settime 1440  # 24 hours
```