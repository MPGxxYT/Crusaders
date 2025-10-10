package me.mortaldev.crusaders.listeners;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import io.papermc.paper.event.player.AsyncChatEvent;

public class PerWorldController implements Listener {

  private final JavaPlugin plugin;

  public PerWorldController(JavaPlugin plugin) {
    this.plugin = plugin;
  }

  /**
   * Handles per-world chat isolation using Paper's modern AsyncChatEvent. It filters the viewers of
   * the chat message, removing any player who is not in the same world as the message sender.
   */
  @EventHandler
  public void onPlayerChat(AsyncChatEvent event) {
    Player sender = event.getPlayer();
    World senderWorld = sender.getWorld();

    // Filter the viewers to only include those in the same world as the sender.
    // This also keeps non-player viewers like the console.
    event
        .viewers()
        .removeIf(
            audience ->
                audience instanceof Player && !((Player) audience).getWorld().equals(senderWorld));
  }

  /**
   * Handles tab list visibility when a player joins the server. It ensures the new player can only
   * see players in their world, and existing players can only see the new player if they are in the
   * same world.
   */
  @EventHandler
  public void onPlayerJoin(PlayerJoinEvent event) {
    Player joinedPlayer = event.getPlayer();
    updatePlayerVisibility(joinedPlayer);
  }

  /**
   * Handles tab list visibility when a player changes worlds. This is crucial for updating who can
   * see whom across world boundaries.
   */
  @EventHandler
  public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
    Player changedPlayer = event.getPlayer();
    // We need to update visibility for the player who changed worlds,
    // as well as for all other online players in relation to that player.
    updatePlayerVisibility(changedPlayer);
  }

  /**
   * A utility method to update the tab list visibility for a specific player in relation to all
   * other online players.
   *
   * @param subject The player whose visibility is being updated.
   */
  private void updatePlayerVisibility(Player subject) {
    World subjectWorld = subject.getWorld();

    for (Player otherPlayer : Bukkit.getOnlinePlayers()) {
      // Don't hide a player from themselves
      if (subject.equals(otherPlayer)) {
        continue;
      }

      World otherWorld = otherPlayer.getWorld();

      if (subjectWorld.equals(otherWorld)) {
        // Players are in the same world, make them visible to each other.
        subject.showPlayer(plugin, otherPlayer);
        otherPlayer.showPlayer(plugin, subject);
      } else {
        // Players are in different worlds, hide them from each other.
        subject.hidePlayer(plugin, otherPlayer);
        otherPlayer.hidePlayer(plugin, subject);
      }
    }
  }
}
