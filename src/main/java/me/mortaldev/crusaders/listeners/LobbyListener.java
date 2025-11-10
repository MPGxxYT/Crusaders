package me.mortaldev.crusaders.listeners;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.rejoin.RejoinManager;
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
            lobby -> {
              // Check if the lobby has an active match
              if (lobby.getStatus() == LobbyStatus.ACTIVE
                  && lobby.getMatch() != null
                  && !lobby.getMatch().isEnded()) {

                // Get player's team if in a CTF match
                CTFTeam team = null;
                if (lobby.getMatch() instanceof CTFMatch ctfMatch) {
                  TeamComponent<CTFTeam, ?> teamComponent = ctfMatch.getTeamComponent();
                  team = teamComponent.getPlayerTeam(player);
                }

                // Track leaving for rejoin (whether they're disconnecting or going to spawn)
                RejoinManager.getInstance().trackDisconnect(player, lobby, team);
              }

              // Remove player from lobby
              lobby.leave(player);
            });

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
   * disconnect, this ensures they are removed from it. If they disconnect during an active match,
   * their data is saved to allow them to rejoin.
   *
   * @param event The player quit event.
   */
  @EventHandler
  public void onPlayerQuit(PlayerQuitEvent event) {
    Player player = event.getPlayer();
    World world = player.getWorld();

    // Find the lobby associated with the world the player was in
    LobbyManager.getInstance()
        .getLobbyByWorld(world)
        .ifPresent(
            lobby -> {
              // Check if the lobby has an active match
              if (lobby.getStatus() == LobbyStatus.ACTIVE
                  && lobby.getMatch() != null
                  && !lobby.getMatch().isEnded()) {

                // Get player's team if in a CTF match
                CTFTeam team = null;
                if (lobby.getMatch() instanceof CTFMatch ctfMatch) {
                  TeamComponent<CTFTeam, ?> teamComponent = ctfMatch.getTeamComponent();
                  team = teamComponent.getPlayerTeam(player);
                }

                // Track disconnect for rejoin
                RejoinManager.getInstance().trackDisconnect(player, lobby, team);
              }

              // Remove player from lobby
              lobby.leave(player);
            });
  }
}
