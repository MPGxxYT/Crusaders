package me.mortaldev.crusaders.listeners;

import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

//Used to disable, deny or silence any normal mc stuff we dont want. Like achievements for example
public class DenyListener implements Listener {

  @EventHandler
  public void onAdvancementDone(PlayerAdvancementDoneEvent event) {
    event.getPlayer().getAdvancementProgress(event.getAdvancement()).revokeCriteria("impossible");
    if (event.getAdvancement().getDisplay() != null) {
      event.message(Component.empty());
    }
  }

  @EventHandler
  public void onJoin(PlayerJoinEvent event) {
    event.joinMessage(Component.empty());
    Location spawn = MainDataCRUD.getInstance().get().getSpawn();
    spawn.getWorld().sendMessage(TextUtil.format("&e"+event.getPlayer().getName()+"&7 has entered CTF."));
    event.getPlayer().teleport(spawn);
  }

  @EventHandler
  public void onQuit(PlayerQuitEvent event) {
    event.quitMessage(Component.empty());
    MainDataCRUD.getInstance().get().getSpawnWorld().sendMessage(TextUtil.format("&e"+event.getPlayer().getName()+"&7 left CTF."));
  }

}
