package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Optional;
import java.util.Set;

public class AntiGravityUltimate extends Ultimate {

  protected AntiGravityUltimate() {
    super(
        "anti-grav",
        "Anti-Gravity",
        "Lift up your enemies for 3 seconds!",
        ItemsAdderAPI.getCustomStack("bubble_item", Material.BUBBLE_CORAL));
  }

  @Override
  public void execute(PlayerInteractEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    Optional<TeamComponent<?, ?>> teamOptional = lobby.getMatch().getContext().getComponent("team");
    if (teamOptional.isEmpty()) {
      return;
    }
    TeamComponent<?, ?> teamComponent = teamOptional.get();
    Set<Player> enemyPlayers = teamComponent.getEnemyPlayers(player);

    // Play activation sound to all players in lobby
    for (Player lobbyPlayer : lobby.getWorld().getPlayers()) {
      lobbyPlayer.playSound(lobbyPlayer.getLocation(), Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 1.0f, 1.2f);
    }

    for (Player enemyPlayer : enemyPlayers) {
      PotionEffect potionEffect = new PotionEffect(PotionEffectType.LEVITATION, 3*20, 0, false, false);
      enemyPlayer.addPotionEffect(potionEffect);

      // Play individual levitation sound
      enemyPlayer.playSound(enemyPlayer.getLocation(), Sound.ENTITY_BAT_TAKEOFF, 0.8f, 0.8f);

      // Start bubble particle animation for duration
      startBubbleAnimation(enemyPlayer, 3 * 20);
    }
  }

  private void startBubbleAnimation(Player player, int durationTicks) {
    new BukkitRunnable() {
      int ticksElapsed = 0;

      @Override
      public void run() {
        if (ticksElapsed >= durationTicks || !player.isOnline()) {
          // Play deactivation sound
          if (player.isOnline()) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_SPLASH, 0.6f, 1.3f);
          }
          this.cancel(); // Cancel the task
          return;
        }

        // Spawn bubble particles around player
        Location loc = player.getLocation().add(0, 1, 0);
        player.getWorld().spawnParticle(
            Particle.BUBBLE_POP,
            loc,
            8,
            0.4,
            0.5,
            0.4,
            0.1
        );

        ticksElapsed += 5;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 5L); // Every 5 ticks
  }
}
