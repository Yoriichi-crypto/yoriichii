package com.newbieprotection;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.ChatColor;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class NewbieProtection extends JavaPlugin implements Listener {

    private FileConfiguration config;
    private File configFile;
    private final Map<UUID, Long> protectionEndTimes = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitRunnable> protectionTasks = new ConcurrentHashMap<>();
    private long protectionDurationMillis;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadConfig();

        getServer().getPluginManager().registerEvents(this, this);
        getCommand("newbieprotection").setExecutor(this);
        getCommand("newbieprotection").setTabCompleter(new NewbieTabCompleter());
        getCommand("newbie").setExecutor(this);

        getLogger().info("NewbieProtection has been enabled!");
    }

    @Override
    public void onDisable() {
        // Cancel all running tasks
        for (BukkitRunnable task : protectionTasks.values()) {
            task.cancel();
        }
        protectionTasks.clear();
        protectionEndTimes.clear();
        getLogger().info("NewbieProtection has been disabled!");
    }

    private void loadConfig() {
        config = getConfig();
        configFile = new File(getDataFolder(), "config.yml");
        protectionDurationMillis = config.getLong("protection-duration-minutes", 120) * 60 * 1000L;
    }

    public void reloadPluginConfig() {
        reloadConfig();
        loadConfig();
    }

    public long getProtectionDurationMillis() {
        return protectionDurationMillis;
    }

    public boolean isWorldDisabled(String worldName) {
        List<String> disabled = config.getStringList("disabled-worlds");
        return disabled.contains(worldName);
    }

    public String getMessage(String path) {
        return ChatColor.translateAlternateColorCodes('&', config.getString("messages." + path, ""));
    }

    public void startProtection(Player player) {
        UUID uuid = player.getUniqueId();
        long endTime = System.currentTimeMillis() + protectionDurationMillis;
        protectionEndTimes.put(uuid, endTime);

        // Cancel existing task if any
        if (protectionTasks.containsKey(uuid)) {
            protectionTasks.get(uuid).cancel();
        }

        // Schedule expiration task
        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                protectionEndTimes.remove(uuid);
                protectionTasks.remove(uuid);
                if (player.isOnline()) {
                    player.sendMessage(getMessage("protection-expired"));
                }
            }
        };
        task.runTaskLater(this, protectionDurationMillis / 50); // Convert ms to ticks
        protectionTasks.put(uuid, task);

        if (config.getBoolean("show-status-on-join", true)) {
            String time = formatTime(protectionDurationMillis);
            player.sendMessage(getMessage("protection-active").replace("%time%", time));
        }
    }

    public boolean hasProtection(Player player) {
        UUID uuid = player.getUniqueId();
        Long endTime = protectionEndTimes.get(uuid);
        if (endTime == null) return false;
        return System.currentTimeMillis() < endTime;
    }

    public long getRemainingTime(Player player) {
        UUID uuid = player.getUniqueId();
        Long endTime = protectionEndTimes.get(uuid);
        if (endTime == null) return 0;
        return Math.max(0, endTime - System.currentTimeMillis());
    }

    public void removeProtection(Player player) {
        UUID uuid = player.getUniqueId();
        protectionEndTimes.remove(uuid);
        if (protectionTasks.containsKey(uuid)) {
            protectionTasks.get(uuid).cancel();
            protectionTasks.remove(uuid);
        }
    }

    public String formatTime(long millis) {
        long minutes = millis / 60000;
        long seconds = (millis % 60000) / 1000;
        if (minutes > 0) {
            return minutes + "m " + seconds + "s";
        }
        return seconds + "s";
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Check if world is disabled
        if (isWorldDisabled(player.getWorld().getName())) {
            return;
        }

        // Check if player has permission to bypass
        if (player.hasPermission("newbieprotection.bypass")) {
            return;
        }

        // Only apply to new players (never joined before)
        if (!player.hasPlayedBefore()) {
            startProtection(player);
        } else if (hasProtection(player)) {
            // Returning player with existing protection
            if (config.getBoolean("show-status-on-join", true)) {
                long remaining = getRemainingTime(player);
                String time = formatTime(remaining);
                player.sendMessage(getMessage("status-active").replace("%time%", time));
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        // Protection persists across logout - we keep the end time
        // The task will continue running and expire naturally
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        // Only handle player vs player damage
        if (!(event.getDamager() instanceof Player) || !(event.getEntity() instanceof Player)) {
            return; // Allow mob damage, environmental damage, etc.
        }

        Player attacker = (Player) event.getDamager();
        Player victim = (Player) event.getEntity();

        // Check if world is disabled
        if (isWorldDisabled(attacker.getWorld().getName()) || isWorldDisabled(victim.getWorld().getName())) {
            return;
        }

        // Check bypass permissions
        if (attacker.hasPermission("newbieprotection.bypass") || victim.hasPermission("newbieprotection.bypass")) {
            return;
        }

        // Check if attacker has protection (cannot attack)
        if (hasProtection(attacker)) {
            event.setCancelled(true);
            attacker.sendMessage(getMessage("cannot-attack"));
            return;
        }

        // Check if victim has protection (cannot be attacked)
        if (hasProtection(victim)) {
            event.setCancelled(true);
            attacker.sendMessage(getMessage("cannot-be-attacked").replace("%player%", victim.getName()));
            return;
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("newbieprotection") || command.getName().equalsIgnoreCase("np") || command.getName().equalsIgnoreCase("newbie")) {
            if (args.length == 0) {
                // /newbie or /np - show status
                if (!(sender instanceof Player)) {
                    sender.sendMessage(getMessage("no-permission"));
                    return true;
                }
                Player player = (Player) sender;
                if (!player.hasPermission("newbieprotection.check")) {
                    player.sendMessage(getMessage("no-permission"));
                    return true;
                }

                if (hasProtection(player)) {
                    long remaining = getRemainingTime(player);
                    String time = formatTime(remaining);
                    player.sendMessage(getMessage("status-active").replace("%time%", time));
                } else {
                    player.sendMessage(getMessage("status-expired"));
                }
                return true;
            }

            String subCommand = args[0].toLowerCase();

            switch (subCommand) {
                case "reload":
                    if (!sender.hasPermission("newbieprotection.admin")) {
                        sender.sendMessage(getMessage("no-permission"));
                        return true;
                    }
                    reloadPluginConfig();
                    sender.sendMessage(getMessage("config-reloaded"));
                    return true;

                case "settime":
                    if (!sender.hasPermission("newbieprotection.admin")) {
                        sender.sendMessage(getMessage("no-permission"));
                        return true;
                    }
                    if (args.length < 2) {
                        sender.sendMessage(ChatColor.RED + "Usage: /np settime <minutes>");
                        return true;
                    }
                    try {
                        long minutes = Long.parseLong(args[1]);
                        if (minutes < 0) {
                            sender.sendMessage(ChatColor.RED + "Time must be positive!");
                            return true;
                        }
                        config.set("protection-duration-minutes", minutes);
                        saveConfig();
                        protectionDurationMillis = minutes * 60 * 1000L;
                        sender.sendMessage(getMessage("time-set").replace("%time%", String.valueOf(minutes)));
                    } catch (NumberFormatException e) {
                        sender.sendMessage(ChatColor.RED + "Invalid number!");
                    }
                    return true;

                case "check":
                    if (!sender.hasPermission("newbieprotection.admin")) {
                        sender.sendMessage(getMessage("no-permission"));
                        return true;
                    }
                    if (args.length < 2) {
                        sender.sendMessage(ChatColor.RED + "Usage: /np check <player>");
                        return true;
                    }
                    Player target = getServer().getPlayer(args[1]);
                    if (target == null) {
                        sender.sendMessage(ChatColor.RED + "Player not found or not online!");
                        return true;
                    }
                    if (hasProtection(target)) {
                        long remaining = getRemainingTime(target);
                        String time = formatTime(remaining);
                        sender.sendMessage(ChatColor.GREEN + target.getName() + " has protection: " + time + " remaining");
                    } else {
                        sender.sendMessage(ChatColor.RED + target.getName() + " has no protection");
                    }
                    return true;

                case "status":
                    if (!(sender instanceof Player)) {
                        sender.sendMessage(getMessage("no-permission"));
                        return true;
                    }
                    Player player = (Player) sender;
                    if (!player.hasPermission("newbieprotection.check")) {
                        player.sendMessage(getMessage("no-permission"));
                        return true;
                    }
                    if (hasProtection(player)) {
                        long remaining = getRemainingTime(player);
                        String time = formatTime(remaining);
                        player.sendMessage(getMessage("status-active").replace("%time%", time));
                    } else {
                        player.sendMessage(getMessage("status-expired"));
                    }
                    return true;

                default:
                    sender.sendMessage(ChatColor.RED + "Unknown subcommand! Use: reload, settime, check, status");
                    return true;
            }
        }
        return false;
    }

    public static class NewbieTabCompleter implements TabCompleter {
        @Override
        public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
            List<String> completions = new ArrayList<>();
            if (args.length == 1) {
                if (sender.hasPermission("newbieprotection.admin")) {
                    completions.addAll(Arrays.asList("reload", "settime", "check"));
                }
                completions.add("status");
            } else if (args.length == 2 && args[0].equalsIgnoreCase("settime")) {
                completions.add("<minutes>");
            } else if (args.length == 2 && args[0].equalsIgnoreCase("check")) {
                for (Player p : sender.getServer().getOnlinePlayers()) {
                    completions.add(p.getName());
                }
            }
            return completions;
        }
    }
}