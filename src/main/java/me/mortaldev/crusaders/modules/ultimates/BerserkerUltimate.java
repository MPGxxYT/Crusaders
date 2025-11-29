package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.configs.UltimateConfig;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.IMatchComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.ctf.CTFPVPPhase;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.crusaders.utils.Utils;
import org.apache.commons.lang3.math.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.text.NumberFormat;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class BerserkerUltimate extends Ultimate {

  protected BerserkerUltimate() {
    super(
        "berserker",
        "Berserker",
        "Gives your team Strength I for 3 seconds!",
        Material.NETHERITE_AXE);
  }

  @Override
  public String getDescription() {
    return "Gives your team Strength "
        + Utils.toRoman(getAmplifier())
        + " for "
        + getDuration()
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

    // Activation sound and animation
    player.getWorld().playSound(player.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.5f, 0.8f);
    player
        .getWorld()
        .spawnParticle(Particle.EXPLOSION, player.getLocation().add(0, 1, 0), 3, 0.5, 0.5, 0.5, 0);
    player
        .getWorld()
        .spawnParticle(
            Particle.ANGRY_VILLAGER, player.getLocation().add(0, 1, 0), 10, 0.5, 0.5, 0.5, 0);

    PotionEffect potionEffect =
        new PotionEffect(
            PotionEffectType.STRENGTH, getDuration() * 20, getAmplifier(), false, false);

    // Filter team players to only include alive players in the lobby world
    Set<Player> teamPlayers =
        teamComponent.getTeamPlayers(player).stream()
            .filter(p -> p.getWorld().equals(lobbyWorld))
            .filter(p -> spectatorManager == null || !spectatorManager.isSpectating(p))
            .collect(Collectors.toSet());

    // Apply effect to all teammates with activation animations
    teamPlayers.forEach(
        teammate -> {
          teammate.addPotionEffect(potionEffect);
          teammate.playSound(teammate.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.5f);
          teammate
              .getWorld()
              .spawnParticle(
                  Particle.CRIT, teammate.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0);
        });

    // Schedule active effect particles
    JavaPlugin plugin = JavaPlugin.getProvidingPlugin(BerserkerUltimate.class);
    int[] taskId = new int[1];
    taskId[0] =
        Bukkit.getScheduler()
            .scheduleSyncRepeatingTask(
                plugin,
                new Runnable() {
                  int ticks = 0;

                  @Override
                  public void run() {
                    if (ticks >= getDuration() * 20) {
                      Bukkit.getScheduler().cancelTask(taskId[0]);

                      // Deactivation sound and animation - filter by world and spectator status
                      teamComponent.getTeamPlayers(player).stream()
                          .filter(p -> p.getWorld().equals(lobbyWorld))
                          .filter(
                              p -> spectatorManager == null || !spectatorManager.isSpectating(p))
                          .forEach(
                              teammate -> {
                                teammate.playSound(
                                    teammate.getLocation(),
                                    Sound.BLOCK_FIRE_EXTINGUISH,
                                    0.4f,
                                    1.0f);
                                teammate
                                    .getWorld()
                                    .spawnParticle(
                                        Particle.SMOKE,
                                        teammate.getLocation().add(0, 1, 0),
                                        5,
                                        0.3,
                                        0.5,
                                        0.3,
                                        0);
                                teammate.sendActionBar(TextUtil.format("&c&lBerserker has ended."));
                              });
                      return;
                    }

                    // Active effect particles every 10 ticks - filter by world and spectator status
                    if (ticks % 10 == 0) {
                      teamComponent.getTeamPlayers(player).stream()
                          .filter(p -> p.getWorld().equals(lobbyWorld))
                          .filter(
                              p -> spectatorManager == null || !spectatorManager.isSpectating(p))
                          .forEach(
                              teammate -> {
                                teammate
                                    .getWorld()
                                    .spawnParticle(
                                        Particle.ANGRY_VILLAGER,
                                        teammate.getLocation().add(0, 1.5, 0),
                                        2,
                                        0.2,
                                        0.3,
                                        0.2,
                                        0);
                                teammate
                                    .getWorld()
                                    .spawnParticle(
                                        Particle.SWEEP_ATTACK,
                                        teammate.getLocation().add(0, 1, 0),
                                        1,
                                        0,
                                        0,
                                        0,
                                        0);
                                teammate.sendActionBar(
                                    TextUtil.format(
                                        "&c&lBerserker has activated! &7&o(Strength "
                                            + Utils.toRoman(getAmplifier())
                                            + " for "
                                            + getDuration()
                                            + "s)"));
                              });
                    }

                    ticks++;
                  }
                },
                0L,
                1L);
  }

  private static int getDuration() {
    return UltimateConfig.getInstance().getBerserker().getDuration();
  }

  private static int getAmplifier() {
    return UltimateConfig.getInstance().getBerserker().getAmplifier() - 1;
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
