package me.mortaldev.crusaders.commands.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;

@CommandAlias("broadcast||bc")
@CommandPermission("crusader.admin")
public class BroadcastCommand extends BaseCommand {

  @Default
  public void onDefault(String string) {
    Bukkit.getOnlinePlayers()
        .forEach(
            player1 -> player1.sendMessage(TextUtil.format(string)));
  }
}
