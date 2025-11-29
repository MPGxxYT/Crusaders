package me.mortaldev.crusaders;

import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.CommandCompletions;
import co.aikar.commands.PaperCommandManager;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.EnumWrappers;
import com.google.common.collect.Lists;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import me.mortaldev.AbstractConfig;
import me.mortaldev.YAML;
import me.mortaldev.config2.ConfigManager;
import me.mortaldev.config2.ConfigRegistry;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.commands.*;
import me.mortaldev.crusaders.commands.admin.BroadcastCommand;
import me.mortaldev.crusaders.commands.admin.CustomEnchantCommand;
import me.mortaldev.crusaders.commands.admin.HoloCommand;
import me.mortaldev.crusaders.commands.admin.TagCheckCommand;
import me.mortaldev.crusaders.commands.admin.TestCommand;
import me.mortaldev.crusaders.commands.message.MessageCommand;
import me.mortaldev.crusaders.commands.message.ReplyCommand;
import me.mortaldev.crusaders.commands.SkinsCommand;
import me.mortaldev.crusaders.commands.DummyCommand;
import me.mortaldev.crusaders.configs.*;
import me.mortaldev.crusaders.configs.components.*;
import me.mortaldev.crusaders.listeners.AttributeListener;
import me.mortaldev.crusaders.listeners.ChatPromptListener;
import me.mortaldev.crusaders.listeners.DummyEntityListener;
import me.mortaldev.crusaders.listeners.ItemsAdderListener;
import me.mortaldev.crusaders.listeners.LobbyListener;
import me.mortaldev.crusaders.listeners.PerWorldController;
import me.mortaldev.crusaders.listeners.TemplatePointPrompt;
import me.mortaldev.crusaders.listeners.protections.GlobalListener;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Trait;
import me.mortaldev.crusaders.modules.classes.trait.TraitRegistry;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.modules.dummy.DummyEntityManager;
import me.mortaldev.crusaders.modules.holos.Hologram;
import me.mortaldev.crusaders.modules.holos.HologramListener;
import me.mortaldev.crusaders.modules.holos.HologramManager;
import me.mortaldev.crusaders.modules.match.MatchListener;
import me.mortaldev.crusaders.modules.match.ctf.CTFListener;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.modules.ultimates.UltimateManager;
import me.mortaldev.crusaders.serializers.*;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIListener;
import me.mortaldev.menuapi.GUIManager;
import net.kyori.adventure.key.Key;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.intellij.lang.annotations.Subst;
import org.jetbrains.annotations.NotNull;

public final class Main extends JavaPlugin {

  static {
    ConfigRegistry.register(AbilitiesConfigSchema.class);
    ConfigRegistry.register(CTFConfigSchema.class);
  }

  public static final HashSet<AbstractConfig> CONFIGS_TO_LOAD =
      new HashSet<>() {
        {
          add(SidebarConfig.getInstance());
          add(MainConfig.getInstance());
          add(CTFConfig.getInstance());
          add(BuildingComponentConfig.getInstance());
          add(CapturePointComponentConfig.getInstance());
          add(FlagComponentConfig.getInstance());
          add(ScoringComponentConfig.getInstance());
          add(SpawnComponentConfig.getInstance());
          add(TeamComponentConfig.getInstance());
          add(UltimateComponentConfig.getInstance());
          add(PhaseConfig.getInstance());
          add(UltimateConfig.getInstance());
        }
      };
  private static final String LABEL = "Crusaders";
  private static final HashSet<String> dependencies =
      new HashSet<>() {
        {
          add("ItemsAdder");
          add("ProtocolLib");
        }
      };
  private static boolean debug = false;
  private static Main instance;
  private static Logger logger = Logger.getLogger(LABEL);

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
    logger.info(message);
  }

  public static void warn(String message) {
    logger.warning(message);
  }

  public static void severe(String message) {
    logger.severe(message);
  }

  public @NotNull Logger getLogger() {
    return logger;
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
    loadConfigs();
    ConfigManager.init(this);
    ConfigManager.getInstance().loadAll();

    // Managers (Loading data)

    //  - YAML BASED
    //    ShopManager.getInstance().loadShops();

    //  - CRUD BASED
    CRUDRegistry registry = CRUDRegistry.getInstance();
    registry
        .getGlobalAdapters()
        .addDeserializer(ItemStack.class, new ItemStackDeserializer())
        .addSerializer(ItemStack.class, new ItemStackSerializer())
        .addKeyDeserializer(ItemStack.class, new ItemStackKeyDeserializer())
        .addKeySerializer(ItemStack.class, new ItemStackKeySerializer())
        .addDeserializer(Location.class, new LocationDeserializer())
        .addSerializer(Location.class, new LocationSerializer())
        .addSerializer(World.class, new WorldSerializer())
        .addDeserializer(World.class, new WorldDeserializer())
        .addDeserializer(ConfiguredTrait.class, new ConfiguredTraitDeserializer())
        .addSerializer(ConfiguredTrait.class, new ConfiguredTraitSerializer());
    registry.scanAndRegister(this.getClass().getClassLoader(), "me.mortaldev.crusaders");

    // Initialize trait registry BEFORE loading classes (which need the registry)
    TraitRegistry.init();

    CRUDRegistry.getInstance().initialize();
    TemplateManager.getInstance().preloadTemplates();

    // GUI Manager
    GUIListener guiListener = new GUIListener(GUIManager.getInstance()); // MenuAPI
    Bukkit.getPluginManager().registerEvents(guiListener, this);

    // Events

    getServer().getPluginManager().registerEvents(new ItemsAdderListener(), this);
    getServer().getPluginManager().registerEvents(new TemplatePointPrompt(), this);
    getServer().getPluginManager().registerEvents(new PerWorldController(this), this);
    getServer().getPluginManager().registerEvents(new LobbyListener(), this);
    getServer().getPluginManager().registerEvents(new ChatPromptListener(), this);
    getServer().getPluginManager().registerEvents(SpawnManager.getInstance(), this);
    getServer().getPluginManager().registerEvents(new GlobalListener(), this);
    getServer().getPluginManager().registerEvents(new MatchListener(), this);
    getServer().getPluginManager().registerEvents(new CTFListener(), this);
    getServer()
        .getPluginManager()
        .registerEvents(new me.mortaldev.crusaders.modules.spectator.SpectatorListener(), this);
    getServer().getPluginManager().registerEvents(new ButtonManager.GlobalButtonListener(), this);
    getServer().getPluginManager().registerEvents(new HologramListener(), this);
    getServer().getPluginManager().registerEvents(new AttributeListener(), this);
    getServer().getPluginManager().registerEvents(new DummyEntityListener(), this);

    // Register trait event listeners (registry was initialized earlier)
    registerListeners();

    SpawnManager.getInstance().init();
    LobbyManager.getInstance().init();
    UltimateManager.getInstance().init();
    HologramManager.getInstance().respawnPersistent();

    // Start world time and weather controller
    startWorldController();

    // COMMANDS
    CommandCompletions<BukkitCommandCompletionContext> completions =
        commandManager.getCommandCompletions();
    completions.registerCompletion(
        "maps",
        c ->
            MapManager.getInstance().getSet().stream()
                .map(Map::getId)
                .collect(Collectors.toList()));
    completions.registerCompletion(
        "templates",
        c ->
            TemplateManager.getInstance().getSet().stream()
                .map(Template::getId)
                .collect(Collectors.toList()));
    completions.registerCompletion(
        "classes",
        c ->
            ClassesManager.getInstance().getSet().stream()
                .map(Classes::getId)
                .collect(Collectors.toList()));
    completions.registerCompletion(
        "allPlayers", c -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
    completions.registerCompletion(
        "holograms",
        c ->
            HologramManager.getInstance().getAllActive().stream()
                .map(Hologram::getId)
                .collect(Collectors.toList()));
    completions.registerCompletion(
        "billboards", c -> Arrays.asList("FIXED", "VERTICAL", "HORIZONTAL", "CENTER"));
    completions.registerCompletion(
        "hologramTypes", c -> Arrays.asList("text", "image", "button", "buttonimage", "row"));
    completions.registerCompletion(
        "enchantment",
        c ->
            RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT)
                .keyStream()
                .map(NamespacedKey::value)
                .toList());
    completions.registerCompletion(
        "dummies", c -> DummyEntityManager.getInstance().getAllIds().stream().toList());

    commandManager
        .getCommandContexts()
        .registerContext(
            Enchantment.class,
            (context) -> {
              @Subst("sharpness")
              String string = context.popFirstArg().toLowerCase();
              if (string.isBlank()) {
                return null;
              }
              try {
                Registry<@NotNull Enchantment> enchantmentRegistry =
                    RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
                return enchantmentRegistry.get(Key.key(string));
              } catch (Exception ignored) {
              }
              return null;
            });

    commandManager.registerCommand(new CrusaderCommand());
    commandManager.registerCommand(new PlayCommand());
    commandManager.registerCommand(new SpawnCommand());
    commandManager.registerCommand(new TagCheckCommand());
    commandManager.registerCommand(new TestCommand());
    commandManager.registerCommand(new MessageCommand());
    commandManager.registerCommand(new ReplyCommand());
    commandManager.registerCommand(new BroadcastCommand());
    commandManager.registerCommand(new RejoinCommand());
    commandManager.registerCommand(new CustomEnchantCommand());
    commandManager.registerCommand(new SpectateCommand());
    commandManager.registerCommand(new HoloCommand());
    commandManager.registerCommand(new StatsCommand());
    commandManager.registerCommand(new SkinsCommand());
    commandManager.registerCommand(new DummyCommand());

    getLogger().info(LABEL + " Enabled");
  }

  private void loadConfigs() {
    CONFIGS_TO_LOAD.forEach(AbstractConfig::load);
  }

  @Override
  public void onDisable() {
    getLogger().info(LABEL + " Disabled");
    LobbyManager.getInstance().closeAllLobbies();
    // Despawn holograms but don't remove from manager (preserves persistent files)
    HologramManager.getInstance().despawnAll(false);
    // Despawn all dummy entities
    DummyEntityManager.getInstance().despawnAll();
  }

  /**
   * Registers all trait instances that implement the {@link Listen} interface as event listeners.
   * Traits are obtained from the TraitRegistry which was initialized earlier.
   */
  private void registerListeners() {
    log("Registering trait listeners...");
    int count = 0;

    // List of all trait types that need event listeners
    String[] listenerTypes = {
      "pyres_bow",
      "medkit",
      "keraunos",
      "wraith_water",
      "garrison", // Abilities
      "soul_quiver",
      "unbroken",
      "scavenge" // Passives
    };

    for (String type : listenerTypes) {
      try {
        Trait trait = TraitRegistry.get(type);
        if (trait instanceof Listen) {
          getServer().getPluginManager().registerEvents((Listener) trait, this);
          log(" -> Registered listener: " + trait.getClass().getSimpleName());
          count++;
        }
      } catch (Exception e) {
        warn("Failed to register listener for trait: " + type);
        getLogger().severe(e.getMessage());
      }
    }

    log("Successfully registered " + count + " trait listeners.");
  }

  private void startWorldController() {
    // Keep all worlds at day time and clear weather
    // Run every 100 ticks (5 seconds)
    Bukkit.getScheduler()
        .runTaskTimer(
            this,
            () -> {
              for (World world : Bukkit.getWorlds()) {
                // Set time to day (1000 = early morning, 6000 = noon)
                if (world.getTime() < 0 || world.getTime() > 12000) {
                  world.setTime(1000);
                }
              }
            },
            0L,
            100L);
  }
}
