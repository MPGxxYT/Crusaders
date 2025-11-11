package me.mortaldev.crusaders.listeners.protections;

import com.destroystokyo.paper.MaterialTags;
import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFContext;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.weather.WeatherChangeEvent;

import java.util.HashSet;
import java.util.Set;

public class GlobalListener implements Listener {
  public static Set<Material> blacklistedInteractionBlocks;

  public GlobalListener() {
    blacklistedInteractionBlocks =
        new HashSet<>() {
          {
            addAll(Tag.TRAPDOORS.getValues());
          }
        };
  }

  @EventHandler
  public void onFireSpread(BlockIgniteEvent event) {
    if (event.getCause() == BlockIgniteEvent.IgniteCause.SPREAD) {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onExpGained(PlayerPickupExperienceEvent event) {
    event.getExperienceOrb().setExperience(0);
  }

  @EventHandler
  public void onCoralFade(BlockFadeEvent event) {
    Block block = event.getBlock();
    if (MaterialTags.CORAL.isTagged(block) || MaterialTags.CORAL_BLOCKS.isTagged(block)) {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onWeatherChange(WeatherChangeEvent event) {
    // Only cancel if weather is changing TO rain/storm (not clearing)
    if (event.toWeatherState()) {
      event.setCancelled(true);
    }
    // Note: Don't manually set weather here as it would trigger this event again
    // causing an infinite loop. Canceling the event is sufficient.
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
    if (event.getLocation().getWorld().getName().equalsIgnoreCase("ideas")) {
      return;
    }
    CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();

    switch (reason) {
      case CUSTOM, COMMAND -> {}
      default -> {
        event.setCancelled(true);
        event.getEntity().remove();
      }
    }
  }


  // ========== Block Interaction Prevention ==========
  // blocks you don't want players messing with, ex. trapdoors
  @EventHandler
  public void onPlayerInteractPrevention(PlayerInteractEvent event) {
    try {
      if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
        return;
      }
      Block clickedBlock = event.getClickedBlock();
      if (clickedBlock == null) {
        return;
      }
      if (blacklistedInteractionBlocks.contains(clickedBlock.getType())) {
        event.setCancelled(true);
      }
    } catch (Exception e) {
      Main.severe("Error in onPlayerInteract event handler");
      e.printStackTrace();
      event.setCancelled(true);
    }
  }

  // ========== Global Interaction Prevention ==========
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

  // ========== Global Damage Prevention ==========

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
          || (lobby.getMatch() != null && !lobby.getMatch().isAllowPVP())) {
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
      if (lobby.getMatch() instanceof CTFMatch ctfMatch) {
        TeamComponent<CTFTeam, CTFContext> teamComponent = ctfMatch.getTeamComponent();
        if (teamComponent.getPlayerTeam(attacker) == teamComponent.getPlayerTeam(victim)) {
          event.setCancelled(true);
        }
      }
    } catch (Exception e) {
      Main.severe("Error in onDamage (by entity) event handler");
      e.printStackTrace();
    }
  }

  // ========== Global Block / Break Prevention ==========

  @EventHandler
  public void onPlace(BlockPlaceEvent event) {
    try {
      if (event.getPlayer().getGameMode() == GameMode.CREATIVE) {
        return;
      }
      Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
      if (lobby == null || lobby.getStatus() != LobbyStatus.ACTIVE) {
        System.out.println("global");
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

  // ========== Global Death Prevention ==========

  @EventHandler
  public void onDeath(PlayerDeathEvent event) {
    try {
      if (event.getPlayer().getWorld().getName().equalsIgnoreCase("ideas")) {
        return;
      }
      Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(event.getPlayer());
      if (lobby == null
          || lobby.getStatus() != LobbyStatus.ACTIVE
          || lobby.getMatch() == null
          || !lobby.getMatch().isAllowPVP()) {
        event.setCancelled(true);
      }
    } catch (Exception e) {
      Main.severe("Error in onDeath event handler");
      e.printStackTrace();
      event.setCancelled(true);
    }
  }
}
