package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import me.mortaldev.crusaders.menus.spectate.SpectateMenu;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Command for spectating matches and players.
 *
 * <p>Usage:
 *
 * <ul>
 *   <li>/spectate - Opens match selection menu
 *   <li>/spectate {@literal <}player{@literal >} - Spectates a specific player's match
 *   <li>/spectate stop - Stops spectating
 * </ul>
 */
@CommandAlias("spectate||spec")
public class SpectateCommand extends BaseCommand {
  
  private final LobbyManager lobbyManager;
  private final SpectatorManager spectatorManager;

  public SpectateCommand(LobbyManager lobbyManager, SpectatorManager spectatorManager) {
    this.lobbyManager = lobbyManager;
    this.spectatorManager = spectatorManager;
  }

  /**
   * Spectate a specific player.
   *
   * <p>Starts spectating the match that the target player is in.
   */
  @Default
  @CommandCompletion("@allPlayers @nothing")
  public void onSpectatePlayer(Player spectator, OfflinePlayer offlinePlayer) {
    if (!offlinePlayer.isOnline()) {
      spectator.sendMessage(TextUtil.format("&cThat player is not online."));
      return;
    }
    Lobby specLobby = lobbyManager.getLobbyByPlayer(spectator);
    if (specLobby != null) {
      spectator.sendMessage(TextUtil.format("&cYou cannot spectate a match you are already a part of."));
      return;
    }

    Player targetPlayer = offlinePlayer.getPlayer();
    Lobby lobby = lobbyManager.getLobbyByPlayer(targetPlayer);

    if (lobby == null || lobby.getMatch() == null) {
      spectator.sendMessage(TextUtil.format("&cThat player is not currently in a match."));
      return;
    }

    Match<?> match = lobby.getMatch();

    // Check if spectator is already in this match as a participant
    if (lobby.getPlayers().contains(spectator)
        && !spectatorManager.isSpectating(spectator)) {
      spectator.sendMessage(TextUtil.format("&cYou are already in this match!"));
      return;
    }


    spectator.closeInventory();
    spectatorManager.spectateAsExternal(spectator, targetPlayer, 10);
  }

  /**
   * Opens the match selection menu.
   *
   * <p>Displays all active matches that can be spectated.
   */
  @Default
  public void onSpectateMenu(Player player) {
    GUIManager.getInstance().openGUI(new SpectateMenu(new MenuData()), player);
  }

  /**
   * Stops spectating.
   *
   * <p>Only works for NON_PARTICIPANT and EXTERNAL spectators. DEAD_PLAYER must wait for respawn.
   */
  @Subcommand("stop")
  public void onStop(Player player) {
    if (!spectatorManager.isSpectating(player)) {
      player.sendMessage(TextUtil.format("&cYou are not spectating."));
      return;
    }

    var session = spectatorManager.getSession(player);
    if (session != null && !session.canLeaveEarly()) {
      player.sendMessage(TextUtil.format("&cYou must wait until you respawn!"));
      return;
    }

    spectatorManager.stopSpectating(player);
    player.sendMessage(TextUtil.format("&7Stopped spectating."));
  }
}
