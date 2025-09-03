package com.mjwitz.alltheplugins;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.command.CommandMap;
import org.bukkit.plugin.SimplePluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.md_5.bungee.api.chat.ClickEvent;
import com.mjwitz.alltheplugins.party.PartyCommands;
import com.mjwitz.alltheplugins.party.PartyListener;
import com.mjwitz.alltheplugins.party.PartyManager;
import net.md_5.bungee.api.chat.TextComponent;

public class AllThePlugins extends JavaPlugin implements CommandExecutor, Listener {

    // File configurations for data persistence.
    private FileConfiguration dataConfig;
    private File dataFile;

    // Data maps for runtime storage.
    private final Map<UUID, UUID> tpaRequests = new HashMap<>();
    private final Map<UUID, BukkitTask> tpaTimers = new HashMap<>();
    private final Map<UUID, Location> lastLocations = new HashMap<>();
    private final Set<UUID> mutedPlayers = new java.util.HashSet<>();
    private PartyManager partyManager;

    @Override
    public void onEnable() {
        // Save the default config.yml if it doesn't exist.
        saveDefaultConfig();

        // Initialize the data file for homes, warps, and other persistent data.
        dataFile = new File(getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                getLogger().severe("Could not create data.yml!");
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        // Register all command executors.
        getCommand("home").setExecutor(this);
        getCommand("sethome").setExecutor(this);
        getCommand("delhome").setExecutor(this);
        getCommand("spawn").setExecutor(this);
        getCommand("setspawn").setExecutor(this);
        getCommand("tp").setExecutor(this);
        getCommand("tpa").setExecutor(this);
        getCommand("help").setExecutor(this);
        getCommand("mute").setExecutor(this);
        getCommand("unmute").setExecutor(this);
        getCommand("broadcast").setExecutor(this);
        getCommand("fly").setExecutor(this);
        getCommand("top").setExecutor(this);
        getCommand("time").setExecutor(this);
        getCommand("kick").setExecutor(this);
        getCommand("setwarp").setExecutor(this);
        getCommand("warp").setExecutor(this);
        getCommand("invsee").setExecutor(this);
        getCommand("back").setExecutor(this);

        // Register the event listener class.
        getServer().getPluginManager().registerEvents(this, this);

        // Initialize the party manager and register commands and listeners.
        partyManager = new PartyManager();
        getCommand("party").setExecutor(new PartyCommands(partyManager));
        getServer().getPluginManager().registerEvents(new PartyListener(partyManager), this);

        // Register hidden commands for TPA.
        try {
            final Field commandMapField = SimplePluginManager.class.getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            final CommandMap commandMap = (CommandMap) commandMapField.get(getServer().getPluginManager());
            
            Command tpAcceptCommand = new Command("tpaccept") {
                @Override
                public boolean execute(CommandSender sender, String commandLabel, String[] args) {
                    if (!(sender instanceof Player)) return false;
                    return handleTpaAccept((Player) sender, args);
                }
            };
            
            Command tpDenyCommand = new Command("tpdeny") {
                @Override
                public boolean execute(CommandSender sender, String commandLabel, String[] args) {
                    if (!(sender instanceof Player)) return false;
                    return handleTpaDeny((Player) sender, args);
                }
            };
            
            commandMap.register("alltheplugins", tpAcceptCommand);
            commandMap.register("alltheplugins", tpDenyCommand);
        } catch (Exception e) {
            e.printStackTrace();
        }

        getLogger().info("All the Plugins has been enabled!");
    }

    @Override
    public void onDisable() {
        // Cancel any pending TPA tasks.
        tpaTimers.values().forEach(BukkitTask::cancel);
        
        // Save all data to the data.yml file.
        saveData();

        getLogger().info("All the Plugins has been disabled!");
    }

    private void saveData() {
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            getLogger().severe("Could not save data.yml!");
        }
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        // This is a simple flag to prevent the /back command from saving its own teleport.
        if (event.getPlayer().hasMetadata("isBackTeleport")) {
            event.getPlayer().removeMetadata("isBackTeleport", this);
            return;
        }

        // Save the player's last location before they teleport.
        lastLocations.put(event.getPlayer().getUniqueId(), event.getFrom());
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        if (mutedPlayers.contains(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ChatColor.RED + "You are currently muted and cannot chat.");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;
        String commandName = command.getName().toLowerCase();

        switch (commandName) {
            case "home":
                handleHomeCommand(player, args);
                break;
            case "sethome":
                handleSetHomeCommand(player, args);
                break;
            case "delhome":
                handleDelHomeCommand(player, args);
                break;
            case "spawn":
                handleSpawnCommand(player);
                break;
            case "setspawn":
                handleSetSpawnCommand(player);
                break;
            case "tp":
                handleTeleportCommand(player, args);
                break;
            case "tpa":
                handleTpaCommand(player, args);
                break;
            case "help":
                handleHelpCommand(player);
                break;
            case "mute":
                handleMuteCommand(player, args);
                break;
            case "unmute":
                handleUnmuteCommand(player, args);
                break;
            case "broadcast":
                handleBroadcastCommand(player, args);
                break;
            case "fly":
                handleFlyCommand(player);
                break;
            case "top":
                handleTopCommand(player);
                break;
            case "time":
                handleTimeCommand(player, args);
                break;
            case "kick":
                handleKickCommand(player, args);
                break;
            case "setwarp":
                handleSetWarpCommand(player, args);
                break;
            case "warp":
                handleWarpCommand(player, args);
                break;
            case "invsee":
                handleInvseeCommand(player, args);
                break;
            case "back":
                handleBackCommand(player);
                break;
            default:
                return false;
        }

        return true;
    }

    private void handleHomeCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.home")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }

        UUID playerId = player.getUniqueId();
        Set<String> homes = dataConfig.getConfigurationSection("players." + playerId + ".homes") != null ? dataConfig.getConfigurationSection("players." + playerId + ".homes").getKeys(false) : null;

        if (homes == null || homes.isEmpty()) {
            player.sendMessage(ChatColor.RED + "You do not have any homes set.");
            return;
        }

        String homeName;
        if (args.length == 0) {
            if (homes.size() > 1) {
                player.sendMessage(ChatColor.YELLOW + "You have multiple homes. Please click on the one you want to go to:");
                for (String name : homes) {
                    TextComponent homeLink = new TextComponent(ChatColor.AQUA + " - " + name);
                    homeLink.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/home " + name));
                    player.spigot().sendMessage(homeLink);
                }
                return;
            } else {
                homeName = homes.iterator().next();
            }
        } else {
            homeName = args[0];
            if (!homes.contains(homeName)) {
                player.sendMessage(ChatColor.RED + "Home '" + homeName + "' not found.");
                return;
            }
        }

        Location homeLocation = (Location) dataConfig.get("players." + playerId + ".homes." + homeName);
        if (homeLocation != null) {
            player.teleport(homeLocation);
            player.sendMessage(ChatColor.GREEN + "Teleported to home '" + homeName + "'.");
        } else {
            player.sendMessage(ChatColor.RED + "Home '" + homeName + "' not found.");
        }
    }

    private void handleSetHomeCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.sethome")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }

        UUID playerId = player.getUniqueId();
        String path = "players." + playerId + ".homes";
        int maxHomes = getConfig().getInt("max-homes", 3);
        boolean hasUnlimited = player.hasPermission("alltheplugins.sethome.unlimited");
        Set<String> homes = dataConfig.getConfigurationSection(path) != null ? dataConfig.getConfigurationSection(path).getKeys(false) : null;
        int currentHomes = homes != null ? homes.size() : 0;

        String homeName = "home";
        if (args.length > 0) {
            homeName = args[0];
        }

        if (currentHomes > 0 && args.length == 0) {
            player.sendMessage(ChatColor.RED + "You must specify a name for your home. " + ChatColor.YELLOW + "/sethome <name>");
            return;
        }

        if (currentHomes >= maxHomes && !hasUnlimited) {
            player.sendMessage(ChatColor.RED + "You have reached your maximum of " + maxHomes + " homes.");
            return;
        }

        dataConfig.set(path + "." + homeName, player.getLocation());
        saveData();
        player.sendMessage(ChatColor.GREEN + "Home '" + homeName + "' has been set.");
    }

    private void handleDelHomeCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.delhome")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /delhome <name>");
            return;
        }

        String homeName = args[0];
        UUID playerId = player.getUniqueId();
        String path = "players." + playerId + ".homes." + homeName;

        if (dataConfig.contains(path)) {
            dataConfig.set(path, null);
            saveData();
            player.sendMessage(ChatColor.GREEN + "Home '" + homeName + "' has been deleted.");
        } else {
            player.sendMessage(ChatColor.RED + "Home '" + homeName + "' not found.");
        }
    }

    private void handleSpawnCommand(Player player) {
        if (!player.hasPermission("alltheplugins.spawn")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }

        Location spawnLocation = (Location) dataConfig.get("spawn");
        if (spawnLocation != null) {
            player.teleport(spawnLocation);
            player.sendMessage(ChatColor.GREEN + "Teleported to spawn.");
        } else {
            player.sendMessage(ChatColor.RED + "Spawn has not been set.");
        }
    }

    private void handleSetSpawnCommand(Player player) {
        if (!player.hasPermission("alltheplugins.setspawn")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }

        dataConfig.set("spawn", player.getLocation());
        saveData();
        player.sendMessage(ChatColor.GREEN + "Spawn location has been set.");
    }

    private void handleTeleportCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.tp")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /tp <player>");
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target != null && target.isOnline()) {
            player.teleport(target.getLocation());
            player.sendMessage(ChatColor.GREEN + "Teleported to " + target.getName() + ".");
        } else {
            player.sendMessage(ChatColor.RED + "Player not found or is offline.");
        }
    }

    private void handleTpaCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.tpa")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /tpa <player>");
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            player.sendMessage(ChatColor.RED + "Player not found or is offline.");
            return;
        }

        // Cancel existing requests from this player to avoid spam.
        if (tpaRequests.containsKey(player.getUniqueId())) {
            tpaTimers.get(player.getUniqueId()).cancel();
            tpaRequests.remove(player.getUniqueId());
            tpaTimers.remove(player.getUniqueId());
        }

        // Store the TPA request.
        tpaRequests.put(player.getUniqueId(), target.getUniqueId());

        // Send a message to the target with clickable buttons.
        target.sendMessage(ChatColor.AQUA + player.getName() + " has sent you a teleport request.");
        TextComponent accept = new TextComponent(ChatColor.GREEN + "[Accept]");
        accept.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpaccept " + player.getName()));
        TextComponent deny = new TextComponent(ChatColor.RED + "[Deny]");
        deny.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpdeny " + player.getName()));
        target.spigot().sendMessage(accept, new TextComponent(" "), deny);
        target.playSound(target.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);

        player.sendMessage(ChatColor.YELLOW + "Teleport request sent to " + target.getName() + ". It will expire in 30 seconds.");

        // Create a timeout task.
        BukkitTask task = Bukkit.getScheduler().runTaskLater(this, () -> {
            if (tpaRequests.containsKey(player.getUniqueId()) && tpaRequests.get(player.getUniqueId()).equals(target.getUniqueId())) {
                tpaRequests.remove(player.getUniqueId());
                tpaTimers.remove(player.getUniqueId());
                player.sendMessage(ChatColor.RED + "Your teleport request to " + target.getName() + " has expired.");
                target.sendMessage(ChatColor.RED + "The teleport request from " + player.getName() + " has expired.");
            }
        }, 30 * 20L); // 30 seconds * 20 ticks per second

        tpaTimers.put(player.getUniqueId(), task);
    }
    
    private boolean handleTpaAccept(Player player, String[] args) {
        if (args.length == 0) return true;
        Player sender = Bukkit.getPlayer(args[0]);
        if (sender == null || !tpaRequests.containsKey(sender.getUniqueId()) || !tpaRequests.get(sender.getUniqueId()).equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "You do not have a pending teleport request from that player.");
            return true;
        }

        sender.teleport(player.getLocation());
        sender.sendMessage(ChatColor.GREEN + "Teleport request accepted by " + player.getName() + ".");
        player.sendMessage(ChatColor.GREEN + "You accepted " + sender.getName() + "'s teleport request.");

        tpaRequests.remove(sender.getUniqueId());
        if (tpaTimers.containsKey(sender.getUniqueId())) {
            tpaTimers.get(sender.getUniqueId()).cancel();
            tpaTimers.remove(sender.getUniqueId());
        }
        return true;
    }

    private boolean handleTpaDeny(Player player, String[] args) {
        if (args.length == 0) return true;
        Player sender = Bukkit.getPlayer(args[0]);
        if (sender == null || !tpaRequests.containsKey(sender.getUniqueId()) || !tpaRequests.get(sender.getUniqueId()).equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "You do not have a pending teleport request from that player.");
            return true;
        }

        sender.sendMessage(ChatColor.RED + player.getName() + " has denied your teleport request.");
        player.sendMessage(ChatColor.RED + "You denied " + sender.getName() + "'s teleport request.");

        tpaRequests.remove(sender.getUniqueId());
        if (tpaTimers.containsKey(sender.getUniqueId())) {
            tpaTimers.get(sender.getUniqueId()).cancel();
            tpaTimers.remove(sender.getUniqueId());
        }
        return true;
    }

    private void handleHelpCommand(Player player) {
        player.sendMessage(ChatColor.DARK_AQUA + "--- All The Plugins Commands ---");
        for (String cmdName : getDescription().getCommands().keySet()) {
            Command command = getCommand(cmdName);
            if (command != null && player.hasPermission(command.getPermission())) {
                player.sendMessage(ChatColor.YELLOW + "/" + cmdName + ChatColor.WHITE + ": " + command.getDescription());
            }
        }
    }

    private void handleMuteCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.mute")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /mute <player>");
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            player.sendMessage(ChatColor.RED + "Player not found or is offline.");
            return;
        }
        if (target.hasPermission("alltheplugins.mute.exempt")) {
            player.sendMessage(ChatColor.RED + "You cannot mute this player.");
            return;
        }

        if (mutedPlayers.add(target.getUniqueId())) {
            player.sendMessage(ChatColor.GREEN + target.getName() + " has been muted.");
            target.sendMessage(ChatColor.RED + "You have been muted by " + player.getName() + ".");
        } else {
            player.sendMessage(ChatColor.YELLOW + target.getName() + " is already muted.");
        }
    }

    private void handleUnmuteCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.unmute")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /unmute <player>");
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            player.sendMessage(ChatColor.RED + "Player not found or is offline.");
            return;
        }

        if (mutedPlayers.remove(target.getUniqueId())) {
            player.sendMessage(ChatColor.GREEN + target.getName() + " has been unmuted.");
            target.sendMessage(ChatColor.GREEN + "You have been unmuted by " + player.getName() + ".");
        } else {
            player.sendMessage(ChatColor.YELLOW + target.getName() + " is not muted.");
        }
    }

    private void handleBroadcastCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.broadcast")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /broadcast <message>");
            return;
        }

        String message = String.join(" ", args);
        Bukkit.broadcastMessage(ChatColor.BOLD.toString() + ChatColor.DARK_AQUA + "[Broadcast] " + ChatColor.RESET + ChatColor.YELLOW + message);
    }

    private void handleFlyCommand(Player player) {
        if (!player.hasPermission("alltheplugins.fly")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }

        if (player.getAllowFlight()) {
            player.setAllowFlight(false);
            player.sendMessage(ChatColor.RED + "Flight has been disabled.");
        } else {
            player.setAllowFlight(true);
            player.sendMessage(ChatColor.GREEN + "Flight has been enabled.");
        }
    }

    private void handleTopCommand(Player player) {
        if (!player.hasPermission("alltheplugins.top")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }

        Location loc = player.getLocation();
        loc.setY(player.getWorld().getHighestBlockYAt(loc) + 1);
        player.teleport(loc);
        player.sendMessage(ChatColor.GREEN + "Teleported to the top.");
    }

    private void handleTimeCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.time")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /time <day|night|dusk|dawn>");
            return;
        }

        long time;
        switch (args[0].toLowerCase()) {
            case "day":
                time = 1000;
                break;
            case "night":
                time = 14000;
                break;
            case "dusk":
                time = 13000;
                break;
            case "dawn":
                time = 23000;
                break;
            default:
                player.sendMessage(ChatColor.RED + "Invalid time. Use day, night, dusk, or dawn.");
                return;
        }
        player.getWorld().setTime(time);
        player.sendMessage(ChatColor.GREEN + "Time set to " + args[0] + ".");
    }

    private void handleKickCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.kick")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /kick <player> [reason]");
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            player.sendMessage(ChatColor.RED + "Player not found or is offline.");
            return;
        }

        String reason = "You have been kicked by a server administrator.";
        if (args.length > 1) {
            reason = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        }

        target.kickPlayer(ChatColor.RED + "You have been kicked.\n" + ChatColor.YELLOW + "Reason: " + ChatColor.WHITE + reason);
        player.sendMessage(ChatColor.GREEN + "Player " + target.getName() + " has been kicked.");
    }

    private void handleSetWarpCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.setwarp")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /setwarp <name>");
            return;
        }

        String warpName = args[0];
        dataConfig.set("warps." + warpName, player.getLocation());
        saveData();
        player.sendMessage(ChatColor.GREEN + "Warp '" + warpName + "' has been set.");
    }

    private void handleWarpCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.warp")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }

        Set<String> warps = dataConfig.getConfigurationSection("warps") != null ? dataConfig.getConfigurationSection("warps").getKeys(false) : null;

        if (warps == null || warps.isEmpty()) {
            player.sendMessage(ChatColor.RED + "There are no warps set on this server.");
            return;
        }

        String warpName;
        if (args.length == 0) {
            player.sendMessage(ChatColor.YELLOW + "Available warps. Please click on one to go there:");
            for (String name : warps) {
                TextComponent warpLink = new TextComponent(ChatColor.AQUA + " - " + name);
                warpLink.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/warp " + name));
                player.spigot().sendMessage(warpLink);
            }
            return;
        } else {
            warpName = args[0];
            if (!warps.contains(warpName)) {
                player.sendMessage(ChatColor.RED + "Warp '" + warpName + "' not found.");
                return;
            }
        }

        Location warpLocation = (Location) dataConfig.get("warps." + warpName);
        if (warpLocation != null) {
            player.teleport(warpLocation);
            player.sendMessage(ChatColor.GREEN + "Teleported to warp '" + warpName + "'.");
        } else {
            player.sendMessage(ChatColor.RED + "Warp '" + warpName + "' not found.");
        }
    }

    private void handleInvseeCommand(Player player, String[] args) {
        if (!player.hasPermission("alltheplugins.invsee")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }
        if (args.length == 0) {
            player.sendMessage(ChatColor.RED + "Usage: /invsee <player>");
            return;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null || !target.isOnline()) {
            player.sendMessage(ChatColor.RED + "Player not found or is offline.");
            return;
        }

        player.openInventory(target.getInventory());
        player.sendMessage(ChatColor.GREEN + "Viewing " + target.getName() + "'s inventory.");
    }

    private void handleBackCommand(Player player) {
        if (!player.hasPermission("alltheplugins.back")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return;
        }

        Location lastLocation = lastLocations.get(player.getUniqueId());
        if (lastLocation != null) {
            // Set a metadata flag to prevent the teleport event from saving this location.
            player.setMetadata("isBackTeleport", new org.bukkit.metadata.FixedMetadataValue(this, true));
            player.teleport(lastLocation);
            player.sendMessage(ChatColor.GREEN + "Teleported back to your previous location.");
        } else {
            player.sendMessage(ChatColor.RED + "No previous location found.");
        }
    }

    public PartyManager getPartyManager() {
        return partyManager;
    }
}
