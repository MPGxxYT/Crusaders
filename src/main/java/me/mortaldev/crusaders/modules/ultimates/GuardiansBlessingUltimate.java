package me.mortaldev.crusaders.modules.ultimates;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.UltimatesWrapper;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFPVPPhase;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class GuardiansBlessingUltimate extends Ultimate {

  // Track active blessing animations to prevent stacking
  private static final Map<UUID, BukkitTask> activeAnimations = new ConcurrentHashMap<>();

  public GuardiansBlessingUltimate() {
    super(
        "guardians_blessing",
        "Guardian's Blessing",
        "Bless your team with 2 extra hearts.",
        Material.GOLDEN_APPLE);
  }

  @Override
  public String getDescription() {
    return "Supply your team with " + getAbsorptionHearts() + " extra hearts.";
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
    SpectatorManager spectatorManager = SpectatorManager.getInstance();

    // Debug: Log all team players and their worlds
    Set<Player> allTeamPlayers = teamComponent.getTeamPlayers(player);
    Main.info("Guardian's Blessing - Team players before filter: " + allTeamPlayers.size());
    for (Player p : allTeamPlayers) {
      Main.info("  - " + p.getName() + ": world=" + p.getWorld().getName() +
                ", spectating=" + (spectatorManager != null && spectatorManager.isSpectating(p)));
    }

    // Filter team players to only include alive players in the lobby world
    Set<Player> players = allTeamPlayers.stream()
        .filter(p -> p.getWorld().equals(lobbyWorld))
        .filter(p -> spectatorManager == null || !spectatorManager.isSpectating(p))
        .collect(Collectors.toSet());

    Main.info("Guardian's Blessing - Team players after filter: " + players.size());

    if (players.isEmpty()) {
      Main.warn("Guardian's Blessing - No valid players to apply blessing to!");
      Main.warn("  - Player: " + player.getName());
      Main.warn("  - Lobby World: " + lobbyWorld.getName());
      Main.warn("  - Is spectating: " + (spectatorManager != null && spectatorManager.isSpectating(player)));
      player.sendMessage(TextUtil.format("&cCould not apply Guardian's Blessing - no valid teammates!"));
      return;
    }

    // Play activation sound to all players in game (getPlayers() already filters by world)
    for (Player lobbyPlayer : lobby.getPlayers()) {
      lobbyPlayer.playSound(lobbyPlayer.getLocation(), Sound.BLOCK_BELL_USE, 1.0f, 1.5f);
    }

    for (Player playerIteration : players) {
      double absorptionHealth = getAbsorptionHearts() * 2.0;
      Main.info("Setting absorption for " + playerIteration.getName() + " to " + absorptionHealth + " (" + getAbsorptionHearts() + " hearts)");
      playerIteration.setAbsorptionAmount(absorptionHealth);
      Main.info("Absorption set! Current value: " + playerIteration.getAbsorptionAmount());

      // Play individual blessing sound
      playerIteration.playSound(playerIteration.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.8f, 1.8f);

      // Initial golden blessing burst
      Location loc = playerIteration.getLocation().add(0, 0.5, 0);
      playerIteration.getWorld().spawnParticle(
          Particle.TOTEM_OF_UNDYING,
          loc,
          30,
          0.4,
          0.5,
          0.4,
          0.1
      );
      playerIteration.getWorld().spawnParticle(
          Particle.FIREWORK,
          loc,
          15,
          0.3,
          0.5,
          0.3,
          0.05
      );

      // Start protective aura animation
      startBlessingAura(playerIteration, lobbyWorld);
    }
  }

  private void startBlessingAura(Player player, World lobbyWorld) {
    UUID playerId = player.getUniqueId();

    // Cancel existing animation if present (prevent stacking)
    BukkitTask existingTask = activeAnimations.remove(playerId);
    if (existingTask != null) {
      existingTask.cancel();
    }

    // Create a repeating task for continuous aura (runs until absorption is removed)
    BukkitTask task = new BukkitRunnable() {
      int ticksElapsed = 0;

      @Override
      public void run() {
        // Stop if player is offline, not in lobby world, or doesn't have absorption hearts
        if (!player.isOnline()
            || !player.getWorld().equals(lobbyWorld)
            || player.getAbsorptionAmount() <= 0) {
          activeAnimations.remove(playerId);
          this.cancel(); // Cancel the task
          return;
        }

        // Spawn gentle golden particles around player
        Location loc = player.getLocation().add(0, 0.5, 0);
        player.getWorld().spawnParticle(
            Particle.FIREWORK,
            loc,
            2,
            0.4,
            0.5,
            0.4,
            0.01
        );

        // Occasional totem particle
        if (ticksElapsed % 20 == 0) {
          player.getWorld().spawnParticle(
              Particle.TOTEM_OF_UNDYING,
              loc,
              3,
              0.3,
              0.4,
              0.3,
              0.02
          );
        }

        ticksElapsed += 10;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 10L); // Every 10 ticks

    // Track the task
    activeAnimations.put(playerId, task);
  }

  private static int getAbsorptionHearts() {
    return UltimatesWrapper.GuardiansBlessing.absorptionHearts();
  }

}
