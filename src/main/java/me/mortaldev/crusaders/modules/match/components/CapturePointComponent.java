package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

/**
 * Generic capture point component. Manages capture zones with team ownership, capture progress, and
 * buffs for controlling teams.
 *
 * @param <T> The team enum type
 */
public class CapturePointComponent<T extends Enum<T>> extends AbstractMatchComponent<MatchContext> {

  private final Class<T> teamClass;
  private final Map<String, CapturePoint<T>> capturePoints = new ConcurrentHashMap<>();
  private final Map<UUID, T> playerTeams = new ConcurrentHashMap<>();
  private BukkitTask updateTask;

  private CaptureCallback<T> captureCallback;
  private LostCallback<T> lostCallback;
  private ProgressCallback<T> progressCallback;

  public CapturePointComponent(Class<T> teamClass) {
    this.teamClass = teamClass;
  }

  @Override
  public String getComponentId() {
    return "capturepoint";
  }

  @Override
  public void initialize(MatchContext context) {
    // Load capture points from context data if available
  }

  @Override
  public void start(MatchContext context) {
    // Start update task to check capture progress
    updateTask =
        Bukkit.getScheduler()
            .runTaskTimer(
                Main.getInstance(),
                () -> {
                  for (CapturePoint<T> point : capturePoints.values()) {
                    updateCapturePoint(point);
                  }
                },
                0L,
                20L); // Update every second
  }

  @Override
  public void end(MatchContext context) {
    // Cancel update task
    if (updateTask != null) {
      updateTask.cancel();
      updateTask = null;
    }

    // Remove all buffs
    for (CapturePoint<T> point : capturePoints.values()) {
      removeCaptureBuffs(point);
    }
  }

  @Override
  public void cleanup(MatchContext context) {
    capturePoints.clear();
    playerTeams.clear();
  }

  // ========== Capture Point Management ==========

  /**
   * Registers a new capture point.
   *
   * @param id Unique ID for the capture point
   * @param center Center location of the capture zone
   * @param radius Capture radius in blocks
   * @param captureTime Time in seconds to capture
   * @param buffs Potion effects to apply to controlling team
   */
  public void registerCapturePoint(
      String id, Location center, double radius, int captureTime, List<PotionEffect> buffs) {
    CapturePoint<T> point = new CapturePoint<>(id, center, radius, captureTime, buffs);
    capturePoints.put(id, point);
    Main.log(
        "Registered capture point '"
            + id
            + "' at "
            + formatLocation(center)
            + " with radius "
            + radius);
  }

  /**
   * Removes a capture point.
   *
   * @param id The capture point ID
   */
  public void removeCapturePoint(String id) {
    CapturePoint<T> point = capturePoints.remove(id);
    if (point != null) {
      removeCaptureBuffs(point);
    }
  }

  /**
   * Gets a capture point by ID.
   *
   * @param id The capture point ID
   * @return The capture point, or null if not found
   */
  public CapturePoint<T> getCapturePoint(String id) {
    return capturePoints.get(id);
  }

  /**
   * Gets all capture points.
   *
   * @return Collection of all capture points
   */
  public Collection<CapturePoint<T>> getAllCapturePoints() {
    return new ArrayList<>(capturePoints.values());
  }

  // ========== Capture Logic ==========

  /**
   * Updates capture progress for a capture point.
   *
   * @param point The capture point to update
   */
  private void updateCapturePoint(CapturePoint<T> point) {
    // Count players from each team in the zone
    Map<T, Integer> teamCounts = new EnumMap<>(teamClass);
    for (T team : teamClass.getEnumConstants()) {
      teamCounts.put(team, 0);
    }

    for (Player player : Bukkit.getOnlinePlayers()) {
      if (isPlayerInCaptureZone(player, point)) {
        T team = playerTeams.get(player.getUniqueId());
        if (team != null) {
          teamCounts.put(team, teamCounts.get(team) + 1);
        }
      }
    }

    // Determine which team is capturing (only one team present)
    T capturingTeam = null;
    int totalPlayers = 0;
    for (Map.Entry<T, Integer> entry : teamCounts.entrySet()) {
      int count = entry.getValue();
      if (count > 0) {
        totalPlayers += count;
        if (capturingTeam == null) {
          capturingTeam = entry.getKey();
        } else {
          // Multiple teams present, contested
          capturingTeam = null;
          break;
        }
      }
    }

    // Update capture progress
    if (capturingTeam != null && point.getControllingTeam() != capturingTeam) {
      // Capturing
      point.incrementProgress();

      // Notify progress callback
      if (progressCallback != null) {
        progressCallback.onCaptureProgress(point.getId(), capturingTeam, point.getCaptureProgress());
      }

      // Check if captured
      if (point.getCaptureProgress() >= point.getCaptureTime()) {
        T previousTeam = point.getControllingTeam();
        point.setControllingTeam(capturingTeam);
        point.resetProgress();

        // Remove old buffs
        if (previousTeam != null) {
          removeCaptureBuffs(point);
        }

        // Notify capture callback
        if (captureCallback != null) {
          captureCallback.onCapture(point.getId(), capturingTeam, previousTeam);
        }

        Main.log("Capture point '" + point.getId() + "' captured by " + capturingTeam.name());
      }
    } else if (point.getCaptureProgress() > 0 && capturingTeam == null) {
      // Decay progress when contested or empty
      point.decrementProgress();
    }

    // Apply buffs to controlling team players in zone
    applyCaptureBuffs(point);
  }

  /**
   * Checks if a player is within a capture zone.
   *
   * @param player The player
   * @param point The capture point
   * @return true if player is in the zone
   */
  private boolean isPlayerInCaptureZone(Player player, CapturePoint<T> point) {
    Location playerLoc = player.getLocation();
    Location center = point.getCenter();

    if (!playerLoc.getWorld().equals(center.getWorld())) {
      return false;
    }

    return playerLoc.distanceSquared(center) <= point.getRadius() * point.getRadius();
  }

  /**
   * Applies capture buffs to players of the controlling team in the zone.
   *
   * @param point The capture point
   */
  private void applyCaptureBuffs(CapturePoint<T> point) {
    T controllingTeam = point.getControllingTeam();
    if (controllingTeam == null) {
      return;
    }

    for (Player player : Bukkit.getOnlinePlayers()) {
      T playerTeam = playerTeams.get(player.getUniqueId());
      if (playerTeam == controllingTeam && isPlayerInCaptureZone(player, point)) {
        for (PotionEffect effect : point.getBuffs()) {
          player.addPotionEffect(effect);
        }
      }
    }
  }

  /**
   * Removes capture buffs from all players.
   *
   * @param point The capture point
   */
  private void removeCaptureBuffs(CapturePoint<T> point) {
    for (Player player : Bukkit.getOnlinePlayers()) {
      for (PotionEffect effect : point.getBuffs()) {
        player.removePotionEffect(effect.getType());
      }
    }
  }

  // ========== Team API ==========

  /**
   * Sets the team for a player.
   *
   * @param player The player
   * @param team The team
   */
  public void setPlayerTeam(Player player, T team) {
    playerTeams.put(player.getUniqueId(), team);
  }

  // ========== Callbacks ==========

  /**
   * Sets the callback for when a capture point is captured.
   *
   * @param callback The callback
   */
  public void setCaptureCallback(CaptureCallback<T> callback) {
    this.captureCallback = callback;
  }

  /**
   * Sets the callback for when a capture point is lost.
   *
   * @param callback The callback
   */
  public void setLostCallback(LostCallback<T> callback) {
    this.lostCallback = callback;
  }

  /**
   * Sets the callback for capture progress updates.
   *
   * @param callback The callback
   */
  public void setProgressCallback(ProgressCallback<T> callback) {
    this.progressCallback = callback;
  }

  // ========== Callback Interfaces ==========

  /** Callback for when a capture point is captured. */
  @FunctionalInterface
  public interface CaptureCallback<T> {
    void onCapture(String pointId, T capturingTeam, T previousTeam);
  }

  /** Callback for when a capture point is lost. */
  @FunctionalInterface
  public interface LostCallback<T> {
    void onLost(String pointId, T losingTeam);
  }

  /** Callback for capture progress updates. */
  @FunctionalInterface
  public interface ProgressCallback<T> {
    void onCaptureProgress(String pointId, T capturingTeam, int progress);
  }

  // ========== Helper Classes ==========

  /** Represents a single capture point. */
  public static class CapturePoint<T> {
    private final String id;
    private final Location center;
    private final double radius;
    private final int captureTime;
    private final List<PotionEffect> buffs;

    private T controllingTeam;
    private int captureProgress;

    public CapturePoint(
        String id, Location center, double radius, int captureTime, List<PotionEffect> buffs) {
      this.id = id;
      this.center = center;
      this.radius = radius;
      this.captureTime = captureTime;
      this.buffs = new ArrayList<>(buffs);
      this.captureProgress = 0;
    }

    public String getId() {
      return id;
    }

    public Location getCenter() {
      return center;
    }

    public double getRadius() {
      return radius;
    }

    public int getCaptureTime() {
      return captureTime;
    }

    public List<PotionEffect> getBuffs() {
      return buffs;
    }

    public T getControllingTeam() {
      return controllingTeam;
    }

    public void setControllingTeam(T team) {
      this.controllingTeam = team;
    }

    public int getCaptureProgress() {
      return captureProgress;
    }

    public void incrementProgress() {
      captureProgress = Math.min(captureProgress + 1, captureTime);
    }

    public void decrementProgress() {
      captureProgress = Math.max(captureProgress - 1, 0);
    }

    public void resetProgress() {
      captureProgress = 0;
    }
  }

  // ========== Helper Methods ==========

  private String formatLocation(Location loc) {
    return String.format(
        "(%d, %d, %d)", (int) loc.getX(), (int) loc.getY(), (int) loc.getZ());
  }
}
