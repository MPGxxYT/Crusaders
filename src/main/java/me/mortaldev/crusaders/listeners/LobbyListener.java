package me.mortaldev.crusaders.listeners;

import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.core.MatchPhase;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.rejoin.RejoinManager;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class LobbyListener implements Listener {
  
  private final LobbyManager lobbyManager;
  private final RejoinManager rejoinManager;
  private final SpectatorManager spectatorManager;

  public LobbyListener(LobbyManager lobbyManager, RejoinManager rejoinManager, SpectatorManager spectatorManager) {
    this.lobbyManager = lobbyManager;
    this.rejoinManager = rejoinManager;
    this.spectatorManager = spectatorManager;
  }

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
    lobbyManager
        .getLobbyByWorld(fromWorld)
        .ifPresent(
            lobby -> {
              // Check if the lobby has an active match
              if (lobby.getStatus() == LobbyStatus.ACTIVE
                  && lobby.getMatch() != null
                  && !lobby.getMatch().isEnded()) {

                // Get player's team if in a CTF match
                BaseTeams team = null;
                if (lobby.getMatch() instanceof CTFMatch ctfMatch) {
                  TeamComponent<BaseTeams, ?> teamComponent = ctfMatch.getTeamComponent();
                  team = teamComponent.getPlayerTeam(player);
                }

                // Track leaving for rejoin (whether they're disconnecting or going to spawn)
                rejoinManager.trackDisconnect(player, lobby, team);
              }

              // Remove player from lobby
              lobby.leave(player);
            });

    // Find the lobby associated with the world the player is entering.
    lobbyManager
        .getLobbyByWorld(toWorld)
        .ifPresent(
            lobby -> {
              Match<?> match = lobby.getMatch();

              // Check if player is part of this match by looking at team assignment
              // This is more reliable than rejoin data which may be cleared early
              boolean isMatchParticipant = isPlayerInMatch(player, match);

              if (isMatchParticipant) {
                // Player is part of the match (rejoining or already joined)
                if (!lobby.getPlayers().contains(player)) {
                  lobby.join(player);
                }

                // Delegate to the current phase's rejoin handler if match is active
                if (match != null && !match.isEnded()) {
                  MatchPhase<?> currentPhase = match.getCurrentPhase();
                  if (currentPhase != null) {
                    // Use raw types to call the generic method
                    handleRejoinGeneric(currentPhase, player, match);
                  }
                }
              } else {
                // Player is not part of the match - check if match is active
                if (lobby.getStatus() == LobbyStatus.ACTIVE && match != null && !match.isEnded()) {
                  // Start spectating as NON_PARTICIPANT
                  spectatorManager.spectateAsNonParticipant(player, match);
                  player.sendMessage(
                      TextUtil.format(
                          "&7You are now spectating this match. &eF &7for player menu, &7Shift &7to switch players."));
                } else {
                  // Match not active or lobby is open - let them join normally
                  if (!lobby.getPlayers().contains(player)) {
                    lobby.join(player);
                  }
                }
              }
            });
  }

  /**
   * Generic helper to call handlePlayerRejoin on a phase with its matching context type.
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private void handleRejoinGeneric(MatchPhase phase, Player player, Match match) {
    phase.handlePlayerRejoin(player, match.getContext());
  }

  /**
   * Checks if a player is a participant in the match by checking team assignment.
   *
   * @return true if player is on a team in this match
   */
  private boolean isPlayerInMatch(Player player, Match<?> match) {
    if (match == null) {
      return false;
    }

    // For CTF matches, check if player has a team
    if (match instanceof CTFMatch ctfMatch) {
      @SuppressWarnings("unchecked")
      TeamComponent<BaseTeams, ?> teamComponent =
          (TeamComponent<BaseTeams, ?>) ctfMatch.getContext().getComponent("team").orElse(null);
      if (teamComponent != null) {
        return teamComponent.getPlayerTeam(player) != null;
      }
    }

    // Add other match types here as needed

    return false;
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
    lobbyManager
        .getLobbyByWorld(world)
        .ifPresent(
            lobby -> {
              // Check if the lobby has an active match
              if (lobby.getStatus() == LobbyStatus.ACTIVE
                  && lobby.getMatch() != null
                  && !lobby.getMatch().isEnded()) {

                // Get player's team if in a CTF match
                BaseTeams team = null;
                if (lobby.getMatch() instanceof CTFMatch ctfMatch) {
                  TeamComponent<BaseTeams, ?> teamComponent = ctfMatch.getTeamComponent();
                  team = teamComponent.getPlayerTeam(player);
                }

                // Track disconnect for rejoin
                rejoinManager.trackDisconnect(player, lobby, team);
              }

              // Remove player from lobby
              lobby.leave(player);
            });
  }
}
