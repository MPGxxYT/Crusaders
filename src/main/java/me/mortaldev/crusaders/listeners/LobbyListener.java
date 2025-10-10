package me.mortaldev.crusaders.listeners;

import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class LobbyListener implements Listener {

  /**
   * Handles players joining and leaving lobbies when they change worlds. - If a player leaves a
   * world associated with a lobby, they are removed from that lobby. - If a player enters a world
   * associated with a lobby, they are added to that lobby.
   *
   * @param event The world change event.
   */
  @EventHandler
  public void onWorldChange(PlayerChangedWorldEvent event) {
    Player player = event.getPlayer();
    World fromWorld = event.getFrom();
    World toWorld = player.getWorld();

    // Find the lobby associated with the world the player is leaving.
    LobbyManager.getInstance()
        .getLobbyByWorld(fromWorld)
        .ifPresent(
            lobby -> lobby.leave(player));
    // Find the lobby associated with the world the player is entering.
    LobbyManager.getInstance()
        .getLobbyByWorld(toWorld)
        .ifPresent(
            lobby -> {
              if (!lobby.getPlayers().contains(player)) {
                lobby.join(player);
              }
            });
  }

  /**
   * Precautionary check for when a player quits the game. If they are in a lobby when they
   * disconnect, this ensures they are removed from it.
   *
   * @param event The player quit event.
   */
  @EventHandler
  public void onPlayerQuit(PlayerQuitEvent event) {
    Player player = event.getPlayer();
    World world = player.getWorld();

    // Find the lobby associated with the world the player was in and leave it.
    LobbyManager.getInstance().getLobbyByWorld(world).ifPresent(lobby -> lobby.leave(player));
  }
}
