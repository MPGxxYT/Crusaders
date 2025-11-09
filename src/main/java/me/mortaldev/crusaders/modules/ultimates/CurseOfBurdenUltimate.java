package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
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

public class CurseOfBurdenUltimate extends Ultimate {

  protected CurseOfBurdenUltimate() {
    super("curse_of_burden", "Curse of Burden", "Slow your enemies for 5 seconds", Material.ANVIL);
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

    // Play activation sound to all players in lobby - heavy anvil/chain sound
    for (Player lobbyPlayer : lobby.getWorld().getPlayers()) {
      lobbyPlayer.playSound(lobbyPlayer.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.8f, 0.6f);
    }

    for (Player enemyPlayer : enemyPlayers) {
      PotionEffect potionEffect = new PotionEffect(PotionEffectType.SLOWNESS, 5*20, 2, false, false);
      enemyPlayer.addPotionEffect(potionEffect);

      // Play individual chain sound
      enemyPlayer.playSound(enemyPlayer.getLocation(), Sound.ITEM_ARMOR_EQUIP_CHAIN, 1.0f, 0.7f);

      // Initial burst of dark particles
      Location loc = enemyPlayer.getLocation().add(0, 1, 0);
      enemyPlayer.getWorld().spawnParticle(
          Particle.SMOKE,
          loc,
          30,
          0.4,
          0.5,
          0.4,
          0.05
      );

      // Start chain/burden particle animation for duration
      startBurdenAnimation(enemyPlayer, 5 * 20);
    }
  }

  private void startBurdenAnimation(Player player, int durationTicks) {
    new BukkitRunnable() {
      int ticksElapsed = 0;

      @Override
      public void run() {
        if (ticksElapsed >= durationTicks || !player.isOnline()) {
          // Play deactivation sound - chains breaking
          if (player.isOnline()) {
            player.playSound(player.getLocation(), Sound.ENTITY_IRON_GOLEM_DEATH, 0.4f, 1.5f);
          }
          this.cancel(); // Cancel the task
          return;
        }

        // Spawn dark particles at feet (chains on ground)
        Location loc = player.getLocation();
        player.getWorld().spawnParticle(
            Particle.SMOKE,
            loc.clone().add(0, 0.1, 0),
            4,
            0.3,
            0.1,
            0.3,
            0.01
        );

        ticksElapsed += 10;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 10L); // Every 10 ticks
  }
}
