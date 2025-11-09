package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.IMatchComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Optional;
import java.util.Set;

public class BerserkerUltimate extends Ultimate {

  protected BerserkerUltimate() {
    super(
        "berserker",
        "Berserker",
        "Gives your team Strength 1 for 3 seconds!",
        Material.NETHERITE_AXE);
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
        new PotionEffect(PotionEffectType.STRENGTH, 3 * 20, 1, false, false);

    // Apply effect to all teammates with activation animations
    teamComponent
        .getTeamPlayers(player)
        .forEach(
            teammate -> {
              teammate.addPotionEffect(potionEffect);
              teammate.playSound(
                  teammate.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.5f);
              teammate
                  .getWorld()
                  .spawnParticle(
                      Particle.CRIT, teammate.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0);
            });

    // Schedule active effect particles (during the 3 seconds)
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
                    if (ticks >= 60) { // 3 seconds = 60 ticks
                      Bukkit.getScheduler().cancelTask(taskId[0]);

                      // Deactivation sound and animation
                      teamComponent
                          .getTeamPlayers(player)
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

                    // Active effect particles every 10 ticks
                    if (ticks % 10 == 0) {
                      teamComponent
                          .getTeamPlayers(player)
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
                                        "&c&lBerserker has activated! &7&o(Strength I for 3s)"));
                              });
                    }

                    ticks++;
                  }
                },
                0L,
                1L);
  }
}
