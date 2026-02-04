package me.mortaldev.crusaders.modules.classes.abilities;

import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.papermc.paper.datacomponent.DataComponentTypes;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.AbilitiesWrapper;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class PyresBow extends Ability implements Listen {

  private LobbyManager lobbyManager;

  private static class Singleton {
    private static final PyresBow INSTANCE = new PyresBow();
  }

  public static PyresBow getInstance() {
    return Singleton.INSTANCE;
  }

  private PyresBow() {}

  private LobbyManager getLobbyManager() {
    if (lobbyManager == null) {
      lobbyManager = Main.getInstance().getServices().lobbyManager();
    }
    return lobbyManager;
  }

  // Lobby-scoped state tracking (prevents memory leaks and reload issues)
  private static final ConcurrentHashMap<Lobby, Map<UUID, Integer>> lobbyShotCount =
      new ConcurrentHashMap<>();
  private static final ConcurrentHashMap<Lobby, Set<UUID>> lobbyActivePlayers =
      new ConcurrentHashMap<>();

  // Global arrow tracking (arrows can exist across lobbies)
  private static final Set<UUID> allArrows = ConcurrentHashMap.newKeySet();
  private static final Set<UUID> fireArrows = ConcurrentHashMap.newKeySet();
  private static final Set<Location> fireBlocks = ConcurrentHashMap.newKeySet();

  // Track players with ready indicator animation
  private static final Map<UUID, BukkitTask> readyIndicatorTasks = new ConcurrentHashMap<>();

  private static final Random random = new Random();

  @Override
  public void execute(PlayerInteractEvent event) {
    // Not used for bow abilities
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    lobbyActivePlayers
        .computeIfAbsent(lobby, k -> ConcurrentHashMap.newKeySet())
        .add(player.getUniqueId());
    lobbyShotCount
        .computeIfAbsent(lobby, k -> new ConcurrentHashMap<>())
        .put(player.getUniqueId(), 0);
    Main.log("PyresBow: Applied to " + player.getName() + " in lobby " + lobby.getId());
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    Set<UUID> activePlayers = lobbyActivePlayers.get(lobby);
    if (activePlayers != null) {
      activePlayers.remove(player.getUniqueId());
      if (activePlayers.isEmpty()) {
        lobbyActivePlayers.remove(lobby);
      }
    }

    Map<UUID, Integer> shotCount = lobbyShotCount.get(lobby);
    if (shotCount != null) {
      shotCount.remove(player.getUniqueId());
      if (shotCount.isEmpty()) {
        lobbyShotCount.remove(lobby);
      }
    }

    // Stop any active ready indicator
    stopReadyIndicator(player);

    Main.log("PyresBow: Removed from " + player.getName());
  }

  @Override
  public void cleanup(Lobby lobby) {
    for (UUID uuid : lobbyActivePlayers.remove(lobby)) {
      Player player = Bukkit.getPlayer(uuid);
      if (player == null) {
        continue;
      }
      stopReadyIndicator(player);
    }
    lobbyShotCount.remove(lobby);
    Main.log("PyresBow: Cleaned up lobby data for " + lobby.getId());
  }

  @EventHandler
  public void onBowShoot(EntityShootBowEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }

    // Get player's lobby
    Lobby lobby = getLobbyManager().getLobbyByPlayer(player);
    if (lobby == null) {
      return;
    }

    // Check if player has this ability active in their lobby
    Set<UUID> activePlayers = lobbyActivePlayers.get(lobby);
    if (activePlayers == null || !activePlayers.contains(player.getUniqueId())) {
      return;
    }

    if (!(event.getProjectile() instanceof Arrow arrow)) {
      return;
    }

    // Track ALL arrows from this bow for auto-removal
    allArrows.add(arrow.getUniqueId());
    arrow.setPickupStatus(Arrow.PickupStatus.DISALLOWED); // Prevent pickup

    // Increment shot count
    Map<UUID, Integer> shotCount = lobbyShotCount.get(lobby);
    if (shotCount == null) {
      return;
    }

    int shots = shotCount.getOrDefault(player.getUniqueId(), 0) + 1;
    shotCount.put(player.getUniqueId(), shots);

    Main.debugLog("PyresBow: " + player.getName() + " shot #" + shots);

    // Every Nth shot is a fire arrow
    if (shots % AbilitiesWrapper.PyresBow.fireArrowInterval() == 0) {
      Main.log("PyresBow: FIRE ARROW activated for " + player.getName());
      arrow.setFireTicks(Integer.MAX_VALUE); // Make arrow on fire
      fireArrows.add(arrow.getUniqueId());
      startFireTrail(arrow);

      // Stop ready indicator if active
      stopReadyIndicator(player);

      // Play fire arrow shot sound
      player.playSound(player.getLocation(), Sound.ITEM_FIRECHARGE_USE, 0.6f, 1.2f);
    } else if (shots % AbilitiesWrapper.PyresBow.fireArrowInterval() == (AbilitiesWrapper.PyresBow.fireArrowInterval() - 1)) {
      // Next shot will be fire arrow - start continuous indicator
      startReadyIndicator(player);
    }
  }

  @EventHandler
  public void onProjectileHit(ProjectileHitEvent event) {
    if (!(event.getEntity() instanceof Arrow arrow)) {
      return;
    }

    // Check if this is ANY arrow from PyresBow
    if (!allArrows.contains(arrow.getUniqueId())) {
      return;
    }

    boolean isFireArrow = fireArrows.contains(arrow.getUniqueId());

    if (isFireArrow) {
      Main.log("PyresBow: Fire arrow landed, removing...");
      fireArrows.remove(arrow.getUniqueId());
    } else {
      Main.debugLog("PyresBow: Normal arrow landed, removing...");
    }

    // Clean up tracked arrow
    allArrows.remove(arrow.getUniqueId());

    // Auto-delete the arrow after configured delay (arrows are already non-pickupable)
    Bukkit.getScheduler().runTaskLater(Main.getInstance(), arrow::remove, AbilitiesWrapper.PyresBow.arrowRemovalDelay());
  }

  /**
   * Shows a subtle indicator that the next shot will be a fire arrow. Displays small flame
   * particles above the player and plays a subtle sound.
   */
  private void playReadyIndicator(Player player) {
    // Verify player is in a lobby and in the lobby world
    Lobby lobby = getLobbyManager().getLobbyByPlayer(player);
    if (lobby == null || !player.getWorld().equals(lobby.getWorld())) {
      return;
    }

    // Spawn subtle flame particles above player's head
    Location particleLoc = player.getLocation().add(0, 2.5, 0);
    player.getWorld().spawnParticle(Particle.FLAME, particleLoc, 5, 0.2, 0.1, 0.2, 0.01);

    // Play subtle fire charge sound
    player.playSound(player.getLocation(), Sound.BLOCK_FIRE_AMBIENT, 0.4f, 1.6f);
  }

  /**
   * Creates a fire trail effect behind the arrow as it flies. Spawns fire & smoke particles, and
   * occasionally places fire blocks that disappear after 2 seconds.
   */
  private void startFireTrail(Arrow arrow) {
    // Get the lobby world where the arrow was shot
    Player shooter = (Player) arrow.getShooter();
    if (shooter == null) {
      return;
    }
    Lobby lobby = getLobbyManager().getLobbyByPlayer(shooter);
    if (lobby == null) {
      return;
    }
    final World lobbyWorld = lobby.getWorld();

    new BukkitRunnable() {
      int tick = 0;
      int distanceTraveled = 0;

      @Override
      public void run() {
        // Stop if arrow is dead, on ground, not in lobby world, or no longer tracked
        if (arrow.isDead()
            || arrow.isOnGround()
            || !arrow.getWorld().equals(lobbyWorld)
            || !fireArrows.contains(arrow.getUniqueId())) {
          this.cancel();
          return;
        }

        // Stop after configured max duration
        if (tick++ > AbilitiesWrapper.PyresBow.trailMaxDuration()) {
          fireArrows.remove(arrow.getUniqueId());
          this.cancel();
          return;
        }

        Location arrowLoc = arrow.getLocation();

        // Spawn fire and smoke particles at arrow location
        arrowLoc.getWorld().spawnParticle(Particle.FLAME, arrowLoc, 2, 0.1, 0.1, 0.1, 0.02);
        arrowLoc.getWorld().spawnParticle(Particle.SMOKE, arrowLoc, 1, 0.05, 0.05, 0.05, 0.01);

        // Randomly place fire blocks (1-3 block intervals)
        distanceTraveled++;
        int nextFireDrop = random.nextInt(3) + 1; // Random 1-3

        if (distanceTraveled >= nextFireDrop) {
          distanceTraveled = 0;
          placeTempFire(arrowLoc);
        }
      }
    }.runTaskTimer(Main.getInstance(), 0L, 1L); // Run every tick for smooth trail
  }

  /**
   * Places a fire block at the given location (with slight randomness) and removes it after 2
   * seconds.
   */
  private void placeTempFire(Location arrowLoc) {
    // Add slight random offset to make it not perfectly linear
    double offsetX = (random.nextDouble() - 0.5) * 0.5; // Random -0.25 to +0.25
    double offsetY = (random.nextDouble() - 0.5) * 0.5;
    double offsetZ = (random.nextDouble() - 0.5) * 0.5;

    Location fireLoc = arrowLoc.clone().add(offsetX, offsetY, offsetZ);
    Location blockLoc = fireLoc.getBlock().getLocation();

    // Only place fire on air blocks
    if (blockLoc.getBlock().getType() != Material.AIR) {
      return;
    }

    // Check if there's a solid block below (fire needs a surface)
    Location below = blockLoc.clone().subtract(0, 1, 0);
    if (!below.getBlock().getType().isSolid()) {
      return;
    }
    Location belower = blockLoc.clone().subtract(0, 2, 0);
    if (!belower.getBlock().getType().isSolid()) {
      return;
    }

    // Place the fire block
    blockLoc.getBlock().setType(Material.FIRE);
    fireBlocks.add(blockLoc);

    // Schedule fire removal after configured duration
    Bukkit.getScheduler()
        .runTaskLater(
            Main.getInstance(),
            () -> {
              if (blockLoc.getBlock().getType() == Material.FIRE) {
                blockLoc.getBlock().setType(Material.AIR);
              }
              fireBlocks.remove(blockLoc);
            },
            AbilitiesWrapper.PyresBow.fireDuration());
  }

  /**
   * Starts a continuous ready indicator animation for the player. Shows flame particles and plays
   * sound every 20 ticks until the fire arrow is shot.
   */
  private void startReadyIndicator(Player player) {
    UUID playerId = player.getUniqueId();

    // Get lobby world for validation
    Lobby lobby = getLobbyManager().getLobbyByPlayer(player);
    if (lobby == null) {
      return;
    }
    final World lobbyWorld = lobby.getWorld();

    // Cancel any existing indicator task
    stopReadyIndicator(player);

    // Create repeating task for indicator
    BukkitTask task =
        Bukkit.getScheduler()
            .runTaskTimer(
                Main.getInstance(),
                () -> {
                  // Cancel if player is offline or not in lobby world
                  if (!player.isOnline() || !player.getWorld().equals(lobbyWorld)) {
                    stopReadyIndicator(player);
                    return;
                  }

                  // Play the indicator animation and sound
                  playReadyIndicator(player);
                },
                0L,
                AbilitiesWrapper.PyresBow.readyIndicatorInterval());

    readyIndicatorTasks.put(playerId, task);
  }

  /** Stops the ready indicator animation for a player. */
  private void stopReadyIndicator(Player player) {
    UUID playerId = player.getUniqueId();
    BukkitTask task = readyIndicatorTasks.remove(playerId);
    if (task != null) {
      task.cancel();
    }
  }

  @Override
  public GearType getGearType() {
    return GearType.BOW;
  }

  @Override
  public String getDefaultName() {
    return "Pyric Cadence";
  }

  @Override
  public String getDefaultDescription() {
    return "&fEvery " + AbilitiesWrapper.PyresBow.fireArrowInterval() + "rd shot is a fire arrow.";
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    ItemStack bow =
        ItemStackHelper.builder(Material.BOW)
            .hideComponents(DataComponentTypes.ENCHANTMENTS)
            .build();
    bow.addUnsafeEnchantment(Enchantment.POWER, 1);
    bow.addUnsafeEnchantment(Enchantment.PUNCH, 1);
    bow.addUnsafeEnchantment(Enchantment.SHARPNESS, 2);
    return new LoadoutItem(bow)
        .setDisplayName(
            "&#C10000&lP&#C11300&ly&#C12700&lr&#C13A00&le&#C14E00&l'&#C16100&ls &#C18800&lB&#C19C00&lo&#C1AF00&lw")
        .setDescription("&e&lPyric Cadence;;&7 Every " + AbilitiesWrapper.PyresBow.fireArrowInterval() + "rd shot is a fire arrow.");
  }
}
