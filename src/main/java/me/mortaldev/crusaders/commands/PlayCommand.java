package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Default;
import me.mortaldev.crusaders.menus.PlayMenu;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.entity.Player;

@CommandAlias("play")
public class PlayCommand extends BaseCommand {
  @Default
  public void play(Player player) {
    GUIManager.getInstance().openGUI(new PlayMenu(), player);
  }

}
