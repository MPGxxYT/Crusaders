package me.mortaldev.crusaders.modules.spectator;

/**
 * Defines camera modes available to spectators.
 *
 * <p>Camera modes determine how the spectator views the match:
 *
 * <ul>
 *   <li>PLAYER_CAM: Camera locked to a specific player's perspective
 *   <li>FREE_CAM: Free-flying spectator mode with no restrictions
 * </ul>
 */
public enum CameraMode {
  /**
   * Camera locked to a specific player's perspective. The spectator sees exactly what the target
   * player sees, following their movements and rotations. Uses ProtocolLib camera locking.
   */
  PLAYER_CAM("Player Cam", "Locked to player's view"),

  /**
   * Free-flying spectator mode. The spectator can move freely through the world, including through
   * walls. Uses Minecraft's built-in SPECTATOR gamemode. Not available to DEAD_PLAYER spectators.
   */
  FREE_CAM("Free Cam", "Fly freely around the map");

  private final String displayName;
  private final String description;

  CameraMode(String displayName, String description) {
    this.displayName = displayName;
    this.description = description;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String getDescription() {
    return description;
  }

  /** Returns the opposite camera mode (for toggling). */
  public CameraMode toggle() {
    return this == PLAYER_CAM ? FREE_CAM : PLAYER_CAM;
  }
}
