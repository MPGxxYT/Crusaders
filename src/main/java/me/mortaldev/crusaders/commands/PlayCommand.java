package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import me.mortaldev.crusaders.menus.PlayMenu;
import me.mortaldev.crusaders.modules.Gamemode;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.entity.Player;

@CommandAlias("play")
public class PlayCommand extends BaseCommand {
  LobbyManager lobbyManager;

  public PlayCommand(LobbyManager lobbyManager) {
    this.lobbyManager = lobbyManager;
  }

  @Default
  public void play(Player player) {
    GUIManager.getInstance().openGUI(new PlayMenu(), player);
  }

  @Subcommand("ctf")
  public void ctf(Player player) {
    lobbyManager.joinLobby(player, Gamemode.CTF);
  }

  @Subcommand("koth")
  public void koth(Player player) {
    lobbyManager.joinLobby(player, Gamemode.KOTH);
  }

  @Subcommand("tdm")
  public void tdm(Player player) {
    lobbyManager.joinLobby(player, Gamemode.TDM);
  }
}
