package me.mortaldev.crusaders.listeners;

import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;

// Used to disable, deny or silence any normal mc stuff we dont want. Like achievements for example
public class DenyListener implements Listener {

  @EventHandler
  public void onAdvancementDone(PlayerAdvancementDoneEvent event) {
    event.getPlayer().getAdvancementProgress(event.getAdvancement()).revokeCriteria("impossible");
    if (event.getAdvancement().getDisplay() != null) {
      event.message(Component.empty());
    }
  }

  // SPAWN DAMAGE & TELEPORT
  @EventHandler
  public void onDamage(EntityDamageEvent event) {
    if (!event.getEntityType().equals(EntityType.PLAYER)) {
      return;
    }
    Entity entity = event.getEntity();
    Location spawn = MainDataCRUD.getInstance().get().getSpawn();
    if (!entity.getWorld().equals(spawn.getWorld())) {
      return;
    }
    if (entity.getY() < 0) {
      entity.teleport(spawn);
    }
    event.setCancelled(true);
  }
}
