package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.CapturePointComponentConfig;
import me.mortaldev.crusaders.modules.holos.HoloAPI;
import me.mortaldev.crusaders.modules.holos.Hologram;
import me.mortaldev.crusaders.modules.holos.HologramManager;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitTask;

/**
 * Generic capture point component. Manages capture zones with team ownership, capture progress,
 * visual feedback (glass blocks, particles), and buffs for controlling teams.
 *
 * @param <T> The team enum type
 * @param <C> The match context type
 */
public class CapturePointComponent<T extends Enum<T>, C extends MatchContext>
    extends AbstractMatchComponent<C> {

  private final Class<T> teamClass;
  private final CapturePointComponentConfig config;
  private final Map<String, CapturePoint<T, C>> capturePoints = new ConcurrentHashMap<>();
  private BukkitTask updateTask;
  private final HashMap<CapturePoint<T, C>, Hologram> holograms = new HashMap<>();

  // Team data providers
  private Function<T, Color> teamColorProvider;
  private Function<T, String> teamNameProvider;
  private Function<T, String> teamColorCodeProvider;
  private Function<Player, T> playerTeamProvider;
  private Function<T, Set<Player>> teamPlayersProvider;
  private Function<Player, Boolean> spectatorCheckProvider;

  // Callbacks
  private BiConsumer<T, CapturePoint<T, C>> captureCallback;
  private Consumer<T> clearCallback;

  public CapturePointComponent(Class<T> teamClass, CapturePointComponentConfig config) {
    this.teamClass = teamClass;
    this.config = config;
  }

  public HashMap<CapturePoint<T, C>, Hologram> getHolograms() {
    return holograms;
  }

  public Hologram getHologramByPoint(CapturePoint<T, C> point) {
    return holograms.get(point);
  }

  @Override
  public String getComponentId() {
    return "capturepoint";
  }

  @Override
  public void initialize(C context) {
    // Initialization handled in start()
  }

  @Override
  public void start(C context) {
    // Start update task - runs every tick (20 TPS) for smooth animations
    updateTask =
        Bukkit.getScheduler()
            .runTaskTimer(
                Main.getInstance(),
                () -> {
                  for (CapturePoint<T, C> point : capturePoints.values()) {
                    point.tick(context);
                  }
                },
                0L,
                1L); // Update every tick
  }

  @Override
  public void end(C context) {
    // Cancel update task
    if (updateTask != null) {
      updateTask.cancel();
      updateTask = null;
    }

    // Cleanup all capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.cleanup();
      Hologram remove = holograms.remove(point);
      if (remove != null) {
        HoloAPI.despawn(remove);
      }
    }
  }

  @Override
  public void cleanup(C context) {
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.cleanup();
      Hologram remove = holograms.remove(point);
      if (remove != null) {
        HoloAPI.despawn(remove);
      }
    }
    capturePoints.clear();
  }

  // ========== Capture Point Management ==========

  /**
   * Registers a new capture point.
   *
   * @param id Unique ID for the capture point
   * @param center Center location of the capture zone
   * @param radius Capture radius in blocks
   * @param captureTime Time in seconds to capture
   * @param buff Potion effect to apply to controlling team
   */
  public void registerCapturePoint(
      String id, Location center, double radius, int captureTime, PotionEffect buff) {
    CapturePoint<T, C> point = new CapturePoint<>(id, center, buff, teamClass);

    // Inject all providers into the capture point
    point.setTeamColorProvider(teamColorProvider);
    point.setTeamNameProvider(teamNameProvider);
    point.setTeamColorCodeProvider(teamColorCodeProvider);
    point.setPlayerTeamProvider(playerTeamProvider);
    point.setTeamPlayersProvider(teamPlayersProvider);
    point.setSpectatorCheckProvider(spectatorCheckProvider);

    // Inject callbacks
    point.setCaptureCallback(captureCallback);
    point.setClearCallback(clearCallback);

    capturePoints.put(id, point);
    Location holoCenter = center.clone().toCenterLocation().add(0, 5, 0);
    Hologram hologram =
        HoloAPI.create(center.getWorld().getName() + "_capture_point_" + point.getId())
            .at(holoCenter)
            .addImage(point.getBuffNameFormatted() + "_perk_neutral")
            .scale(1.5f)
            .build();
    HologramManager.getInstance().spawn(hologram);
    holograms.put(point, hologram);
    Main.debugLog(
        "Registered capture point '"
            + id
            + "' at "
            + formatLocation(center)
            + " with radius "
            + radius
            + " - Providers: teamColor="
            + (teamColorProvider != null)
            + ", playerTeam="
            + (playerTeamProvider != null));
  }

  /**
   * Gets a capture point by ID.
   *
   * @param id The capture point ID
   * @return The capture point, or null if not found
   */
  public CapturePoint<T, C> getCapturePoint(String id) {
    return capturePoints.get(id);
  }

  /**
   * Gets all capture points.
   *
   * @return Collection of all capture points
   */
  public Collection<CapturePoint<T, C>> getAllCapturePoints() {
    return new ArrayList<>(capturePoints.values());
  }

  // ========== Callbacks ==========

  public void setCaptureCallback(BiConsumer<T, CapturePoint<T, C>> callback) {
    this.captureCallback = callback;
    // Update existing capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.setCaptureCallback(callback);
    }
  }

  public void setClearCallback(Consumer<T> callback) {
    this.clearCallback = callback;
    // Update existing capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.setClearCallback(callback);
    }
  }

  // ========== Team Data Providers ==========

  public void setTeamColorProvider(Function<T, Color> provider) {
    this.teamColorProvider = provider;
    // Update existing capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.setTeamColorProvider(provider);
    }
  }

  public void setTeamNameProvider(Function<T, String> provider) {
    this.teamNameProvider = provider;
    // Update existing capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.setTeamNameProvider(provider);
    }
  }

  public void setTeamColorCodeProvider(Function<T, String> provider) {
    this.teamColorCodeProvider = provider;
    // Update existing capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.setTeamColorCodeProvider(provider);
    }
  }

  public void setPlayerTeamProvider(Function<Player, T> provider) {
    this.playerTeamProvider = provider;
    // Update existing capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.setPlayerTeamProvider(provider);
    }
  }

  public void setTeamPlayersProvider(Function<T, Set<Player>> provider) {
    this.teamPlayersProvider = provider;
    // Update existing capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.setTeamPlayersProvider(provider);
    }
  }

  public void setSpectatorCheckProvider(Function<Player, Boolean> provider) {
    this.spectatorCheckProvider = provider;
    // Update existing capture points
    for (CapturePoint<T, C> point : capturePoints.values()) {
      point.setSpectatorCheckProvider(provider);
    }
  }

  // ========== Helper Methods ==========

  private String formatLocation(Location loc) {
    return String.format("(%d, %d, %d)", (int) loc.getX(), (int) loc.getY(), (int) loc.getZ());
  }
}
