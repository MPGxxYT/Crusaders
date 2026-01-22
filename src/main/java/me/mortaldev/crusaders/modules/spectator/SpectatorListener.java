package me.mortaldev.crusaders.modules.spectator;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;

/**
 * Listener for spectator-related events.
 *
 * <p>This listener handles all player input while spectating, including:
 *
 * <ul>
 *   <li>Sneak to cycle targets
 *   <li>F key to open menus (class selection or player selection)
 *   <li>Blocking interactions and damage
 *   <li>Preventing inventory modifications
 * </ul>
 */
public class SpectatorListener implements Listener {

  private final SpectatorManager spectatorManager;

  public SpectatorListener(SpectatorManager spectatorManager) {
    this.spectatorManager = spectatorManager;
  }

  /**
   * Handle sneak to switch targets.
   *
   * <p>When a spectator presses shift, they cycle to the next valid target.
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
    Player player = event.getPlayer();

    if (!spectatorManager.isSpectating(player)) {
      return;
    }

    // Switch to next target when sneaking
    if (event.isSneaking()) {
      spectatorManager.switchToNextTarget(player);
    }
  }

  /**
   * Handle F key to open menus.
   *
   * <p>DEAD_PLAYER: Opens class selection menu NON_PARTICIPANT/EXTERNAL: Opens player selection
   * menu
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onSwapHands(PlayerSwapHandItemsEvent event) {
    Player player = event.getPlayer();

    if (!spectatorManager.isSpectating(player)) {
      return;
    }

    event.setCancelled(true);
    spectatorManager.openSpectatorMenu(player);
  }

  /**
   * Prevent spectators from taking damage.
   */
  @EventHandler(priority = EventPriority.HIGHEST)
  public void onEntityDamage(EntityDamageEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }

    if (spectatorManager.isSpectating(player)) {
      event.setCancelled(true);
    }
  }

  /**
   * Prevent spectators from dying (fixes infinite death in void).
   */
  @EventHandler(priority = EventPriority.HIGHEST)
  public void onPlayerDeath(PlayerDeathEvent event) {
    Player player = event.getPlayer();

    if (spectatorManager.isSpectating(player)) {
      event.setCancelled(true);
      // Teleport spectator back to spawn to prevent void death loop
      SpectatorSession session = spectatorManager.getSession(player);
      if (session != null && session.getMatch() != null) {
        player.teleport(session.getMatch().getLobby().getWorld().getSpawnLocation());
      }
    }
  }

  /**
   * Prevent spectators from damaging entities.
   */
  @EventHandler(priority = EventPriority.HIGHEST)
  public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
    if (!(event.getDamager() instanceof Player damager)) {
      return;
    }

    if (spectatorManager.isSpectating(damager)) {
      event.setCancelled(true);
    }
  }

  /**
   * Prevent spectators from interacting with blocks/entities.
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onPlayerInteract(PlayerInteractEvent event) {
    Player player = event.getPlayer();

    if (spectatorManager.isSpectating(player)) {
      event.setCancelled(true);
    }
  }

  /**
   * Prevent spectators from interacting with entities.
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
    Player player = event.getPlayer();

    if (spectatorManager.isSpectating(player)) {
      event.setCancelled(true);
    }
  }

  /**
   * Prevent spectators from modifying their inventory (except through menus).
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onInventoryClick(InventoryClickEvent event) {
    if (!(event.getWhoClicked() instanceof Player player)) {
      return;
    }

    if (spectatorManager.isSpectating(player)) {
      // Allow clicking in menus, but prevent modifying inventory
      if (event.getClickedInventory() == player.getInventory()) {
        event.setCancelled(true);
      }
    }
  }

  /**
   * Prevent spectators from dropping items.
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onPlayerDropItem(PlayerDropItemEvent event) {
    Player player = event.getPlayer();

    if (spectatorManager.isSpectating(player)) {
      event.setCancelled(true);
    }
  }

  /**
   * Prevent spectators from picking up items.
   */
  @EventHandler(priority = EventPriority.HIGH)
  public void onEntityPickupItem(org.bukkit.event.entity.EntityPickupItemEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }

    if (spectatorManager.isSpectating(player)) {
      event.setCancelled(true);
    }
  }

  /**
   * Stop spectating when player quits.
   */
  @EventHandler
  public void onPlayerQuit(PlayerQuitEvent event) {
    Player player = event.getPlayer();

    if (spectatorManager.isSpectating(player)) {
      spectatorManager.stopSpectating(player);
    }
  }

  /**
   * Stop spectating when player changes worlds (unless they're EXTERNAL and moving to spectate).
   */
  @EventHandler
  public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
    Player player = event.getPlayer();
    SpectatorSession session = spectatorManager.getSession(player);

    if (session == null) {
      return;
    }

    // Check if player left their match world
    if (!player.getWorld().equals(session.getMatch().getLobby().getWorld())) {
      // Player left match world - stop spectating
      spectatorManager.stopSpectating(player);
    }
  }
}
