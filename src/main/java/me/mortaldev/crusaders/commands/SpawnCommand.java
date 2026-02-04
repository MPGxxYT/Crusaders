package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Subcommand;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.main.MainData;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.spawn.SpawnManager;
import org.bukkit.entity.Player;

@CommandAlias("spawn")
public class SpawnCommand extends BaseCommand {
  private final LobbyManager lobbyManager;
  private final SpawnManager spawnManager;
  private final MainDataCRUD mainDataCRUD;

  public SpawnCommand(
      LobbyManager lobbyManager, SpawnManager spawnManager, MainDataCRUD mainDataCRUD) {
    this.lobbyManager = lobbyManager;
    this.spawnManager = spawnManager;
    this.mainDataCRUD = mainDataCRUD;
  }

  @Default
  public void spawn(Player player) {
    lobbyManager.getLobbyByWorld(player.getWorld()).ifPresent(lobby -> lobby.leave(player));
    spawnManager.teleportSpawn(player);
  }

  @Subcommand("set")
  @CommandPermission("crusaders.admin")
  public void setSpawn(Player player) {
    MainData mainData = mainDataCRUD.get();
    mainData.setSpawn(player.getLocation());
    mainDataCRUD.save(mainData);
    player.sendMessage("Spawn set!");
  }
}
