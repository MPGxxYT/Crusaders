package me.mortaldev.crusaders.modules.match;

import java.util.HashSet;
import java.util.Set;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.MatchStatsComponent;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.components.flag.FlagComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class MatchListener implements Listener {

  public static final Set<Material> DESTRUCTIBLE_DECORATION =
      new HashSet<>() {
        {
          add(Material.TALL_GRASS);
          add(Material.SHORT_GRASS);
          add(Material.LARGE_FERN);
          add(Material.SNOW);
          add(Material.DEAD_BUSH);
          add(Material.WATER);
          add(Material.LAVA);
          add(Material.FERN);
          add(Material.SHORT_DRY_GRASS);
          add(Material.TALL_DRY_GRASS);
          add(Material.TALL_SEAGRASS);
          add(Material.SEAGRASS);
          addAll(Tag.FLOWERS.getValues());
          addAll(Tag.SMALL_FLOWERS.getValues());
          addAll(Tag.BUTTONS.getValues());
        }
      };

  @EventHandler
  public void onPlayerFall(PlayerMoveEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null) {
      return;
    }
    Integer deathFloor = lobby.getMap().getDeathFloor();
    if (deathFloor == null) {
      return;
    }
    if (player.getLocation().getY() < deathFloor) {
      Match<?> match = lobby.getMatch();
      if (match != null) {
        match.handleDeathFloorFall(player);
      }
    }
  }

  @EventHandler
  public void onBlockPlace(BlockPlaceEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }
    Match<?> match = lobby.getMatch();

    // Delegate to Match, which will delegate to BuildingComponent if present
    if (!match.handleBlockPlace(player, event.getBlock())) {
      event.setCancelled(true);
    } else {
      // Record block place stat
      match.getContext()
          .<MatchStatsComponent<?>>getComponent("match_stats")
          .ifPresent(stats -> stats.recordBlockPlace(player));
    }
  }

  @EventHandler
  public void onBlockBreak(BlockBreakEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }
    event.setDropItems(false);
    Block block = event.getBlock();
    Match<?> match = lobby.getMatch();

    // Allow breaking destructible decorations (grass, flowers, etc.)
    if (DESTRUCTIBLE_DECORATION.contains(block.getType())) {
      return; // Allow breaking
    }

    // Delegate to Match, which will delegate to BuildingComponent if present
    if (!match.handleBlockBreak(player, block)) {
      event.setCancelled(true);
    } else {
      // Record block break stat
      match.getContext()
          .<MatchStatsComponent<?>>getComponent("match_stats")
          .ifPresent(stats -> stats.recordBlockBreak(player));
    }
  }

  @EventHandler
  public void onPlayerQuit(PlayerQuitEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }

    Match<?> match = lobby.getMatch();
    match
        .getContext()
        .<FlagComponent<?, ?>>getComponent("flag")
        .ifPresent(flagComponent -> flagComponent.dropFlag(player));
  }

  @EventHandler
  public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }

    Match<?> match = lobby.getMatch();
    match
        .getContext()
        .<FlagComponent<?, ?>>getComponent("flag")
        .ifPresent(flagComponent -> flagComponent.dropFlag(player));
  }

  @EventHandler
  public void onEntityDamage(EntityDamageEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }

    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }

    // Schedule health update for next tick after damage is applied
    Bukkit.getScheduler()
        .runTask(
            me.mortaldev.crusaders.Main.getInstance(),
            () -> {
              Match<?> match = lobby.getMatch();
              if (match != null) {
                match
                    .getContext()
                    .<TeamComponent<?, ?>>getComponent("team")
                    .ifPresent(teamComponent -> teamComponent.updatePlayerHealthDisplay(player, lobby));
              }
            });
  }

  @EventHandler
  public void onEntityRegainHealth(EntityRegainHealthEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }

    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }

    // Schedule health update for next tick after health is regained
    Bukkit.getScheduler()
        .runTask(
            me.mortaldev.crusaders.Main.getInstance(),
            () -> {
              Match<?> match = lobby.getMatch();
              if (match != null) {
                match
                    .getContext()
                    .<TeamComponent<?, ?>>getComponent("team")
                    .ifPresent(teamComponent -> teamComponent.updatePlayerHealthDisplay(player, lobby));
              }
            });
  }

  @EventHandler
  public void onPlayerRespawn(PlayerRespawnEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }

    // Schedule health update for next tick after respawn
    Bukkit.getScheduler()
        .runTask(
            me.mortaldev.crusaders.Main.getInstance(),
            () -> {
              Match<?> match = lobby.getMatch();
              if (match != null) {
                match
                    .getContext()
                    .<TeamComponent<?, ?>>getComponent("team")
                    .ifPresent(teamComponent -> teamComponent.updatePlayerHealthDisplay(player, lobby));
              }
            });
  }
}
