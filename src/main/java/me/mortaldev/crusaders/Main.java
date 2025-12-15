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

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import me.mortaldev.config2.ConfigManager;
import me.mortaldev.config2.ConfigRegistry;
import me.mortaldev.crudapi.handlers.Jackson;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.commands.*;
import me.mortaldev.crusaders.commands.admin.*;
import me.mortaldev.crusaders.commands.message.MessageCommand;
import me.mortaldev.crusaders.commands.message.ReplyCommand;
import me.mortaldev.crusaders.commands.SkinsCommand;
import me.mortaldev.crusaders.commands.DummyCommand;
import me.mortaldev.crusaders.configs.*;
import me.mortaldev.crusaders.configs.components.*;
import me.mortaldev.crusaders.listeners.*;
import me.mortaldev.crusaders.listeners.protections.GlobalListener;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Trait;
import me.mortaldev.crusaders.modules.classes.trait.TraitRegistry;
import me.mortaldev.crusaders.modules.holos.HologramListener;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.modules.dummy.DummyEntityManager;
import me.mortaldev.crusaders.modules.holos.Hologram;
import me.mortaldev.crusaders.modules.holos.HologramManager;
import me.mortaldev.crusaders.modules.match.MatchListener;
import me.mortaldev.crusaders.modules.match.ctf.CTFListener;
import me.mortaldev.crusaders.modules.profile.ProfileCRUD;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.modules.spectator.SpectatorListener;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.modules.ultimates.UltimateManager;
import me.mortaldev.crusaders.serializers.*;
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
import org.slf4j.LoggerFactory;

public final class Main extends JavaPlugin {
  private CRUDRegistry crudRegistry;
  private Jackson jackson;
  private GUIManager guiManager;
  private SpawnManager spawnManager;
  private ProfileCRUD profileCRUD;
  private MainDataCRUD mainDataCRUD;
  private ProfileManager profileManager;
  private LobbyManager lobbyManager;
  private PaperCommandManager commandManager;

  static {
    LoggerFactory.getLogger(Main.class);
    // Main Stuff
    ConfigRegistry.register(AbilitiesConfigSchema.class);
    ConfigRegistry.register(PassivesConfigSchema.class);
    ConfigRegistry.register(UltimatesConfigSchema.class);
    ConfigRegistry.register(CTFConfigSchema.class);
    ConfigRegistry.register(MainConfigSchema.class);
    ConfigRegistry.register(PhaseConfigSchema.class);
    ConfigRegistry.register(SidebarConfigSchema.class);

    // Components
    ConfigRegistry.register(BuildingComponentConfigSchema.class);
    ConfigRegistry.register(CapturePointComponentConfigSchema.class);
    ConfigRegistry.register(FlagComponentConfigSchema.class);
    ConfigRegistry.register(ScoringComponentConfigSchema.class);
    ConfigRegistry.register(SpawnComponentConfigSchema.class);
    ConfigRegistry.register(TeamComponentConfigSchema.class);
    ConfigRegistry.register(UltimateComponentSchema.class);
  }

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
  private static final Logger logger = Logger.getLogger(LABEL);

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

  public static void info(String str) {
    log(str);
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
    ConfigManager.init(this);
    ConfigManager.getInstance().loadAll();

    // Managers (Loading data)

    //  - YAML BASED
    //    ShopManager.getInstance().loadShops();

    registerManagers();

    //  - CRUD BASED
    registerCrudManagers();

    // GUI Manager
    guiManager = GUIManager.getInstance();

    // Events
    registerBukkitEventListeners();

    // Register trait event listeners (registry was initialized earlier)
    registerTraitListeners();

    spawnManager.init();
    UltimateManager.getInstance().init();
    HologramManager.getInstance().respawnPersistent();

    // Start world time and weather controller
    startWorldController();

    // COMMANDS

    registerCommandCompletions();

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

    registerCommands();

    getLogger().info(LABEL + " Enabled");
  }

  @Override
  public void onDisable() {
    getLogger().info(LABEL + " Disabled");
    lobbyManager.closeAllLobbies();
    // Despawn holograms but don't remove from manager (preserves persistent files)
    HologramManager.getInstance().despawnAll(false);
    // Despawn all dummy entities
    DummyEntityManager.getInstance().despawnAll();
  }

  private void registerCommandCompletions() {
    CommandCompletions<BukkitCommandCompletionContext> completions =
        commandManager.getCommandCompletions();
    completions.registerCompletion(
        "configs", c -> ConfigManager.getInstance().getConfigNames().stream().toList());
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
  }

  private void registerManagers(){
    profileCRUD = new ProfileCRUD(getDataFolder() + "/profiles/", jackson);
    profileManager = new ProfileManager(profileCRUD, crudRegistry);
    spawnManager = new SpawnManager(profileManager);
    lobbyManager = new LobbyManager(spawnManager);
  }

  private void registerCrudManagers() {
    jackson = new Jackson();
    crudRegistry = new CRUDRegistry();
//    CRUDRegistry.setGlobalInstance(crudRegistry);
    registerDataHandlers();
    mainDataCRUD = new MainDataCRUD(jackson);
//    crudRegistry.scanAndRegister(this.getClass().getClassLoader(), "me.mortaldev.crusaders");
    TraitRegistry.init();
    crudRegistry.initialize();
    TemplateManager.getInstance().preloadTemplates();
  }

  private void registerDataHandlers() {
    crudRegistry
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
  }

  private void registerCommands() {
    commandManager = new PaperCommandManager(this);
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
    commandManager.registerCommand(new WorldTeleportCommand());
  }

  private void registerBukkitEventListeners() {
    getServer().getPluginManager().registerEvents(new GUIListener(guiManager), this);
    getServer().getPluginManager().registerEvents(new ItemsAdderListener(), this);
    getServer().getPluginManager().registerEvents(new TemplatePointPrompt(), this);
    getServer().getPluginManager().registerEvents(new PerWorldController(this), this);
    getServer().getPluginManager().registerEvents(new LobbyListener(), this);
    getServer().getPluginManager().registerEvents(new ChatPromptListener(), this);
    getServer().getPluginManager().registerEvents(spawnManager, this);
    getServer().getPluginManager().registerEvents(new GlobalListener(), this);
    getServer().getPluginManager().registerEvents(new MatchListener(), this);
    getServer().getPluginManager().registerEvents(new CTFListener(), this);
    getServer()
        .getPluginManager()
        .registerEvents(new SpectatorListener(), this);
    getServer().getPluginManager().registerEvents(new ButtonManager.GlobalButtonListener(), this);
    getServer().getPluginManager().registerEvents(new HologramListener(), this);
    getServer().getPluginManager().registerEvents(new AttributeListener(), this);
    getServer().getPluginManager().registerEvents(new DummyEntityListener(), this);
  }

  /**
   * Registers all trait instances that implement the {@link Listen} interface as event listeners.
   * Traits are obtained from the TraitRegistry which was initialized earlier.
   */
  private void registerTraitListeners() {
    log("Registering trait listeners...");
    int count = 0;

    // List of all trait types that need event listeners
    String[] listenerTypes = {
      "pyres_bow",
      "medkit",
      "keraunos",
      "wraith_water",
      "bomb",
      "garrison",
      "cobweb", // Abilities
      "soul_quiver",
      "unbroken",
      "scavenge",
      "silk_strider" // Passives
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
