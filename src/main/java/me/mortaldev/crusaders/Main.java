package me.mortaldev.crusaders;

import co.aikar.commands.BukkitCommandCompletionContext;
import co.aikar.commands.CommandCompletions;
import co.aikar.commands.PaperCommandManager;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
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
import me.mortaldev.crusaders.initalization.TraitListeners;
import me.mortaldev.crusaders.listeners.*;
import me.mortaldev.crusaders.listeners.protections.GlobalListener;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesCRUD;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.modules.classes.trait.TraitRegistry;
import me.mortaldev.crusaders.modules.experience.ExperienceController;
import me.mortaldev.crusaders.modules.gear.GearBuilder;
import me.mortaldev.crusaders.modules.holos.HologramCRUD;
import me.mortaldev.crusaders.modules.holos.HologramListener;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.maps.Map;
import me.mortaldev.crusaders.modules.maps.MapCRUD;
import me.mortaldev.crusaders.modules.maps.MapManager;
import me.mortaldev.crusaders.modules.dummy.DummyEntityManager;
import me.mortaldev.crusaders.modules.holos.Hologram;
import me.mortaldev.crusaders.modules.holos.HologramManager;
import me.mortaldev.crusaders.modules.match.MatchListener;
import me.mortaldev.crusaders.modules.match.ctf.CTFListener;
import me.mortaldev.crusaders.modules.messenger.MessageManager;
import me.mortaldev.crusaders.modules.profile.ProfileCRUD;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.rejoin.RejoinManager;
import me.mortaldev.crusaders.modules.sidebar.SidebarManager;
import me.mortaldev.crusaders.modules.skins.SkinCRUD;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.modules.skins.SkinSetCRUD;
import me.mortaldev.crusaders.modules.skins.SkinSetRegistry;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import me.mortaldev.crusaders.modules.spectator.PlayerCameraController;
import me.mortaldev.crusaders.modules.spectator.SpectatorListener;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateCRUD;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.modules.ultimates.UltimateManager;
import me.mortaldev.crusaders.serializers.*;
import me.mortaldev.menuapi.GUIListener;
import me.mortaldev.menuapi.GUIManager;
import net.kyori.adventure.key.Key;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.intellij.lang.annotations.Subst;
import org.jetbrains.annotations.NotNull;

public final class Main extends JavaPlugin {

  // ========== CRUD ==========
  private CRUDRegistry crudRegistry;
  private Jackson jackson;
  private ProfileCRUD profileCRUD;
  private MainDataCRUD mainDataCRUD;
  private ProfileManager profileManager;
  private PaperCommandManager commandManager;
  private TemplateManager templateManager;
  private TemplateCRUD templateCRUD;
  private SkinCRUD skinCRUD;
  private SkinRegistry skinRegistry;
  private SkinSetCRUD skinSetCRUD;
  private SkinSetRegistry skinSetRegistry;
  private MapCRUD mapCRUD;
  private MapManager mapManager;
  private HologramCRUD hologramCRUD;
  private HologramManager hologramManager;
  private ClassesCRUD classesCRUD;
  private ClassesManager classesManager;

  // ========== GENERAL MANAGERS ==========
  private LobbyManager lobbyManager;
  private GUIManager guiManager;
  private SpawnManager spawnManager;
  private SidebarManager sidebarManager;
  private RejoinManager rejoinManager;
  private MessageManager messageManager;
  private ProtocolManager protocolManager;
  private DummyEntityManager dummyEntityManager;
  private PlayerCameraController cameraController;
  private SpectatorManager spectatorManager;

  // ========== Services ==========
  private ExperienceController experienceController;
  private GearBuilder gearBuilder;
  private PluginServices pluginServices;

  private static final float SOUND_PITCH_ACCEPT = 0.707107f; // F below middle C
  private static final float SOUND_PITCH_DENY = 0.890899f; // A below middle C
  private static final float SOUND_PITCH_NOTICE = 1.059463f; // C# above middle C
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
    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.890899f);
  }

  public static void playAcceptSound(Player player) {
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            instance,
            () ->
                player.playSound(
                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, SOUND_PITCH_ACCEPT),
            1);
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            instance,
            () ->
                player.playSound(
                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, SOUND_PITCH_DENY),
            3);
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            instance,
            () ->
                player.playSound(
                    player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.5f, SOUND_PITCH_NOTICE),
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

  public PluginServices getServices() {
    return pluginServices;
  }

  private final List<BukkitTask> taskTracker = new ArrayList<>();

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
    pluginServices = new PluginServices();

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

    // CONFIGS [these stay singletons]
    registerConfigs();
    ConfigManager.init(this);
    ConfigManager.getInstance().loadAll();

    // Initialize all services in dependency order
    instantiateServices();

    // Events
    registerBukkitEventListeners();

    initializeManagers();

    // Register trait event listeners after registry is initialized
    TraitListeners.register(this, logger);

    // Start world time and weather controller
    startWorldController();

    // COMMANDS

    registerCommandCompletions();
    registerCommandContexts();
    registerCommands();

    getLogger().info(LABEL + " Enabled");
  }

  @Override
  public void onDisable() {
    getLogger().info(LABEL + " Disabled");
    taskTracker.forEach(BukkitTask::cancel);
    lobbyManager.closeAllLobbies();
    // Despawn holograms but don't remove from manager (preserves persistent files)
    hologramManager.despawnAll(false);
    // Despawn all dummy entities
    dummyEntityManager.despawnAll();
  }

  private void registerConfigs() {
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

  /**
   * Initialization is split into phases to ensure dependencies are available when needed.
   * <p>
   * Phase 1: Core infrastructure (Jackson, CRUDRegistry, ProtocolManager)
   * Phase 2: CRUD objects (no service dependencies)
   * Phase 3: Managers that wrap CRUD objects
   * Phase 4: Services needed during CRUD loading (GearBuilder, TraitRegistry)
   * Phase 5: CRUD initialization (loads data, triggers DefaultClassesHolder)
   * Phase 6: Runtime managers (LobbyManager, SpectatorManager, etc.)
   * Phase 7: Post-load initialization (preload templates, respawn holograms)
   */
  private void instantiateServices() {
    // ========== PHASE 1: Core Infrastructure ==========
    jackson = new Jackson();
    crudRegistry = new CRUDRegistry();
    protocolManager = ProtocolLibrary.getProtocolManager();
    registerAdapters();

    // ========== PHASE 2: CRUD Objects ==========
    templateCRUD = new TemplateCRUD(jackson, crudRegistry, getDataFolder() + "/templates/");
    mainDataCRUD = new MainDataCRUD(getDataFolder() + "/data/", jackson, crudRegistry);
    skinCRUD = new SkinCRUD(jackson, crudRegistry, getDataFolder() + "/skins/");
    skinSetCRUD = new SkinSetCRUD(jackson, crudRegistry, getDataFolder() + "/skinsets/");
    profileCRUD = new ProfileCRUD(jackson, crudRegistry, getDataFolder() + "/profiles/");
    mapCRUD = new MapCRUD(jackson, crudRegistry, getDataFolder() + "/maps/");
    hologramCRUD = new HologramCRUD(jackson, crudRegistry, getDataFolder() + "/holograms/");
    classesCRUD = new ClassesCRUD(jackson, crudRegistry, getDataFolder() + "/classes/");

    // ========== PHASE 3: Managers (wrap CRUD, register with CRUDRegistry) ==========
    templateManager = new TemplateManager(templateCRUD, crudRegistry, logger);
    skinRegistry = new SkinRegistry(skinCRUD, crudRegistry, logger);
    skinSetRegistry = new SkinSetRegistry(skinSetCRUD, crudRegistry, logger);
    profileManager = new ProfileManager(profileCRUD, crudRegistry, logger);
    mapManager = new MapManager(mapCRUD, crudRegistry, logger);
    hologramManager = new HologramManager(hologramCRUD, crudRegistry, logger, protocolManager);
    classesManager = new ClassesManager(classesCRUD, crudRegistry, logger);

    // ========== PHASE 4: Services needed during CRUD loading ==========
    // GearBuilder is needed by DefaultClassesHolder.generateGearSlot()
    gearBuilder = new GearBuilder(skinSetRegistry, skinRegistry);

    // TraitRegistry must init before ClassesManager loads (classes reference traits)
    TraitRegistry.init();

    // Register services that may be accessed during CRUD loading
    pluginServices.register(MainDataCRUD.class, mainDataCRUD);
    pluginServices.register(MapManager.class, mapManager);
    pluginServices.register(HologramManager.class, hologramManager);
    pluginServices.register(TemplateManager.class, templateManager);
    pluginServices.register(ClassesManager.class, classesManager);
    pluginServices.register(ProfileManager.class, profileManager);
    pluginServices.register(SkinSetRegistry.class, skinSetRegistry);
    pluginServices.register(SkinRegistry.class, skinRegistry);
    pluginServices.register(GearBuilder.class, gearBuilder);

    // ========== PHASE 5: CRUD Initialization (loads all data) ==========
    // This triggers ClassesManager.load() -> DefaultClassesHolder.getInstance()
    crudRegistry.initialize();

    // ========== PHASE 6: Runtime Managers ==========
    // These depend on CRUD data being loaded and are used at runtime by traits/matches
    guiManager = GUIManager.getInstance();
    commandManager = new PaperCommandManager(this);
    dummyEntityManager = new DummyEntityManager();
    sidebarManager = new SidebarManager();
    // Registering early for SpawnManager SidebarGroups
    pluginServices.register(SidebarManager.class, sidebarManager);
    rejoinManager = new RejoinManager();
    messageManager = new MessageManager();
    spawnManager = new SpawnManager(profileManager, mainDataCRUD);
    cameraController = new PlayerCameraController();
    lobbyManager = new LobbyManager(spawnManager, profileManager, rejoinManager, mapManager);
    spectatorManager = new SpectatorManager(cameraController, lobbyManager);
    experienceController = new ExperienceController(profileManager);

    // Register runtime services (used by traits at runtime, NOT during loading)
    pluginServices.register(LobbyManager.class, lobbyManager);
    pluginServices.register(SpectatorManager.class, spectatorManager);
  }

  /** Phase 7: Post-load initialization */
  private void initializeManagers() {
    UltimateManager.getInstance().init();
    spawnManager.init();
    hologramManager.respawnPersistent();
    templateManager.preloadTemplates();
  }

  private void registerAdapters() {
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
    commandManager.registerCommand(
        new CrusaderCommand(lobbyManager, mapManager, classesManager, templateManager));
    commandManager.registerCommand(new PlayCommand(lobbyManager));
    commandManager.registerCommand(new SpawnCommand(lobbyManager, spawnManager, mainDataCRUD));
    commandManager.registerCommand(new AdminCommand(lobbyManager));
    commandManager.registerCommand(new MessageCommand(messageManager));
    commandManager.registerCommand(new ReplyCommand(messageManager));
    commandManager.registerCommand(new BroadcastCommand());
    commandManager.registerCommand(new RejoinCommand(lobbyManager, rejoinManager));
    commandManager.registerCommand(new CustomEnchantCommand());
    commandManager.registerCommand(new SpectateCommand(lobbyManager, spectatorManager));
    commandManager.registerCommand(new HoloCommand(hologramManager));
    commandManager.registerCommand(new StatsCommand(profileManager, classesManager));
    commandManager.registerCommand(new SkinsCommand(skinRegistry, profileManager));
    commandManager.registerCommand(new DummyCommand(dummyEntityManager));
    commandManager.registerCommand(new WorldTeleportCommand());
  }

  private void registerBukkitEventListeners() {
    getServer().getPluginManager().registerEvents(new GUIListener(guiManager), this);
    getServer().getPluginManager().registerEvents(new ItemsAdderListener(), this);
    getServer().getPluginManager().registerEvents(new TemplatePointPrompt(), this);
    getServer()
        .getPluginManager()
        .registerEvents(new PerWorldController(this, mainDataCRUD, experienceController), this);
    getServer()
        .getPluginManager()
        .registerEvents(new LobbyListener(lobbyManager, rejoinManager, spectatorManager), this);
    getServer().getPluginManager().registerEvents(new ChatPromptListener(), this);
    getServer().getPluginManager().registerEvents(spawnManager, this);
    getServer().getPluginManager().registerEvents(new GlobalListener(lobbyManager), this);
    getServer().getPluginManager().registerEvents(new MatchListener(lobbyManager), this);
    getServer()
        .getPluginManager()
        .registerEvents(new CTFListener(spectatorManager, lobbyManager), this);
    getServer().getPluginManager().registerEvents(new SpectatorListener(spectatorManager), this);
    getServer().getPluginManager().registerEvents(new ButtonManager.GlobalButtonListener(), this);
    getServer().getPluginManager().registerEvents(new HologramListener(hologramManager), this);
    getServer().getPluginManager().registerEvents(new AttributeListener(), this);
    getServer()
        .getPluginManager()
        .registerEvents(new DummyEntityListener(dummyEntityManager), this);
  }

  private void registerCommandContexts() {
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
  }

  private void registerCommandCompletions() {
    CommandCompletions<BukkitCommandCompletionContext> completions =
        commandManager.getCommandCompletions();
    completions.registerCompletion(
        "configs", c -> ConfigManager.getInstance().getConfigNames().stream().toList());
    completions.registerCompletion(
        "maps", c -> mapManager.getSet().stream().map(Map::getId).collect(Collectors.toList()));
    completions.registerCompletion(
        "templates",
        c -> templateManager.getSet().stream().map(Template::getId).collect(Collectors.toList()));
    completions.registerCompletion(
        "classes",
        c -> classesManager.getSet().stream().map(Classes::getId).collect(Collectors.toList()));
    completions.registerCompletion(
        "allPlayers", c -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
    completions.registerCompletion(
        "holograms",
        c ->
            hologramManager.getAllActive().stream()
                .map(Hologram::getId)
                .collect(Collectors.toList()));
    completions.registerCompletion(
        "dummies", c -> dummyEntityManager.getAllIds().stream().toList());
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
  }

  private void startWorldController() {
    BukkitTask worldTask =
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
    taskTracker.add(worldTask);
  }
}
