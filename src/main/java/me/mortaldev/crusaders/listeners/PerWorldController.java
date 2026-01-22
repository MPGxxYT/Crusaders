package me.mortaldev.crusaders.listeners;

import io.papermc.paper.event.player.AsyncChatEvent;
import me.mortaldev.crusaders.modules.experience.ExperienceController;
import me.mortaldev.crusaders.modules.main.MainDataCRUD;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class PerWorldController implements Listener {

  private final JavaPlugin plugin;
  private final MainDataCRUD mainDataCRUD;
  private final ExperienceController experienceController;

  public PerWorldController(JavaPlugin plugin, MainDataCRUD mainDataCRUD, ExperienceController experienceController) {
    this.plugin = plugin;
    this.mainDataCRUD = mainDataCRUD;
    this.experienceController = experienceController;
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

    // Experience Control
    experienceController.updateExpBar(joinedPlayer);

    // Disable locator bar globally for all worlds (1.21+)
    for (World world : Bukkit.getWorlds()) {
      world.setGameRule(GameRule.LOCATOR_BAR, false);
    }

    updatePlayerVisibility(joinedPlayer);
  }

  /**
   * Handles tab list visibility when a player changes worlds. This is crucial for updating who can
   * see whom across world boundaries.
   */
  @EventHandler
  public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
    Player changedPlayer = event.getPlayer();
    World world = event.getPlayer().getWorld();
    if (mainDataCRUD.get().getSpawnWorld() == world) {}

    // We need to update visibility for the player who changed worlds,
    // as well as for all other online players in relation to that player.
    experienceController.updateExpBar(changedPlayer);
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
