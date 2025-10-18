package me.mortaldev.crusaders.match.ctf;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public class CTFListener implements Listener {

  @EventHandler
  public void onPlayerDeath(PlayerDeathEvent event) {
    Player player = event.getEntity();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }
    event.setCancelled(true);
    event.getDrops().clear();
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              ctfMatch.clearPlayerEffects(player);
              ctfMatch.equipClass(player);
              ctfMatch.spawn(player);
            },
            1L);
  }
}
