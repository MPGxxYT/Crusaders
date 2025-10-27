package me.mortaldev.crusaders.listeners.protections;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.weather.WeatherChangeEvent;

public class GlobalListener implements Listener {

  @EventHandler
  public void onWeatherChange(WeatherChangeEvent event) {
    // Only cancel if weather is changing TO rain/storm (not clearing)
    if (event.toWeatherState()) {
      event.setCancelled(true);
    }
    // Ensure world stays clear
    event.getWorld().setStorm(false);
    event.getWorld().setThundering(false);
  }

  @EventHandler
  public void onLeafDeacy(LeavesDecayEvent event) {
    event.setCancelled(true);
  }

  @EventHandler
  public void onDrop(PlayerDropItemEvent event) {
    event.setCancelled(true);
  }

  @EventHandler
  public void onFoodLevelChange(FoodLevelChangeEvent event) {
    event.setCancelled(true);
  }

  @EventHandler
  public void onRegen(EntityRegainHealthEvent event) {
    EntityRegainHealthEvent.RegainReason regainReason = event.getRegainReason();

    switch (regainReason) {
      case SATIATED:
        event.setCancelled(true);
        break;
      case REGEN:
        event.setCancelled(true);
        break;
    }
  }

  @EventHandler
  public void onItemDamage(PlayerItemDamageEvent event) {
    event.setCancelled(true);
  }

  @EventHandler
  public void onCreatureSpawn(CreatureSpawnEvent event) {
    CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();

    switch (reason) {
      case CUSTOM, COMMAND -> {}
      default -> {
        event.setCancelled(true);
        event.getEntity().remove();
      }
    }
  }

  @EventHandler
  public void onPlayerInteract(PlayerInteractEvent event) {
    try {
      if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
        return;
      }
      Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
      if (lobby == null || lobby.getStatus() != LobbyStatus.ACTIVE) {
        event.setCancelled(true);
      }
    } catch (Exception e) {
      Main.severe("Error in onPlayerInteract event handler");
      e.printStackTrace();
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onDamage(EntityDamageEvent event) {
    try {
      if (event.getEntity().getWorld().getName().equalsIgnoreCase("ideas")) {
        return;
      }

      if (!(event.getEntity() instanceof Player victim)) {
        return;
      }

      Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(victim);

      if (lobby == null
          || lobby.getStatus() != LobbyStatus.ACTIVE
          || (lobby.getiMatch() != null && !lobby.getiMatch().isAllowPVP())) {
        event.setCancelled(true);
      }
    } catch (Exception e) {
      Main.severe("Error in onDamage event handler");
      e.printStackTrace();
      event.setCancelled(true); // Fail-safe: prevent damage on error
    }
  }

  @EventHandler
  public void onDamage(EntityDamageByEntityEvent event) {
    try {
      if (event.getDamager().getWorld().getName().equalsIgnoreCase("ideas")) {
        return;
      }

      if (!(event.getEntity() instanceof Player victim)) {
        return;
      }

      Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(victim);
      if (lobby == null) {
        return;
      }

      if (!(event.getDamager() instanceof Player attacker)) {
        return;
      }

      // Prevent friendly fire
      if (lobby.getiMatch() instanceof CTFMatch ctfMatch) {
        if (ctfMatch.getPlayerTeam(attacker) == ctfMatch.getPlayerTeam(victim)) {
          event.setCancelled(true);
        }
      }
    } catch (Exception e) {
      Main.severe("Error in onDamage (by entity) event handler");
      e.printStackTrace();
    }
  }

  @EventHandler
  public void onPlace(BlockPlaceEvent event) {
    try {
      if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
        return;
      }
      Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
      if (lobby == null || lobby.getStatus() != LobbyStatus.ACTIVE) {
        event.setCancelled(true);
      }
    } catch (Exception e) {
      Main.severe("Error in onPlace event handler");
      e.printStackTrace();
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onBreak(BlockBreakEvent event) {
    try {
      if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
        return;
      }
      Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
      if (lobby == null || lobby.getStatus() != LobbyStatus.ACTIVE) {
        event.setCancelled(true);
        event.setDropItems(true);
      }
    } catch (Exception e) {
      Main.severe("Error in onBreak event handler");
      e.printStackTrace();
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onDeath(PlayerDeathEvent event) {
    try {
      if (event.getPlayer().getWorld().getName().equalsIgnoreCase("ideas")) {
        return;
      }
      Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
      if (lobby == null
          || lobby.getStatus() != LobbyStatus.ACTIVE
          || lobby.getiMatch() == null
          || !lobby.getiMatch().isAllowPVP()) {
        event.setCancelled(true);
      }
    } catch (Exception e) {
      Main.severe("Error in onDeath event handler");
      e.printStackTrace();
      event.setCancelled(true);
    }
  }
}
