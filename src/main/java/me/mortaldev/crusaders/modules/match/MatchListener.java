package me.mortaldev.crusaders.modules.match;

import java.util.HashSet;
import java.util.Set;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.ctf.CTFPVPPhase;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class MatchListener implements Listener {

  public static final Set<Material> DESTRUCTIBLE_DECORATION =
      new HashSet<>() {
        {
          add(Material.TALL_GRASS);
          add(Material.SHORT_GRASS);
          add(Material.LARGE_FERN);
          add(Material.SNOW);
          add(Material.DEAD_BUSH);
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
      IMatch<?> iMatch = lobby.getiMatch();
      if (iMatch != null) {
        if (!iMatch.isAllowPVP() || iMatch.isPlayerDead(player)) {
          player.teleport(iMatch.getPlayerSpawn(player));
        } else {
          player.setHealth(0);
        }
      }
    }
  }

  @EventHandler
  public void onBlockPlace(BlockPlaceEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getiMatch() == null) {
      return;
    }
    IMatch<?> match = lobby.getiMatch();
    Material placedType = event.getBlock().getType();

    if (match.getPlaceableBlockTypes().contains(placedType)) {
      match.addPlacedBlock(event.getBlock());
    } else {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onBlockBreak(BlockBreakEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getiMatch() == null) {
      return;
    }
    event.setDropItems(false);
    Block block = event.getBlock();
    IMatch<?> match = lobby.getiMatch();
    if (DESTRUCTIBLE_DECORATION.contains(block.getType()) || match.isPlacedBlock(block)) {
      match.removePlacedBlock(block);
    } else {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onPlayerQuit(PlayerQuitEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getiMatch() == null) {
      return;
    }

    IMatch<?> match = lobby.getiMatch();
    // Check if this is a CTF match with an active PVP phase
    if (match instanceof CTFMatch ctfMatch && ctfMatch.getCurrentPhase() instanceof CTFPVPPhase pvpPhase) {
      pvpPhase.handleFlagHolderDisconnect(player);
    }
  }

  @EventHandler
  public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getiMatch() == null) {
      return;
    }

    IMatch<?> match = lobby.getiMatch();
    // Check if this is a CTF match with an active PVP phase
    if (match instanceof CTFMatch ctfMatch && ctfMatch.getCurrentPhase() instanceof CTFPVPPhase pvpPhase) {
      pvpPhase.handleFlagHolderDisconnect(player);
    }
  }
}
