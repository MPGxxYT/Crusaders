package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Default;
import me.mortaldev.crusaders.menus.AdminMenu;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.entity.Player;

@CommandAlias(("crusaders"))
public class CrusaderCommand extends BaseCommand {

  @Default
  public void adminMenu(Player player) {
    GUIManager.getInstance().openGUI(new AdminMenu(), player);
  }
}
