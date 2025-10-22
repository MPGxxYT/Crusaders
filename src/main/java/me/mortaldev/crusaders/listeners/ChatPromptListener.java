package me.mortaldev.crusaders.listeners;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.HashMap;
import java.util.UUID;
import java.util.function.Consumer;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class ChatPromptListener implements Listener {
  private static final HashMap<String, Integer> scheduledTasks = new HashMap<>();
  private static final HashMap<UUID, Consumer<String>> consumers =
      new HashMap<UUID, Consumer<String>>();

  public static void addConsumer(UUID uuid, Consumer<String> consumer) {
    consumers.put(uuid, consumer);
  }

  public static void removeConsumer(UUID uuid) {
    consumers.remove(uuid);
  }

  public static boolean hasConsumer(UUID uuid) {
    return consumers.containsKey(uuid);
  }

  /**
   * Makes a request to the player for chat input.
   *
   * @param player The player to request input from.
   * @param timeOut The timeout for the request in ticks.
   * @param consumer The consumer to accept the player's chat input.
   */
  public static void makeRequest(Player player, Long timeOut, Consumer<String> consumer) {
    if (hasConsumer(player.getUniqueId())) {
      removeConsumer(player.getUniqueId());
      Bukkit.getScheduler().cancelTask(scheduledTasks.get("task-" + player.getUniqueId()));
    }
    addConsumer(player.getUniqueId(), consumer);
    scheduledTasks.put(
        "task-" + player.getUniqueId(),
        Bukkit.getScheduler()
            .scheduleSyncDelayedTask(
                Main.getInstance(),
                () -> {
                  if (!scheduledTasks.containsKey("task-" + player.getUniqueId())) {
                    return;
                  }
                  player.sendMessage(TextUtil.format("&cRequest timed out."));
                  removeConsumer(player.getUniqueId());
                },
                timeOut));
  }

  @EventHandler
  public void onChat(AsyncChatEvent event) {
    UUID uuid = event.getPlayer().getUniqueId();
    if (consumers.containsKey(uuid)) {
      Bukkit.getScheduler()
          .runTask(
              Main.getInstance(),
              () -> {
                consumers
                    .remove(uuid)
                    .accept(TextUtil.chatComponentToString(event.originalMessage()));
                if (scheduledTasks.containsKey("task-" + uuid)) {
                  Bukkit.getScheduler().cancelTask(scheduledTasks.remove("task-" + uuid));
                }
              });
      event.setCancelled(true);
    }
  }
}
