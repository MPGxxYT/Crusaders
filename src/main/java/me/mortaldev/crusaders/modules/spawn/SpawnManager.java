package me.mortaldev.crusaders.modules.spawn;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.SidebarWrapper;
import me.mortaldev.crusaders.menus.PlayMenu;
import me.mortaldev.crusaders.modules.buttons.Button;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.main.MainData;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class SpawnManager implements ISidebarContext, Listener {
  private static final int SLING_MAX_CHARGE_TICKS = 60; // 3 seconds at 20 ticks/second
  private static final long SLING_COOLDOWN_MS = 1000; // 1 second cooldown

  private final ButtonManager buttonManager = new ButtonManager("spawn");
  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private final Map<UUID, SlingChargeData> chargingPlayers = new ConcurrentHashMap<>();
  private final Map<UUID, Long> slingCooldowns = new ConcurrentHashMap<>();
  private final ProtocolManager protocolManager = ProtocolLibrary.getProtocolManager();

  // DI Managers
  public final ProfileManager profileManager;
  private final MainDataCRUD mainDataCRUD;

  private static class SlingChargeData {
    BukkitTask task;
    int chargeTicks = 0;
    long lastRightClickTime = System.currentTimeMillis();

    SlingChargeData(BukkitTask task) {
      this.task = task;
    }
  }

  public SpawnManager(ProfileManager profileManager, MainDataCRUD mainDataCRUD) {
    this.profileManager = profileManager;
    this.mainDataCRUD = mainDataCRUD;
  }

  public void init() {
    // Register packet listener to detect right-click holding
    registerRightClickListener();

    Button playButton =
        new Button("play_game")
            .creator(
                player1 ->
                    ItemStackHelper.builder(Material.ENDER_PEARL)
                        .name("&6&lPlay Crusaders")
                        .addLore("&7( click to play )")
                        .build())
            .consumer(event -> GUIManager.getInstance().openGUI(new PlayMenu(), event.getPlayer()));

    Button classSelector =
        new Button("class_selector")
            .creator(
                player ->
                    ItemStackHelper.builder(Material.NETHER_STAR)
                        .name("&9&lClasses")
                        .addLore("&7Select your class.")
                        .build())
            .consumer(
                event ->
                    GUIManager.getInstance()
                        .openGUI(
                            new me.mortaldev.crusaders.menus.classes.ClassSelectionMenu(),
                            event.getPlayer()));

    Button ultimateSelector =
        new Button("ultimate_selector")
            .creator(
                player ->
                    ItemStackHelper.builder(Material.DIAMOND)
                        .name("&1&lUltimates")
                        .addLore("&7Select your ultimate.")
                        .addLore("&cThis cannot be changed once a game has begun!")
                        .build())
            .consumer(
                event ->
                    GUIManager.getInstance()
                        .openGUI(
                            new me.mortaldev.crusaders.menus.ultimates.UltimateSelectionMenu(),
                            event.getPlayer()));

    Button slingToy =
        new Button("sling_toy")
            .creator(
                player ->
                    ItemStackHelper.builder(Material.LEAD)
                        .name("&a&lSling Toy")
                        .addLore("&7Hold right-click to charge.")
                        .addLore("&7Release to launch!")
                        .build())
            .consumer(
                event -> {
                  event.setCancelled(true);
                });

    buttonManager.registerButton(playButton);
    buttonManager.registerButton(classSelector);
    buttonManager.registerButton(ultimateSelector);
    buttonManager.registerButton(slingToy);
  }

  public ButtonManager getButtonManager() {
    return buttonManager;
  }

  public SidebarGroup getSidebarGroup() {
    return sidebarGroup;
  }

  @EventHandler
  public void onJoin(PlayerJoinEvent event) {
    event.joinMessage(Component.empty());
    mainDataCRUD
        .get()
        .getSpawnWorld()
        .sendMessage(TextUtil.format("&e" + event.getPlayer().getName() + "&7 has entered CTF."));
    event.getPlayer().sendMessage(TextUtil.format("&fWelcome to &6&lCrusaders. &7&o(PRE-ALPHA)"));
    event.getPlayer().sendMessage(TextUtil.format("&eThis is actively being worked on. Have fun!"));
    teleportSpawn(event.getPlayer());
  }

  @EventHandler
  public void onQuit(PlayerQuitEvent event) {
    event.quitMessage(Component.empty());
    mainDataCRUD
        .get()
        .getSpawnWorld()
        .sendMessage(TextUtil.format("&e" + event.getPlayer().getName() + "&7 left CTF."));
    sidebarGroup.removePlayer(event.getPlayer());
    slingCooldowns.remove(event.getPlayer().getUniqueId());
    stopCharging(event.getPlayer(), false);
  }

  @EventHandler
  public void onWorldChange(PlayerChangedWorldEvent event) {
    if (event.getFrom() == mainDataCRUD.get().getSpawnWorld()) {
      sidebarGroup.removePlayer(event.getPlayer());
      slingCooldowns.remove(event.getPlayer().getUniqueId());
      stopCharging(event.getPlayer(), false);
    }
  }

  @EventHandler
  public void onDamage(EntityDamageEvent event) {
    if (!event.getEntityType().equals(EntityType.PLAYER)) {
      return;
    }
    Entity entity = event.getEntity();
    Location spawn = mainDataCRUD.get().getSpawn();
    if (!entity.getWorld().equals(spawn.getWorld())) {
      return;
    }
    if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
      event.setCancelled(true); // Cancel fall damage in spawn
    }
    if (entity.getY() < 0) {
      entity.teleport(spawn);
    }
    event.setCancelled(true);
  }

  public void teleportSpawn(Player player) {
    Location spawn = mainDataCRUD.get().getSpawn();
    if (spawn == null) {
      World world = Bukkit.getWorlds().getFirst();
      Main.severe("Spawn not found! Choosing random world instead.");
      if (world == null) {
        throw new NullPointerException("No bukkit worlds found!");
      }
      spawn = new Location(world, 0, 200, 0);
    }
    player.teleport(spawn);

    // Clear team names from scoreboard
    clearPlayerTeamFormatting(player);

    sidebarGroup.addPlayer(player);
    refreshSidebar();
    player.setHealth(20);
    player.setFoodLevel(20);
    player.clearActivePotionEffects();
    player.setFallDistance(0);
    giveItems(player);
  }

  private void clearPlayerTeamFormatting(Player player) {
    org.bukkit.scoreboard.Scoreboard mainScoreboard =
        org.bukkit.Bukkit.getScoreboardManager().getMainScoreboard();

    // Remove player from any scoreboard team
    org.bukkit.scoreboard.Team currentTeam = mainScoreboard.getPlayerTeam(player);
    if (currentTeam != null) {
      currentTeam.removeEntry(player.getName());
    }

    // Give player a fresh scoreboard (will be replaced by sidebar system if needed)
    player.setScoreboard(org.bukkit.Bukkit.getScoreboardManager().getNewScoreboard());
  }

  public void giveItems(Player player) {
    PlayerInventory inventory = player.getInventory();
    clearItems(player); // Use clearItems to handle untracking
    inventory.setArmorContents(new ItemStack[0]);

    String playButtonId = "play_game";
    String slingToyId = "sling_toy";
    String ultimateSelectorId = "ultimate_selector";
    String classSelectorId = "class_selector";

    ItemStack playGame = buttonManager.getIcon(playButtonId, player);
    inventory.setItem(0, playGame);
    buttonManager.trackButton(player, playButtonId);

    ItemStack slingToy = buttonManager.getIcon(slingToyId, player);
    inventory.setItem(4, slingToy);
    buttonManager.trackButton(player, slingToyId);

    ItemStack ultimateSelector = buttonManager.getIcon(ultimateSelectorId, player);
    inventory.setItem(7, ultimateSelector);
    buttonManager.trackButton(player, ultimateSelectorId);

    ItemStack classSelector = buttonManager.getIcon(classSelectorId, player);
    inventory.setItem(8, classSelector);
    buttonManager.trackButton(player, classSelectorId);
  }

  public void refreshSidebar() {
    sidebarGroup
        .getPlayerSidebars()
        .forEach((player, sidebar) -> sidebar.update(getInitialPlaceholderData(player)));
  }

  public void clearItems(Player player) {
    player.getInventory().clear();
    buttonManager.untrackButton(player);
  }

  @EventHandler
  public void onSlingUse(PlayerInteractEvent event) {
    Player player = event.getPlayer();
    if (!player.getWorld().equals(mainDataCRUD.get().getSpawnWorld())) {
      return;
    }

    ItemStack item = event.getItem();
    if (item == null || !buttonManager.isButton(item, "sling_toy")) {
      return;
    }

    event.setCancelled(true);

    // Right-click to start charging
    if (event.getAction() == Action.RIGHT_CLICK_AIR
        || event.getAction() == Action.RIGHT_CLICK_BLOCK) {

      SlingChargeData data = chargingPlayers.get(player.getUniqueId());

      // If already charging, update last right-click time
      if (data != null) {
        data.lastRightClickTime = System.currentTimeMillis();
        return;
      }

      // Check cooldown before starting new charge
      long lastUse = slingCooldowns.getOrDefault(player.getUniqueId(), 0L);
      long timeSinceLastUse = System.currentTimeMillis() - lastUse;
      if (timeSinceLastUse < SLING_COOLDOWN_MS) {
        long timeLeft = SLING_COOLDOWN_MS - timeSinceLastUse;
        player.sendActionBar(
            TextUtil.format("&cCooldown: " + String.format("%.1f", timeLeft / 1000.0) + "s"));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
        return;
      }

      // Start charging
      startCharging(player);
    }
  }

  private void startCharging(Player player) {
    UUID uuid = player.getUniqueId();

    // Apply slowness while charging
    player.addPotionEffect(
        new PotionEffect(PotionEffectType.SLOWNESS, SLING_MAX_CHARGE_TICKS + 20, 3, false, false));

    BukkitTask chargeTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            SlingChargeData data = chargingPlayers.get(uuid);
            if (data == null) {
              this.cancel();
              return;
            }

            // Check if player switched items or went offline
            ItemStack mainHand = player.getInventory().getItemInMainHand();
            if (!player.isOnline() || !buttonManager.isButton(mainHand, "sling_toy")) {
              releaseSling(player);
              return;
            }

            // Check if player released right-click (no interact event for 100ms = 2 ticks)
            long timeSinceLastClick = System.currentTimeMillis() - data.lastRightClickTime;
            if (timeSinceLastClick > 100 && data.chargeTicks > 2) {
              // Released! Launch the sling
              releaseSling(player);
              return;
            }

            // Max charge reached - auto release
            if (data.chargeTicks >= SLING_MAX_CHARGE_TICKS) {
              releaseSling(player);
              return;
            }

            // Increment charge
            data.chargeTicks++;

            // Update FOV based on charge
            float chargePercent = data.chargeTicks / (float) SLING_MAX_CHARGE_TICKS;

            // Play charging sound
            float pitch = 0.5f + (chargePercent * 0.8f);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.3f, pitch);

            // Visual feedback
            if (data.chargeTicks % 10 == 0) {
              int percentage = (int) (chargePercent * 100);
              player.sendActionBar(TextUtil.format("&eCharging: &6" + percentage + "%"));
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 1L);

    SlingChargeData data = new SlingChargeData(chargeTask);
    chargingPlayers.put(uuid, data);
  }

  @EventHandler
  public void onPlayerDropItem(PlayerDropItemEvent event) {
    Player player = event.getPlayer();
    if (chargingPlayers.containsKey(player.getUniqueId())) {
      stopCharging(player, true);
    }
  }

  @EventHandler
  public void onPlayerSwapHands(org.bukkit.event.player.PlayerSwapHandItemsEvent event) {
    Player player = event.getPlayer();
    if (chargingPlayers.containsKey(player.getUniqueId())) {
      event.setCancelled(true);
      releaseSling(player);
    }
  }

  private void releaseSling(Player player) {
    SlingChargeData data = chargingPlayers.remove(player.getUniqueId());
    if (data == null) {
      return;
    }

    // Stop the task
    data.task.cancel();

    // Remove slowness
    player.removePotionEffect(PotionEffectType.SLOWNESS);

    // Launch player
    launchPlayer(player, data.chargeTicks);
  }

  private void stopCharging(Player player, boolean playSound) {
    SlingChargeData data = chargingPlayers.remove(player.getUniqueId());
    if (data == null) {
      return;
    }

    // Stop the task
    data.task.cancel();

    // Remove slowness
    player.removePotionEffect(PotionEffectType.SLOWNESS);

    // Play cancel sound
    if (playSound) {
      player.playSound(player.getLocation(), Sound.BLOCK_CHAIN_BREAK, 1f, 1.2f);
      player.sendActionBar(TextUtil.format("&cSling cancelled!"));
    }
  }

  private void launchPlayer(Player player, int chargeTicks) {
    // Set cooldown
    slingCooldowns.put(player.getUniqueId(), System.currentTimeMillis());

    // Calculate launch power
    double chargeRatio = Math.min(1.0, chargeTicks / (double) SLING_MAX_CHARGE_TICKS);
    double power = 1.5;

    // Apply velocity
    Vector direction = player.getLocation().getDirection();
    player.setVelocity(direction.multiply(power).setY(Math.max(direction.getY() * power, 0.5)));

    // Play launch sound
    float pitch = 0.8f + (float) (chargeRatio * 0.7);
    player.playSound(player.getLocation(), Sound.ENTITY_SLIME_JUMP, 1.5f, pitch);
    player.playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_1, 1.0f, 1.2f);
  }

  private void registerRightClickListener() {
    protocolManager.addPacketListener(
        new PacketAdapter(Main.getInstance(), PacketType.Play.Client.USE_ITEM) {
          @Override
          public void onPacketReceiving(PacketEvent event) {
            Player player = event.getPlayer();
            SlingChargeData data = chargingPlayers.get(player.getUniqueId());

            if (data != null) {
              // Player is still holding right-click while charging
              ItemStack mainHand = player.getInventory().getItemInMainHand();
              if (buttonManager.isButton(mainHand, "sling_toy")) {
                data.lastRightClickTime = System.currentTimeMillis();
              }
            }
          }
        });
  }

  @Override
  public String getContextId() {
    return "spawn";
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarWrapper.SpawnSidebar.text();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarWrapper.SpawnSidebar.title();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    PlaceholderData placeholderData = new PlaceholderData();
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    placeholderData.updateData(Placeholder.PLAYER_LEVEL, String.valueOf(profile.getLevel()));
    placeholderData.updateData(Placeholder.PLAYER_COINS, String.valueOf(profile.getCoins()));
    placeholderData.updateData(Placeholder.PLAYER_CREDITS, String.valueOf(profile.getCredits()));
    return placeholderData;
  }
}
