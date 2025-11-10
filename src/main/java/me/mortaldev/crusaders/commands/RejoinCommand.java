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
  @Default
  public void rejoin(Player player) {
    // Check if player is already in a lobby
    Lobby currentLobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (currentLobby != null) {
      player.sendMessage(TextUtil.format("&cYou're already in a lobby!"));
      return;
    }

    // Check if player has rejoin data
    if (!RejoinManager.getInstance().canRejoin(player)) {
      player.sendMessage(TextUtil.format("&cYou don't have an active match to rejoin."));
      return;
    }

    // Get rejoin data
    RejoinManager.getInstance()
        .getRejoinData(player)
        .ifPresentOrElse(
            data -> {
              Lobby lobby = data.getLobby();

              // Double-check lobby is still valid
              if (lobby.getMatch() == null || lobby.getMatch().isEnded()) {
                player.sendMessage(TextUtil.format("&cThat match has already ended."));
                RejoinManager.getInstance().clearRejoinData(player);
                return;
              }

              // Rejoin the lobby
              player.sendMessage(TextUtil.format("&aRejoining match..."));
              lobby.rejoin(player, data.getTeam());
              RejoinManager.getInstance().clearRejoinData(player);
            },
            () -> {
              player.sendMessage(TextUtil.format("&cFailed to rejoin match. Please try again."));
            });
  }
}
