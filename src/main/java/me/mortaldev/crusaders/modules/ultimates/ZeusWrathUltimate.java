package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.configs.UltimateConfig;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFPVPPhase;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.Optional;
import java.util.stream.Collectors;

public class ZeusWrathUltimate extends Ultimate {

  protected ZeusWrathUltimate() {
    super(
        "zeus_wrath",
        "Zeus' Wrath",
        "Strikes lightning at all enemy players.",
        Material.BLAZE_ROD);
  }

  private double getDamage(){
    return UltimateConfig.getInstance().getZeusWrath().getDamage();
  }

  @Override
  public String getDescription() {
    return "Strikes lightning at all enemy players for " + getDamage() + " hearts.";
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

    // Play sound to all players in game (getPlayers() already filters by world)
    for (Player lobbyPlayer : lobby.getPlayers()) {
      lobby.getWorld().playSound(lobbyPlayer, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1, 1);
    }

    // Filter enemy players to only include alive players in the lobby world
    teamComponent
        .getEnemyPlayers(player).stream()
        .filter(p -> p.getWorld().equals(lobbyWorld))
        .filter(p -> spectatorManager == null || !spectatorManager.isSpectating(p))
        .collect(Collectors.toSet())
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
              enemy.damage(getDamage() * 2);
            });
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
