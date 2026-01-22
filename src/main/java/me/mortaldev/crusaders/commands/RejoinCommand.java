package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Default;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.rejoin.RejoinManager;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.entity.Player;

@CommandAlias("rejoin")
public class RejoinCommand extends BaseCommand {
  
  private final LobbyManager lobbyManager;
  private final RejoinManager rejoinManager;

  public RejoinCommand(LobbyManager lobbyManager, RejoinManager rejoinManager) {
    this.lobbyManager = lobbyManager;
    this.rejoinManager = rejoinManager;
  }

  @Default
  public void rejoin(Player player) {
    // Check if player is already in a lobby
    Lobby currentLobby = lobbyManager.getLobbyByPlayer(player);
    if (currentLobby != null) {
      player.sendMessage(TextUtil.format("&cYou're already in 1a lobby!"));
      return;
    }

    // Check if player has rejoin data
    if (!rejoinManager.canRejoin(player)) {
      player.sendMessage(TextUtil.format("&cYou don't have an active match to rejoin."));
      return;
    }

    // Get rejoin data
    rejoinManager
        .getRejoinData(player)
        .ifPresentOrElse(
            data -> {
              Lobby lobby = data.lobby();

              // Double-check lobby is still valid
              if (lobby.getMatch() == null || lobby.getMatch().isEnded()) {
                player.sendMessage(TextUtil.format("&cThat match has already ended."));
                rejoinManager.clearRejoinData(player);
                return;
              }

              // Rejoin the lobby
              player.sendMessage(TextUtil.format("&aRejoining match..."));
              lobby.rejoin(player, data.team());
              rejoinManager.clearRejoinData(player);
            },
            () -> {
              player.sendMessage(TextUtil.format("&cFailed to rejoin match. Please try again."));
            });
  }
}
