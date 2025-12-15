package me.mortaldev.crusaders.commands.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

@CommandAlias("wtp")
@CommandPermission("crusader.admin")
public class WorldTeleportCommand extends BaseCommand {

  @Default
  @CommandCompletion("@worlds @nothing")
  public void teleport(Player sender, String worldString) {
    if (worldString == null || worldString.isBlank()) {
      sender.sendMessage(TextUtil.format("&cYou must enter a valid world."));
      return;
    }
    World world = Bukkit.getWorld(worldString);
    if (world == null) {
      sender.sendMessage(TextUtil.format("&cWorld &f" + worldString + "&c is not valid."));
      return;
    }
    sender.sendMessage(TextUtil.format("&7Teleporting to world &f" + worldString));
    sender.teleport(world.getSpawnLocation());
  }
}
