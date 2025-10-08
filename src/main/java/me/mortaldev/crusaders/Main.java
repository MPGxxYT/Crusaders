package me.mortaldev.crusaders;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;

import co.aikar.commands.PaperCommandManager;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import me.mortaldev.YAML;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.commands.CrusaderCommand;
import me.mortaldev.menuapi.GUIListener;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {

  private static final String LABEL = "Crusaders";
  private static final HashSet<String> dependencies = new HashSet<>();
  private static boolean debug = false;
  private static Main instance;

  public static void playDenySound(Player player) {
    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 1);
  }

  public static void playAcceptSound(Player player) {
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            instance,
            () ->
                player.playSound(
                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, 0.707107f),
            1);
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            instance,
            () ->
                player.playSound(
                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, 0.890899f),
            3);
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            instance,
            () ->
                player.playSound(
                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, 1.059463f),
            5);
  }

  public static Main getInstance() {
    return instance;
  }

  public static String getLabel() {
    return LABEL;
  }

  public static boolean toggleDebug() {
    debug = !debug;
    return debug;
  }

  public static boolean isDebug() {
    return debug;
  }

  public static void debugLog(String message) {
    if (debug) {
      log(message);
    }
  }

  public static void log(String message) {
    Bukkit.getLogger().info("[" + Main.getLabel() + "] " + message);
  }

  public static void warn(String message) {
    Bukkit.getLogger().warning("[" + Main.getLabel() + "] " + message);
  }

  public static void severe(String message) {
    Bukkit.getLogger().severe("[" + Main.getLabel() + "] " + message);
  }

  // EST Based Local Date
  public static LocalDateTime getLocalDateTime() {
    return ZonedDateTime.now(ZoneId.of("America/New_York")).toLocalDateTime();
  }

  public static YAML getYAML() {
    YAML yamlInstance = YAML.getInstance();
    yamlInstance.setMain(getInstance());
    return yamlInstance;
  }

//  private static Economy economy = null;
//
//  private boolean setupEconomy() {
//    RegisteredServiceProvider<Economy> registration =
//        getServer().getServicesManager().getRegistration(Economy.class);
//    if (registration == null) {
//      return false;
//    }
//    economy = registration.getProvider();
//    return true;
//  }

//  public static Economy getEconomy() {
//    return economy;
//  }

  @Override
  public void onEnable() {
    instance = this;
    PaperCommandManager commandManager = new PaperCommandManager(this); // AikarsCommands

    // DATA FOLDER

    if (!getDataFolder().exists()) getDataFolder().mkdir();

    // DEPENDENCIES

    boolean disable = false;
    for (String plugin : dependencies) {
      if (Bukkit.getPluginManager().getPlugin(plugin) == null) {
        getLogger().warning("Could not find " + plugin + "! This plugin is required.");
        disable = true;
      }
    }
    if (disable) {
      Bukkit.getPluginManager().disablePlugin(this);
      return;
    }

//    if (Bukkit.getPluginManager().getPlugin("Vault") != null) {
//      log("Vault found! Hooking!");
//      if (!setupEconomy()) {
//        warn("No economy plugin found!");
//      } else {
//        log("Economy hooked!");
//      }
//    }

    // CONFIGS

    // Managers (Loading data)

    //  - YAML BASED
    //    ShopManager.getInstance().loadShops();

    //  - CRUD BASED
    CRUDRegistry registry = CRUDRegistry.getInstance();
    registry.scanAndRegister(this.getClass().getClassLoader(), "me.mortaldev.crusaders");
    CRUDRegistry.getInstance().initialize();

    // GUI Manager
    GUIListener guiListener = new GUIListener(GUIManager.getInstance()); // MenuAPI
    Bukkit.getPluginManager().registerEvents(guiListener, this);

    // Events

    //    getServer().getPluginManager().registerEvents(new DropPartyEvent(), this);

    // COMMANDS
    //    commandManager
    //        .getCommandCompletions()
    //        .registerCompletion(
    //            "dropparties",
    //            c ->
    //                DropPartyManager.getInstance().getSet().stream()
    //                    .map(DropParty::getId)
    //                    .collect(Collectors.toList()));

    commandManager.registerCommand(new CrusaderCommand());

    getLogger().info(LABEL + " Enabled");
  }

  @Override
  public void onDisable() {
    getLogger().info(LABEL + " Disabled");
  }
}