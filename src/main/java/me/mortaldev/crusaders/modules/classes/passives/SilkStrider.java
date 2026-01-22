package me.mortaldev.crusaders.modules.classes.passives;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SilkStrider extends Passive implements Listen {

  private static class Singleton {
    private static final SilkStrider INSTANCE = new SilkStrider();
  }

  public static SilkStrider getInstance() {
    return Singleton.INSTANCE;
  }

  private static final NamespacedKey MODIFIER_KEY = new NamespacedKey(Main.getInstance(), "silk_strider_movement_speed");

  private final Set<UUID> trackingPlayers = new HashSet<>();
  private final Map<UUID, Boolean> playersInCobweb = new HashMap<>();
  private BukkitTask checkTask;

  private SilkStrider() {}

  @Override
  public void apply(Lobby lobby, Player player) {
    trackingPlayers.add(player.getUniqueId());
    playersInCobweb.put(player.getUniqueId(), false);

    // Start the check task if not already running
    if (checkTask == null || checkTask.isCancelled()) {
      startCheckTask();
    }
  }

  private void startCheckTask() {
    checkTask = Bukkit.getScheduler().runTaskTimer(Main.getInstance(), () -> {
      for (UUID playerId : trackingPlayers) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
          continue;
        }

        // Get lobby to verify they're in a match
        Lobby lobby = Main.getInstance().getServices().lobbyManager().getLobbyByPlayer(player);
        if (lobby == null || lobby.getMatch() == null) {
          continue;
        }

        boolean inCobweb = player.getLocation().getBlock().getType() == Material.COBWEB;
        boolean wasInCobweb = playersInCobweb.getOrDefault(playerId, false);

        if (inCobweb && !wasInCobweb) {
          // Just entered cobweb - add speed modifier
          addSpeedModifier(player);
          playersInCobweb.put(playerId, true);
        } else if (!inCobweb && wasInCobweb) {
          // Just left cobweb - remove speed modifier
          removeSpeedModifier(player);
          playersInCobweb.put(playerId, false);
        }
      }
    }, 0L, 1L); // Check every tick
  }

  private void addSpeedModifier(Player player) {
    AttributeInstance attribute = player.getAttribute(Attribute.MOVEMENT_SPEED);
    if (attribute == null) {
      return;
    }

    // Remove existing modifier if present
    attribute.getModifiers().stream()
        .filter(mod -> mod.getKey().equals(MODIFIER_KEY))
        .forEach(attribute::removeModifier);

    // Add movement speed boost to counteract cobweb slowdown
    // Cobwebs reduce movement by 85%, so we add 0.15 to compensate
    AttributeModifier modifier = new AttributeModifier(
        MODIFIER_KEY,
        0.5,
        AttributeModifier.Operation.ADD_NUMBER
    );

    attribute.addModifier(modifier);
  }

  private void removeSpeedModifier(Player player) {
    AttributeInstance attribute = player.getAttribute(Attribute.MOVEMENT_SPEED);
    if (attribute == null) {
      return;
    }

    // Remove the modifier
    attribute.getModifiers().stream()
        .filter(mod -> mod.getKey().equals(MODIFIER_KEY))
        .forEach(attribute::removeModifier);
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    trackingPlayers.remove(player.getUniqueId());
    playersInCobweb.remove(player.getUniqueId());

    // Remove speed modifier if it's active
    removeSpeedModifier(player);

    // Cancel the task if no players are being tracked
    if (trackingPlayers.isEmpty() && checkTask != null && !checkTask.isCancelled()) {
      checkTask.cancel();
      checkTask = null;
    }
  }

  @Override
  public void cleanup(Lobby lobby) {
    // Remove modifiers from all tracked players
    for (Player player : lobby.getPlayers()) {
      remove(lobby, player);
    }

    trackingPlayers.clear();
    playersInCobweb.clear();

    // Cancel the check task
    if (checkTask != null && !checkTask.isCancelled()) {
      checkTask.cancel();
      checkTask = null;
    }
  }

  @Override
  public String getDefaultName() {
    return "Silk-Strider";
  }

  @Override
  public String getDefaultDescription() {
    return "Immune to cobweb slowness.";
  }
}
