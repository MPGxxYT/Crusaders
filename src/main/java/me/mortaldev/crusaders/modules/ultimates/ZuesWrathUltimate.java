package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.Optional;

public class ZuesWrathUltimate extends Ultimate {

  protected ZuesWrathUltimate() {
    super(
        "zues_wrath",
        "Zues' Wrath",
        "Strikes lightning at all enemy players for 2.5",
        Material.BLAZE_ROD);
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

    // Activation particle burst around caster
    Location casterLoc = player.getLocation().add(0, 2, 0);
    player.getWorld().spawnParticle(
        Particle.ELECTRIC_SPARK,
        casterLoc,
        50,
        0.5,
        0.5,
        0.5,
        0.3
    );

    player
        .getWorld()
        .playSound(
            player.getLocation(), Sound.BLOCK_CHISELED_BOOKSHELF_INSERT_ENCHANTED, 2.0f, 0.75f);
    for (Player lobbyPlayer : lobby.getWorld().getPlayers()) {
      lobby.getWorld().playSound(lobbyPlayer, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1, 1);
    }
    teamComponent
        .getEnemyPlayers(player)
        .forEach(
            enemy -> {
              // Pre-strike particle warning
              Location enemyLoc = enemy.getLocation().add(0, 3, 0);
              enemy.getWorld().spawnParticle(
                  Particle.ELECTRIC_SPARK,
                  enemyLoc,
                  30,
                  0.3,
                  2.0,
                  0.3,
                  0.1
              );

              enemy.getWorld().strikeLightningEffect(enemy.getLocation());

              // Impact particles
              enemy.getWorld().spawnParticle(
                  Particle.FLASH,
                  enemy.getLocation().add(0, 1, 0),
                  3,
                  0.3,
                  0.5,
                  0.3,
                  0
              );
              enemy.getWorld().spawnParticle(
                  Particle.ELECTRIC_SPARK,
                  enemy.getLocation().add(0, 0.5, 0),
                  40,
                  0.5,
                  0.3,
                  0.5,
                  0.2
              );

              lobby
                  .getWorld()
                  .playSound(
                      enemy.getLocation().clone().add(0, -1, 0),
                      Sound.ENTITY_LIGHTNING_BOLT_IMPACT,
                      1,
                      1);
              enemy.damage(2.5 * 2);
            });
  }
}
