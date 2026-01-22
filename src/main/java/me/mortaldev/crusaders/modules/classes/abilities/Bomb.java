package me.mortaldev.crusaders.modules.classes.abilities;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.AbilitiesWrapper;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.BuildingComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public class Bomb extends Ability implements Listen {

  @Override
  public void execute(PlayerInteractEvent event) {}

  @EventHandler
  public void place(BlockPlaceEvent event) {
    if (event.isCancelled()) {
      return;
    }
    ItemStack itemInHand = event.getItemInHand();
    if (!itemInHand.isSimilar(getLoadoutItem().getAdjustedStack())) {
      return;
    }

    Player player = event.getPlayer();
    Location blockLocation = event.getBlock().getLocation();
    Lobby lobby = Main.getInstance().getServices().lobbyManager().getLobbyByPlayer(player);
    Match<?> match = lobby.getMatch();
    Optional<BuildingComponent<?, ?>> buildingComponent =
        match.getContext().getComponent("building");
    if (buildingComponent.isEmpty()) {
      Main.warn("Failed to get BuildingComponent for Bomb ability.");
      return;
    }
    event.setCancelled(true);
    ItemStack itemStackClone = event.getItemInHand().clone();
    int amount = itemStackClone.getAmount();
    if (amount - 1 <= 0) {
      player.getInventory().setItem(event.getHand(), ItemStack.of(Material.AIR));
    } else {
      itemStackClone.setAmount(amount - 1);
      player.getInventory().setItem(event.getHand(), itemStackClone);
    }

    World world = blockLocation.getWorld();
    if (world != null) {
      world.playSound(blockLocation, Sound.ENTITY_TNT_PRIMED, 1.0f, 1.0f);
      world.spawnParticle(
          Particle.FLAME, blockLocation.clone().add(0.5, 0.5, 0.5), 10, 0.3, 0.3, 0.3, 0.02);
    }
    placeBomb(blockLocation, buildingComponent.get(), player);
  }

  public void placeBomb(
      Location location, BuildingComponent<?, ?> buildingComponent, Player attackingPlayer) {
    int delay = AbilitiesWrapper.Bomb.explosionDelay();
    World world = location.getWorld();
    if (world == null) {
      return;
    }

    Location tntLocation = location.clone().add(0.5, 0, 0.5);
    TNTPrimed tnt = world.spawn(tntLocation, TNTPrimed.class);
    tnt.setFuseTicks(delay);
    tnt.setYield(0);

    BukkitRunnable timerTask =
        new BukkitRunnable() {
          int ticksElapsed = 0;

          @Override
          public void run() {
            if (!tnt.isValid() || tnt.isDead() || ticksElapsed >= delay) {
              cancel();
              return;
            }

            if (ticksElapsed % 10 == 0) {
              world.playSound(tnt.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.5f);
            }

            world.spawnParticle(Particle.SMOKE, tnt.getLocation(), 2, 0.1, 0.1, 0.1, 0.01);

            ticksElapsed++;
          }
        };
    timerTask.runTaskTimer(Main.getInstance(), 0, 1);

    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              timerTask.cancel();
              explodeArea(location, buildingComponent, attackingPlayer);
            },
            delay);
  }

  public void explodeArea(
      Location location, BuildingComponent<?, ?> buildingComponent, Player attackingPlayer) {
    int explosionRadius = AbilitiesWrapper.Bomb.explosionRadius();
    Collection<Player> nearbyPlayers = location.getNearbyPlayers(explosionRadius);
    SpectatorManager spectatorManager = Main.getInstance().getServices().require(SpectatorManager.class);
    Location explosionCenter = location.clone().toCenterLocation();
    nearbyPlayers.stream()
        .filter((player -> !spectatorManager.isSpectating(player)))
        .forEach(
            (player) -> {
              double strength = AbilitiesWrapper.Bomb.knockbackStrength();
              double scale = AbilitiesWrapper.Bomb.knockbackScale();

              Location playerLoc = player.getLocation();
              double distance = playerLoc.distance(explosionCenter);
              double distanceRatio = Math.min(distance / explosionRadius, 1.0);
              double scaledStrength = strength * (1.0 - (distanceRatio * scale));

              Vector direction =
                  playerLoc.toVector().subtract(explosionCenter.toVector()).normalize();
              direction.setY(direction.getY() + 0.3);
              direction.multiply(scaledStrength);

              player.setVelocity(direction);

              player.damage(AbilitiesWrapper.Bomb.damage(), attackingPlayer);
            });
    World world = location.getWorld();

    if (world != null) {
      world.playSound(explosionCenter, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 1.0f);

      int particleCount = explosionRadius * 10;
      double spread = explosionRadius * 0.8;

      world.spawnParticle(
          Particle.EXPLOSION, explosionCenter, explosionRadius * 2, spread, spread, spread, 0);
      world.spawnParticle(
          Particle.SMOKE, explosionCenter, particleCount * 3, spread, spread, spread, 0.1);
      world.spawnParticle(
          Particle.FLAME, explosionCenter, particleCount * 2, spread, spread, spread, 0.05);
    }

    Set<Block> blocksToCheck = Utils.sphereAround(location, explosionRadius);
    Set<Location> placedBlocks = buildingComponent.getPlacedBlocks();
    blocksToCheck.stream()
        .filter(block -> placedBlocks.contains(block.getLocation()))
        .forEach(
            block -> {
              Location blockLoc = block.getLocation();
              if (world != null) {
                world.spawnParticle(
                    Particle.BLOCK,
                    blockLoc.clone().add(0.5, 0.5, 0.5),
                    5,
                    0.2,
                    0.2,
                    0.2,
                    0.05,
                    block.getBlockData());
              }
              block.setType(Material.AIR);
            });
  }

  @Override
  public void apply(Lobby lobby, Player player) {}

  @Override
  public void remove(Lobby lobby, Player player) {}

  @Override
  public LoadoutItem getLoadoutItem() {
    int amount = AbilitiesWrapper.Bomb.amount();
    ItemStack bomb = ItemStack.of(Material.TNT);
    bomb.setAmount(amount);
    LoadoutItem loadoutItem = new LoadoutItem(bomb);
    loadoutItem.setDisplayName("&c&lBomb");
    loadoutItem.setDescription(
        "&7Place anywhere to blow up a "
            + AbilitiesWrapper.Bomb.explosionRadius()
            + " block radius.");
    return loadoutItem;
  }

  @Override
  public String getDefaultName() {
    return "Bomb";
  }

  @Override
  public String getDefaultDescription() {
    return "Explodes all blocks around the bomb.";
  }

  private static class Singleton {
    private static final Bomb INSTANCE = new Bomb();
  }

  public static Bomb getInstance() {
    return Singleton.INSTANCE;
  }

  private Bomb() {}
}
