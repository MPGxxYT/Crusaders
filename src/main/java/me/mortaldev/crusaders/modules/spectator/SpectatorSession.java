package me.mortaldev.crusaders.modules.spectator;

import java.util.UUID;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Represents a spectator session, encapsulating all state for a spectating player.
 *
 * <p>This class stores all information about a spectator including their type, current camera mode,
 * target player, match being spectated, and saved state for restoration.
 *
 * @param <T> The team type (must extend Enum and implement ITeamData)
 */
public class SpectatorSession<T extends Enum<T> & TeamComponent.ITeamData> {

  // Core session data
  private final UUID spectatorId;
  private final SpectatorType type;
  private final Match<?> match;

  // Camera state
  private CameraMode cameraMode;
  private Player currentTarget;

  // Team restriction (for DEAD_PLAYER type)
  private T playerTeam; // Properly typed team for DEAD_PLAYER restrictions

  // Respawn timer (for DEAD_PLAYER type)
  private Long respawnTime; // System.currentTimeMillis() when player should respawn

  // Saved player state (for restoration)
  private Location savedLocation;
  private GameMode savedGameMode;
  private int savedHeldSlot;
  private ItemStack[] savedInventory;
  private ItemStack[] savedArmor;
  private boolean savedAllowFlight;
  private boolean savedFlying;

  /**
   * Creates a new spectator session.
   *
   * @param spectatorId The UUID of the spectating player
   * @param type The type of spectator
   * @param match The match being spectated
   */
  public SpectatorSession(UUID spectatorId, SpectatorType type, Match<?> match) {
    this.spectatorId = spectatorId;
    this.type = type;
    this.match = match;
    this.cameraMode = CameraMode.PLAYER_CAM; // Default to player cam
  }

  // ========== Getters ==========

  public UUID getSpectatorId() {
    return spectatorId;
  }

  public SpectatorType getType() {
    return type;
  }

  public Match<?> getMatch() {
    return match;
  }

  public CameraMode getCameraMode() {
    return cameraMode;
  }

  public Player getCurrentTarget() {
    return currentTarget;
  }

  public T getPlayerTeam() {
    return playerTeam;
  }

  public Long getRespawnTime() {
    return respawnTime;
  }

  public Location getSavedLocation() {
    return savedLocation;
  }

  public GameMode getSavedGameMode() {
    return savedGameMode;
  }

  public int getSavedHeldSlot() {
    return savedHeldSlot;
  }

  public ItemStack[] getSavedInventory() {
    return savedInventory;
  }

  public ItemStack[] getSavedArmor() {
    return savedArmor;
  }

  public boolean getSavedAllowFlight() {
    return savedAllowFlight;
  }

  public boolean getSavedFlying() {
    return savedFlying;
  }

  // ========== Setters ==========

  public void setCameraMode(CameraMode cameraMode) {
    this.cameraMode = cameraMode;
  }

  public void setCurrentTarget(Player currentTarget) {
    this.currentTarget = currentTarget;
  }

  public void setPlayerTeam(T playerTeam) {
    this.playerTeam = playerTeam;
  }

  public void setRespawnTime(Long respawnTime) {
    this.respawnTime = respawnTime;
  }

  public void setSavedLocation(Location savedLocation) {
    this.savedLocation = savedLocation;
  }

  public void setSavedGameMode(GameMode savedGameMode) {
    this.savedGameMode = savedGameMode;
  }

  public void setSavedHeldSlot(int savedHeldSlot) {
    this.savedHeldSlot = savedHeldSlot;
  }

  public void setSavedInventory(ItemStack[] savedInventory) {
    this.savedInventory = savedInventory;
  }

  public void setSavedArmor(ItemStack[] savedArmor) {
    this.savedArmor = savedArmor;
  }

  public void setSavedAllowFlight(boolean savedAllowFlight) {
    this.savedAllowFlight = savedAllowFlight;
  }

  public void setSavedFlying(boolean savedFlying) {
    this.savedFlying = savedFlying;
  }

  // ========== Convenience Methods ==========

  /**
   * Checks if this spectator can change their class.
   *
   * @return true if the spectator can change class (DEAD_PLAYER with respawn timer)
   */
  public boolean canChangeClass() {
    return type.canChangeClass() && respawnTime != null;
  }

  /**
   * Checks if this spectator can use free cam mode.
   *
   * @return true if the spectator can use free cam (NON_PARTICIPANT or EXTERNAL)
   */
  public boolean canUseFreeCam() {
    return type.canUseFreeCam();
  }

  /**
   * Checks if this spectator can leave spectator mode early.
   *
   * @return true if the spectator can stop spectating before their respawn timer (not DEAD_PLAYER)
   */
  public boolean canLeaveEarly() {
    return type.canLeaveEarly();
  }

  /**
   * Checks if this spectator has a respawn timer.
   *
   * @return true if the spectator is a DEAD_PLAYER with a respawn timer
   */
  public boolean hasRespawnTimer() {
    return respawnTime != null;
  }

  /**
   * Gets the remaining respawn time in seconds.
   *
   * @return seconds remaining until respawn, or 0 if no respawn timer or time has expired
   */
  public int getRespawnTimeSeconds() {
    if (respawnTime == null) {
      return 0;
    }
    long timeLeft = respawnTime - System.currentTimeMillis();
    return Math.max(0, (int) (timeLeft / 1000));
  }

  /**
   * Checks if the respawn timer has expired.
   *
   * @return true if the respawn time has passed
   */
  public boolean isRespawnTimeExpired() {
    if (respawnTime == null) {
      return false;
    }
    return System.currentTimeMillis() >= respawnTime;
  }

  /**
   * Saves the player's current state for restoration later.
   *
   * @param player The player whose state to save
   */
  public void savePlayerState(Player player) {
    this.savedLocation = player.getLocation().clone();
    this.savedGameMode = player.getGameMode();
    this.savedHeldSlot = player.getInventory().getHeldItemSlot();
    this.savedInventory = player.getInventory().getContents().clone();
    this.savedArmor = player.getInventory().getArmorContents().clone();
    this.savedAllowFlight = player.getAllowFlight();
    this.savedFlying = player.isFlying();
  }

  /**
   * Restores the player's saved state.
   *
   * @param player The player to restore
   */
  public void restorePlayerState(Player player) {
    if (savedGameMode != null) {
      player.setGameMode(savedGameMode);
    }
    if (savedInventory != null) {
      player.getInventory().setContents(savedInventory);
    }
    if (savedArmor != null) {
      player.getInventory().setArmorContents(savedArmor);
    }
    if (savedHeldSlot >= 0 && savedHeldSlot < 9) {
      player.getInventory().setHeldItemSlot(savedHeldSlot);
    }
    player.setAllowFlight(savedAllowFlight);
    player.setFlying(savedFlying);
  }

  @Override
  public String toString() {
    return "SpectatorSession{"
        + "spectatorId="
        + spectatorId
        + ", type="
        + type
        + ", cameraMode="
        + cameraMode
        + ", currentTarget="
        + (currentTarget != null ? currentTarget.getName() : "none")
        + ", match="
        + match.getLobby().getId()
        + '}';
  }
}
