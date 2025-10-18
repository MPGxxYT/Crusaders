package me.mortaldev.crusaders.listeners.protections;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.match.ctf.CTFMatch;
import org.bukkit.GameMode;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class GlobalListener implements Listener {

  @EventHandler
  public void onDrop(PlayerDropItemEvent event) {
    event.setCancelled(true);
  }

  @EventHandler
  public void onFoodLevelChange(FoodLevelChangeEvent event) {
    event.setCancelled(true);
  }

  @EventHandler
  public void onCreatureSpawn(CreatureSpawnEvent event) {
    CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();

    switch (reason) {
      case CUSTOM:
      case COMMAND:
      default:
        event.setCancelled(true);
    }
  }

  @EventHandler
  public void onPlayerInteract(PlayerInteractEvent event) {
    if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
      return;
    }
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
    if (lobby == null || lobby.getStatus() != LobbyStatus.ACTIVE) {
      event.setCancelled(true);
    }
  }


  @EventHandler
  public void onDamage(EntityDamageByEntityEvent event) {
    if (event.getDamager().getWorld().getName().equalsIgnoreCase("ideas")) {
      return;
    }
    if (!(event.getDamager() instanceof Player damager)
        || !(event.getEntity() instanceof Player victim)) {
      return;
    }

    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(damager);
    if (lobby == null || lobby.getStatus() != LobbyStatus.ACTIVE || !lobby.getiMatch().allowPVP()) {
      event.setCancelled(true);
      return;
    }

    // Prevent friendly fire
    if (lobby.getiMatch() instanceof CTFMatch ctfMatch) {
      if (ctfMatch.getPlayerTeam(damager) == ctfMatch.getPlayerTeam(victim)) {
        event.setCancelled(true);
      }
    }
  }

  @EventHandler
  public void onPlace(BlockPlaceEvent event) {
    if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
      return;
    }
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
    if (lobby == null
        || lobby.getStatus() != LobbyStatus.ACTIVE) {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onBreak(BlockBreakEvent event) {
    if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
      return;
    }
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
    if (lobby == null
        || lobby.getStatus() != LobbyStatus.ACTIVE) {
      event.setCancelled(true);
      event.setDropItems(true);
    }
  }

  @EventHandler
  public void onDeath(PlayerDeathEvent event) {
    if (event.getPlayer().getWorld().getName().equalsIgnoreCase("ideas")) {
      return;
    }
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
    if (lobby == null || lobby.getStatus() != LobbyStatus.ACTIVE || !lobby.getiMatch().allowPVP()) {
      System.out.println("ah = " + lobby.getiMatch().allowPVP());
      event.setCancelled(true);
    }
  }
}
