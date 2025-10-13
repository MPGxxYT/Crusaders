package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import org.bukkit.entity.Player;

@CommandAlias("spawn")
public class SpawnCommand extends BaseCommand {

  @Default
  public void spawn(Player player) {
    LobbyManager.getInstance()
        .getLobbyByWorld(player.getWorld())
        .ifPresent(lobby -> lobby.leave(player));
    SpawnManager.getInstance().teleportSpawn(player);
  }

  @Subcommand("set")
  @CommandPermission("crusaders.admin")
  public void setSpawn(Player player) {
    MainDataCRUD.getInstance().get().setSpawn(player.getLocation());
    MainDataCRUD.getInstance().save(MainDataCRUD.getInstance().get());
    player.sendMessage("Spawn set!");
  }
}
