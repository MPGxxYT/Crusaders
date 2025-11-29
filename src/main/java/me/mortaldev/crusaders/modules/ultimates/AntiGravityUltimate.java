package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.UltimateConfig;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFPVPPhase;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class AntiGravityUltimate extends Ultimate {

  protected AntiGravityUltimate() {
    super(
        "anti-grav",
        "Anti-Gravity",
        "Lift up your enemies for 3 seconds!",
        ItemsAdderAPI.getCustomStack("bubble_item", Material.BUBBLE_CORAL));
  }

  @Override
  public String getDescription() {
    return "Lift up your enemies for "
        + UltimateConfig.getInstance().getAntiGravity().getDuration()
        + " seconds!";
  }

  @Override
  public void execute(PlayerInteractEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    World lobbyWorld = lobby.getWorld();

    Optional<TeamComponent<?, ?>> teamOptional = lobby.getMatch().getContext().getComponent("team");
    if (teamOptional.isEmpty()) {
      return;
    }
    TeamComponent<?, ?> teamComponent = teamOptional.get();

    // Get spectator manager to filter out dead/spectating players
    SpectatorCameraManager spectatorManager = getSpectatorManager(lobby);

    // Filter enemy players to only include alive players in the lobby world
    Set<Player> enemyPlayers =
        teamComponent.getEnemyPlayers(player).stream()
            .filter(p -> p.getWorld().equals(lobbyWorld))
            .filter(p -> spectatorManager == null || !spectatorManager.isSpectating(p))
            .collect(Collectors.toSet());

    // Play activation sound to all players in game (getPlayers() already filters by world)
    for (Player lobbyPlayer : lobby.getPlayers()) {
      lobbyPlayer.playSound(
          lobbyPlayer.getLocation(), Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 1.0f, 1.2f);
    }

    int duration = UltimateConfig.getInstance().getAntiGravity().getDuration();

    for (Player enemyPlayer : enemyPlayers) {
      PotionEffect potionEffect =
          new PotionEffect(PotionEffectType.LEVITATION, duration * 20, 0, false, false);
      enemyPlayer.addPotionEffect(potionEffect);

      // Play individual levitation sound
      enemyPlayer.playSound(enemyPlayer.getLocation(), Sound.ENTITY_BAT_TAKEOFF, 0.8f, 0.8f);

      // Start bubble particle animation for duration
      startBubbleAnimation(enemyPlayer, duration * 20, lobbyWorld);
    }
  }

  private void startBubbleAnimation(Player player, int durationTicks, World lobbyWorld) {
    new BukkitRunnable() {
      int ticksElapsed = 0;

      @Override
      public void run() {
        // Cancel if player is offline, not in lobby world, or duration expired
        if (ticksElapsed >= durationTicks
            || !player.isOnline()
            || !player.getWorld().equals(lobbyWorld)) {
          // Play deactivation sound only if player is still in lobby world
          if (player.isOnline() && player.getWorld().equals(lobbyWorld)) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_SPLASH, 0.6f, 1.3f);
          }
          this.cancel(); // Cancel the task
          return;
        }

        // Spawn bubble particles around player
        Location loc = player.getLocation().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.BUBBLE_POP, loc, 8, 0.4, 0.5, 0.4, 0.1);

        ticksElapsed += 5;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 5L); // Every 5 ticks
  }

  /** Gets the SpectatorCameraManager from the current phase if available. */
  private SpectatorCameraManager getSpectatorManager(Lobby lobby) {
    try {
      if (lobby.getMatch() != null
          && lobby.getMatch().getCurrentPhase() instanceof CTFPVPPhase phase) {
        return phase.getSpectatorCameraManager();
      }
    } catch (Exception e) {
      // Silently handle if phase is not CTFPVPPhase
    }
    return null;
  }
}
