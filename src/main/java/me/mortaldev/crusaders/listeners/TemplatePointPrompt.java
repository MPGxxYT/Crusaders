package me.mortaldev.crusaders.listeners;

import java.util.HashMap;
import java.util.UUID;
import java.util.function.Consumer;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;

public class TemplatePointPrompt implements Listener {

  private static final HashMap<UUID, Consumer<Location>> prompts = new HashMap<>();
  private static final HashMap<UUID, Integer> timeout = new HashMap<>();

  public static void prompt(Player player, Consumer<Location> consumer) {
    prompts.put(player.getUniqueId(), consumer);
    startTimer(player);
  }

  public static void removePrompt(UUID uuid) {
    prompts.remove(uuid);
    Bukkit.getScheduler().cancelTask(timeout.remove(uuid));
  }

  private static void startTimer(Player player) {
    timeout.put(
        player.getUniqueId(),
        Bukkit.getScheduler()
            .scheduleSyncDelayedTask(
                Main.getInstance(),
                () -> {
                  prompts.remove(player.getUniqueId());
                  player.sendMessage(TextUtil.format("&c&lPrompt timed out."));
                },
                10 * 20L));
  }

  @EventHandler
  public void onInteract(PlayerInteractEvent event) {
    UUID uuid = event.getPlayer().getUniqueId();
    if (!prompts.containsKey(uuid)) {
      return;
    }
    event.setCancelled(true);
    Consumer<Location> locationConsumer = prompts.get(uuid);
    if (event.getClickedBlock() != null) {
      locationConsumer.accept(event.getClickedBlock().getLocation());
      removePrompt(uuid);
    } else {
      locationConsumer.accept(event.getPlayer().getLocation());
      removePrompt(uuid);
    }
  }
}
