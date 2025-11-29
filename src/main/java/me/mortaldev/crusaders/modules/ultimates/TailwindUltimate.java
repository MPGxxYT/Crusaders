package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.UltimateConfig;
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

public class TailwindUltimate extends Ultimate {

  public TailwindUltimate() {
    super("tailwind", "Tailwind", "Bring wind to the feet of your friendlies.", Material.FEATHER);
  }

  private int getDuration() {
    return UltimateConfig.getInstance().getTailwind().getDuration();
  }

  private int getAmplifier() {
    return UltimateConfig.getInstance().getTailwind().getAmplifier() - 1;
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

    // Filter team players to only include alive players in the lobby world
    Set<Player> players = teamComponent.getTeamPlayers(player).stream()
        .filter(p -> p.getWorld().equals(lobbyWorld))
        .filter(p -> spectatorManager == null || !spectatorManager.isSpectating(p))
        .collect(Collectors.toSet());

    // Play wind activation sound to all players in game (getPlayers() already filters by world)
    for (Player lobbyPlayer : lobby.getPlayers()) {
      lobbyPlayer.playSound(lobbyPlayer.getLocation(), Sound.ENTITY_ENDER_DRAGON_FLAP, 0.8f, 1.6f);
    }

    for (Player playerIteration : players) {
      // Save existing speed effect to restore after Tailwind expires
      PotionEffect existingSpeed = playerIteration.getPotionEffect(PotionEffectType.SPEED);
      PotionEffect potionEffect = new PotionEffect(PotionEffectType.SPEED, getDuration(), getAmplifier(), false, false);
      playerIteration.addPotionEffect(potionEffect);

      // Schedule restoration of original speed effect after Tailwind expires
      if (existingSpeed != null) {
        // Determine the base amplifier (without capture point stacking)
        // If the effect has a finite duration (<= 60s), it's likely a capture point buff stacked on a base
        // The base is amplifier - 1 with infinite duration
        // If it's already infinite, it's the base passive itself
        final int baseAmplifier;
        if (existingSpeed.getDuration() <= 20 * 60 && existingSpeed.getAmplifier() > 0) {
          // This is a stacked effect (capture point on top of passive)
          // Restore just the base passive, capture point will re-apply
          baseAmplifier = existingSpeed.getAmplifier() - 1;
        } else {
          // This is the base effect (infinite duration or no stacking)
          baseAmplifier = existingSpeed.getAmplifier();
        }

        Bukkit.getScheduler().runTaskLater(Main.getInstance(), () -> {
          if (!playerIteration.isOnline() || !playerIteration.getWorld().equals(lobbyWorld)) {
            return;
          }

          // Only restore if the current effect is gone or has low duration remaining
          // (meaning Tailwind expired and wasn't refreshed by another source)
          PotionEffect currentSpeed = playerIteration.getPotionEffect(PotionEffectType.SPEED);
          if (currentSpeed == null || (currentSpeed.getDuration() < 20 && currentSpeed.getAmplifier() == 4)) {
            // Restore the base passive with infinite duration
            // The capture point system will re-apply its buff on the next cycle
            PotionEffect restoredEffect = new PotionEffect(
                PotionEffectType.SPEED,
                Integer.MAX_VALUE,
                baseAmplifier,
                false,
                false,
                true
            );
            playerIteration.addPotionEffect(restoredEffect);
          }
        }, getDuration() + 1);
      }

      // Play individual whoosh sound
      playerIteration.playSound(playerIteration.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.7f, 1.5f);

      // Initial wind burst
      Location loc = playerIteration.getLocation().add(0, 0.5, 0);
      playerIteration.getWorld().spawnParticle(
          Particle.CLOUD,
          loc,
          20,
          0.3,
          0.3,
          0.3,
          0.1
      );

      // Start wind trail animation
      startWindTrail(playerIteration, getDuration() * 20, lobbyWorld);
    }
  }

  private void startWindTrail(Player player, int durationTicks, World lobbyWorld) {
    new BukkitRunnable() {
      int ticksElapsed = 0;

      @Override
      public void run() {
        // Cancel if player is offline, not in lobby world, or duration expired
        if (ticksElapsed >= durationTicks || !player.isOnline() || !player.getWorld().equals(lobbyWorld)) {
          this.cancel(); // Cancel the task
          return;
        }

        // Spawn wind particles behind player (at feet level)
        Location loc = player.getLocation().add(0, 0.2, 0);
        player.getWorld().spawnParticle(
            Particle.CLOUD,
            loc,
            3,
            0.2,
            0.1,
            0.2,
            0.02
        );

        // Occasional sweep particle for speed effect
        if (ticksElapsed % 10 == 0) {
          player.getWorld().spawnParticle(
              Particle.SWEEP_ATTACK,
              loc,
              1,
              0,
              0,
              0,
              0
          );
        }

        ticksElapsed += 2;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 2L); // Every 2 ticks for smooth trail
  }

  /**
   * Gets the SpectatorCameraManager from the current phase if available.
   */
  private SpectatorCameraManager getSpectatorManager(Lobby lobby) {
    try {
      if (lobby.getMatch() != null && lobby.getMatch().getCurrentPhase() instanceof CTFPVPPhase phase) {
        return phase.getSpectatorCameraManager();
      }
    } catch (Exception e) {
      // Silently handle if phase is not CTFPVPPhase
    }
    return null;
  }
}
