package me.mortaldev.crusaders.modules.classes.abilities;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.AbilitiesWrapper;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFContext;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public class Keraunos extends Ability implements Listen {

  private static final NamespacedKey KERAUNOS_TAG =
      new NamespacedKey(Main.getInstance(), "keraunos");

  private static class Singleton {
    private static final Keraunos INSTANCE = new Keraunos();
  }

  public static Keraunos getInstance() {
    return Singleton.INSTANCE;
  }

  private Keraunos() {}

  // Lobby-scoped tracking
  private static final ConcurrentHashMap<Lobby, Set<UUID>> lobbyActivePlayers =
      new ConcurrentHashMap<>();

  // Random rocky block types for the animation
  private static final Material[] ROCKY_BLOCKS = {
    Material.STONE,
    Material.COBBLESTONE,
    Material.ANDESITE,
    Material.STONE_BRICKS,
    Material.MOSSY_COBBLESTONE
  };
  private static final Random random = new Random();

  @Override
  public void execute(PlayerInteractEvent event) {
    Player player = event.getPlayer();

    // Check cooldown
    if (player.getCooldown(Material.STONE_SWORD) > 0) {
      int seconds = player.getCooldown(Material.STONE_SWORD) / 20;
      player.sendMessage(TextUtil.format("&cKeraunos on cooldown! (" + seconds + "s)"));
      Main.playDenySound(player);
      return;
    }

    // Check if player is on or near the ground
    Location playerLoc = player.getLocation();
    Location below = playerLoc.clone().subtract(0, 1, 0);
    if (!below.getBlock().getType().isSolid()) {
      player.sendMessage(TextUtil.format("&cMust be on the ground!"));
      Main.playDenySound(player);
      return;
    }

    // Trigger shockwave
    createShockwave(player);

    // Set cooldown
    player.setCooldown(Material.STONE_SWORD, AbilitiesWrapper.Keraunos.cooldown() * 20);
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    lobbyActivePlayers
        .computeIfAbsent(lobby, k -> ConcurrentHashMap.newKeySet())
        .add(player.getUniqueId());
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
  }

  @Override
  public void cleanup(Lobby lobby) {
    lobbyActivePlayers.remove(lobby);
  }

  @EventHandler
  public void onPlayerInteract(PlayerInteractEvent event) {
    if (event.getAction() != Action.RIGHT_CLICK_AIR
        && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
      return;
    }
    if (event.getHand() != EquipmentSlot.HAND) {
      return;
    }

    Player player = event.getPlayer();
    Lobby lobby = Main.getInstance().getServices().lobbyManager().getLobbyByPlayer(player);
    if (lobby == null) {
      return;
    }

    // Check if player has this ability active
    Set<UUID> activePlayers = lobbyActivePlayers.get(lobby);
    if (activePlayers == null || !activePlayers.contains(player.getUniqueId())) {
      Main.debugLog("&cKeraunos: Player " + player.getName() + " not in active players");
      return;
    }

    Main.debugLog("&eKeraunos: Player right-clicked, checking item...");

    // Check if holding Keraunos sword
    if (event.getItem() == null) {
      Main.debugLog("&cKeraunos: Item is null");
      return;
    }

    if (!event.getItem().hasItemMeta()) {
      Main.debugLog("&cKeraunos: Item has no meta");
      return;
    }

    Main.debugLog("&eKeraunos: Item type: " + event.getItem().getType());
    Main.debugLog("&eKeraunos: PDC keys: " + event.getItem().getItemMeta().getPersistentDataContainer().getKeys().size());

    for (org.bukkit.NamespacedKey key : event.getItem().getItemMeta().getPersistentDataContainer().getKeys()) {
      Main.debugLog("&eKeraunos: Found key: " + key.getKey());
    }

    if (!event
            .getItem()
            .getItemMeta()
            .getPersistentDataContainer()
            .has(KERAUNOS_TAG, PersistentDataType.BYTE)) {
      Main.debugLog("&cKeraunos: Item does not have KERAUNOS_TAG (key: " + KERAUNOS_TAG.getKey() + ")");
      return;
    }

    Main.debugLog("&aKeraunos: Executing ability!");
    execute(event);
  }

  private void createShockwave(Player player) {
    Location center = player.getLocation();
    World world = center.getWorld();

    player.sendMessage(TextUtil.format("&7&oKERAUNOS!"));
    world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 0.5f);

    List<BlockDisplay> displays = new ArrayList<>();
    Set<UUID> hitPlayers = new HashSet<>(); // Track players already hit by this shockwave

    // Create expanding circular rings (ripple effect) - TIGHT spacing
    // Ring 0 (center): radius 0.5
    // Ring 1: radius 1.0
    // Ring 2: radius 1.5
    // Ring 3: radius 2.0
    // Ring 4: radius 2.5
    // Ring 5: radius 3.0
    double[] ringRadii = {0.5, 1.0, 1.5, 2.0, 2.5, 3.0};
    int[] blocksPerRing = {8, 16, 20, 24, 28, 32}; // Denser rings - less space between blocks

    for (int ringIndex = 0; ringIndex < ringRadii.length; ringIndex++) {
      double radius = ringRadii[ringIndex];
      int blockCount = blocksPerRing[ringIndex];
      int delay = ringIndex * AbilitiesWrapper.Keraunos.ringDelay(); // Configurable timing between rings

      for (int i = 0; i < blockCount; i++) {
        double angle = (i / (double) blockCount) * 2 * Math.PI;
        double x = center.getX() + Math.cos(angle) * radius;
        double z = center.getZ() + Math.sin(angle) * radius;
        Location blockLoc = new Location(world, x, center.getY(), z);

        int finalRingIndex = ringIndex;
        Bukkit.getScheduler()
            .runTaskLater(
                Main.getInstance(),
                () -> {
                  BlockDisplay display = spawnRockyBlock(blockLoc);
                  if (display != null) {
                    displays.add(display);
                    animateBlockEruption(display, finalRingIndex);
                  }
                },
                delay);
      }

      // Knockback enemies when ring reaches peak height (middle of animation)
      double finalRadius = radius;
      Bukkit.getScheduler()
          .runTaskLater(
              Main.getInstance(),
              () -> knockbackNearbyEntitiesInRing(player, center, finalRadius, hitPlayers),
              delay + 5); // Delay + half animation duration (10 ticks / 2 = 5)
    }

    // Cleanup displays after animation
    Bukkit.getScheduler()
        .runTaskLater(
            Main.getInstance(),
            () -> {
              for (BlockDisplay display : displays) {
                if (display != null && !display.isDead()) {
                  display.remove();
                }
              }
            },
            AbilitiesWrapper.Keraunos.cleanupTime());
  }

  private BlockDisplay spawnRockyBlock(Location location) {
    Material blockType = ROCKY_BLOCKS[random.nextInt(ROCKY_BLOCKS.length)];
    BlockData blockData = Bukkit.createBlockData(blockType);

    return location
        .getWorld()
        .spawn(
            location.clone().add(0.5, 0, 0.5),
            BlockDisplay.class,
            display -> {
              display.setBlock(blockData);

              // Random size variation for more natural rock debris look
              float sizeVariation = 0.3f + (random.nextFloat() * 0.3f); // Random size 0.3 to 0.6
              float xzScale = sizeVariation;
              float yScale = 0.1f; // Start flat

              // Start deeper underground and lower overall
              Vector3f scale = new Vector3f(xzScale, yScale, xzScale);
              Vector3f translation =
                  new Vector3f(-xzScale / 2f, -1.2f, -xzScale / 2f); // Lower position
              AxisAngle4f leftRotation = new AxisAngle4f(0, 0, 0, 1);
              AxisAngle4f rightRotation =
                  new AxisAngle4f(
                      (float) (random.nextDouble() * Math.PI / 4), 0, 1, 0); // Random Y rotation

              Transformation transformation =
                  new Transformation(translation, leftRotation, scale, rightRotation);
              display.setTransformation(transformation);

              display.setBrightness(new Display.Brightness(15, 15));
              display.setViewRange(64.0f);
            });
  }

  private void animateBlockEruption(BlockDisplay display, int ringIndex) {
    // Get initial scale for this specific block
    Transformation initialTrans = display.getTransformation();
    float initialXZScale = initialTrans.getScale().x;

    new BukkitRunnable() {
      int tick = 0;
      final int duration = AbilitiesWrapper.Keraunos.animationDuration(); // Configurable animation duration

      @Override
      public void run() {
        if (display.isDead() || tick >= duration) {
          this.cancel();
          return;
        }

        // Progress from 0 to 1
        float progress = (float) tick / duration;

        // Use sine wave for up then down motion
        float wave = (float) Math.sin(progress * Math.PI); // 0 -> 1 -> 0

        // Blocks rise and fall - stay lower to ground
        float maxHeight = 0.1f; // Maximum height above ground
        float yOffset =
            -1.0f + (wave * (1.0f + maxHeight)); // Rise from -1.0 to +0.1, then back down

        // Scale variation - blocks grow as they rise
        float scaleY = 0.1f + (wave * initialXZScale * 0.6f);

        Vector3f scale = new Vector3f(initialXZScale, scaleY, initialXZScale);
        Vector3f translation = new Vector3f(-initialXZScale / 2f, yOffset, -initialXZScale / 2f);

        Transformation currentTrans = display.getTransformation();
        Transformation newTrans =
            new Transformation(
                translation,
                currentTrans.getLeftRotation(),
                scale,
                currentTrans.getRightRotation());

        display.setTransformation(newTrans);

        // Particles
        if (tick % 2 == 0) {
          Location loc = display.getLocation();
          loc.getWorld().spawnParticle(Particle.SMOKE, loc, 1, 0.1, 0.1, 0.1, 0.01);
          loc.getWorld()
              .spawnParticle(Particle.BLOCK, loc, 2, 0.15, 0.15, 0.15, 0, blockData(display));

          // Explosion particles on rise
          if (tick < 3 && ringIndex <= 1) {
            loc.getWorld().spawnParticle(Particle.EXPLOSION, loc, 1, 0, 0, 0, 0);
          }
        }

        // Sound on initial eruption
        if (tick == 1) {
          Location loc = display.getLocation();
          float pitch = 0.8f + (ringIndex * 0.1f); // Higher pitch for outer rings
          loc.getWorld().playSound(loc, Sound.BLOCK_GRAVEL_BREAK, 0.3f, pitch);
        }

        tick++;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  private BlockData blockData(BlockDisplay display) {
    return display.getBlock();
  }

  private void knockbackNearbyEntitiesInRing(
      Player caster, Location center, double ringRadius, Set<UUID> hitPlayers) {
    double tolerance = 0.7; // How close to the ring radius they need to be

    // Get caster's lobby and team for friendly fire check
    Lobby lobby = Main.getInstance().getServices().lobbyManager().getLobbyByPlayer(caster);
    BaseTeams casterTeam = null;
    if (lobby != null && lobby.getMatch() instanceof CTFMatch ctfMatch) {
      TeamComponent<BaseTeams, CTFContext> teamComponent = ctfMatch.getTeamComponent();
      casterTeam = teamComponent.getPlayerTeam(caster);
    }

    for (Entity entity :
        center
            .getWorld()
            .getNearbyEntities(
                center,
                AbilitiesWrapper.Keraunos.radius(),
                3,
                AbilitiesWrapper.Keraunos.radius())) {
      if (!(entity instanceof Player target) || target.equals(caster)) {
        continue;
      }

      // Skip if this player was already hit by a previous ring
      if (hitPlayers.contains(target.getUniqueId())) {
        continue;
      }

      // Check for friendly fire - skip teammates
      if (casterTeam != null && lobby.getMatch() instanceof CTFMatch ctfMatch) {
        TeamComponent<BaseTeams, CTFContext> teamComponent = ctfMatch.getTeamComponent();
        BaseTeams targetTeam = teamComponent.getPlayerTeam(target);

        if (targetTeam != null && targetTeam == casterTeam) {
          continue; // Skip teammates
        }
      }

      // Calculate 2D distance (horizontal only) from center
      Location targetLoc = target.getLocation();
      double dx = targetLoc.getX() - center.getX();
      double dz = targetLoc.getZ() - center.getZ();
      double distance = Math.sqrt(dx * dx + dz * dz);

      // Only knockback if player is within this ring's radius (with tolerance)
      if (Math.abs(distance - ringRadius) <= tolerance) {
        // Check if already hit (shouldn't happen but let's verify)
        if (hitPlayers.contains(target.getUniqueId())) {
          Main.debugLog(
              "&cWARNING: " + target.getName() + " hit again despite being in hitPlayers!");
          continue;
        }

        // Mark this player as hit
        hitPlayers.add(target.getUniqueId());
        // All players hit by this ring should be launched consistently
        // Calculate radial direction (normalized)
        Vector direction;
        if (distance > 0.1) {
          direction = new Vector(dx / distance, 0, dz / distance);
        } else {
          direction = new Vector(1, 0, 0); // Arbitrary direction if at center
        }

        // Get current velocity to account for it
        Vector currentVelocity = target.getVelocity();

        // Create knockback: horizontal component + vertical component
        // Set horizontal knockback (override existing horizontal velocity)
        Vector knockback =
            new Vector(
                direction.getX() * AbilitiesWrapper.Keraunos.horizontalStrength(),
                AbilitiesWrapper.Keraunos.verticalStrength(),
                direction.getZ() * AbilitiesWrapper.Keraunos.horizontalStrength());

        // Set the knockback velocity (this should replace their current velocity)
        target.setVelocity(knockback);

        // Apply damage, then reapply velocity to ensure damage knockback doesn't interfere
        target.damage(AbilitiesWrapper.Keraunos.damage(), caster);
        target.setVelocity(knockback);

        Vector finalVelocity = target.getVelocity();

        // Debug output
        Main.debugLog(
            String.format(
                "&7Ring %.2f | Dist: %.2f | Before: (%.2f, %.2f, %.2f) | Set: (%.2f, %.2f, %.2f) | After Damage: (%.2f, %.2f, %.2f)",
                ringRadius,
                distance,
                currentVelocity.getX(),
                currentVelocity.getY(),
                currentVelocity.getZ(),
                knockback.getX(),
                knockback.getY(),
                knockback.getZ(),
                finalVelocity.getX(),
                finalVelocity.getY(),
                finalVelocity.getZ()));
      }
    }
  }

  @Override
  public GearType getGearType() {
    return GearType.SWORD;
  }

  @Override
  public String getDefaultName() {
    return "Keraunos";
  }

  @Override
  public String getDefaultDescription() {
    return "&fCreates a " + (int)(AbilitiesWrapper.Keraunos.radius() * 2) + "x" + (int)(AbilitiesWrapper.Keraunos.radius() * 2) + " ground eruption that knocks enemies back.";
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    LoadoutItem item =
        new LoadoutItem(Material.WOODEN_SWORD)
            .setDisplayName(
                "&#D7D7D7&lK&#C7CECD&le&#B7C6C4&lr&#A7BDBA&la&#98B5B0&lu&#88ACA6&ln&#78A49D&lo&#689B93&ls")
            .setDescription(
                "&e&lShockwave;;&7 Right-click to create a " + (int)(AbilitiesWrapper.Keraunos.radius() * 2) + "x" + (int)(AbilitiesWrapper.Keraunos.radius() * 2) + ";;&7 ground eruption that knocks;;&7 enemies back.;;&8["
                    + AbilitiesWrapper.Keraunos.cooldown()
                    + "s Cooldown]");
    item.addTag(KERAUNOS_TAG);
    return item;
  }
}
