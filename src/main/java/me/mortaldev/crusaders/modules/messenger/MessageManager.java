package me.mortaldev.crusaders.modules.messenger;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.UUID;

public class MessageManager implements Listener {

  private static final String DEFAULT_PREFIX = "&f[&e&lMSG&f]&r";

  private static class Singleton {
    private static final MessageManager INSTANCE = new MessageManager();
  }

  public static MessageManager getInstance() {
    return Singleton.INSTANCE;
  }

  private MessageManager() {}

  private final HashMap<UUID, UUID> replyCache = new HashMap<>();
  private final HashMap<UUID, BukkitTask> replyTimers = new HashMap<>();

  public boolean replyMessage(Player sender, String prefix, String message) {
    if (!replyCache.containsKey(sender.getUniqueId())) {
      sender.sendMessage(TextUtil.format("&cNo one has messaged you recently."));
      return false;
    }
    UUID uuid = replyCache.get(sender.getUniqueId());
    Player receiver = Bukkit.getPlayer(uuid);
    if (receiver == null || !receiver.isOnline()) {
      sender.sendMessage(TextUtil.format("&cThat player is not online."));
      killReplyCache(sender.getUniqueId());
      return false;
    }
    sendMessage(sender, receiver, prefix, message);
    return true;
  }

  public boolean replyMessage(Player sender, String message) {
    return replyMessage(sender, DEFAULT_PREFIX, message);
  }

  public boolean sendMessage(Player sender, Player receiver, String message) {
    return sendMessage(sender, receiver, DEFAULT_PREFIX, message);
  }

  public boolean sendMessage(Player sender, Player receiver, String prefix, String message) {
    if (prefix == null) {
      prefix = DEFAULT_PREFIX;
    }
    if (sender == receiver) {
      sender.sendMessage(TextUtil.format("&cYou cannot message yourself."));
      return false;
    }
    if (!sender.isOnline()) {
      Main.warn("Offline sender. (how is this possible?)");
      return false;
    }
    if (!receiver.isOnline()) {
      sender.sendMessage(TextUtil.format("&c" + receiver.getName() + " is not online."));
      return false;
    }
    // In the future, add staffVanish check to allow fake offline.
    // Also add integration with blocking/ignoring players.

    // receiver: [MSG] from Mortality_: %msg%
    // sender: [MSG] to MortalDev77: %msg%
    receiver.sendMessage(
        TextUtil.format(prefix + "&7 from &e&l" + sender.getName() + "&7:&f " + message));
    sender.sendMessage(
        TextUtil.format(prefix + "&7 to &e&l" + receiver.getName() + "&7:&f " + message));
    addReplyCache(sender, receiver);
    return true;
  }

  private void addReplyCache(Player sender, Player receiver) {
    // Cancel existing timers
    killReplyTimer(sender.getUniqueId());
    killReplyTimer(receiver.getUniqueId());

    // Create separate timers for each player
    BukkitTask senderTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            killReplyCache(sender.getUniqueId());
          }
        }.runTaskLater(Main.getInstance(), 30 * 20L);

    BukkitTask receiverTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            killReplyCache(receiver.getUniqueId());
          }
        }.runTaskLater(Main.getInstance(), 30 * 20L);

    replyTimers.put(sender.getUniqueId(), senderTask);
    replyTimers.put(receiver.getUniqueId(), receiverTask);
    replyCache.put(sender.getUniqueId(), receiver.getUniqueId());
    replyCache.put(receiver.getUniqueId(), sender.getUniqueId());
  }


  public void killReplyTimer(UUID uuid) {
    BukkitTask remove = replyTimers.remove(uuid);
    if (remove != null) {
      remove.cancel();
    }
  }

  private void killReplyCache(UUID uuid) {
    UUID receiver = replyCache.remove(uuid);
    if (receiver == null || !uuid.equals(replyCache.get(receiver))) {
      return;
    }
    replyCache.remove(receiver);
    killReplyTimer(uuid);
    killReplyTimer(receiver);
  }

  @EventHandler
  public void onPlayerQuit(PlayerQuitEvent event) {
    UUID uuid = event.getPlayer().getUniqueId();
    killReplyCache(uuid);
    killReplyTimer(uuid);
  }
}
