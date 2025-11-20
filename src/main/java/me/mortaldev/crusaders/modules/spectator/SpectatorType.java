package me.mortaldev.crusaders.modules.spectator;

/**
 * Defines the type of spectator and their permissions/restrictions.
 *
 * <p>Each type has different visibility and camera mode restrictions:
 *
 * <ul>
 *   <li>DEAD_PLAYER: Can only spectate alive teammates, cannot use free cam, can change class
 *   <li>NON_PARTICIPANT: Can spectate any player in the match, can use free cam
 *   <li>EXTERNAL: Can spectate any player in any match, can use free cam, joined from outside
 * </ul>
 */
public enum SpectatorType {
  /**
   * Player who died during a match and is waiting to respawn. Restricted to spectating teammates
   * only to prevent ghosting. Cannot use free cam mode but can change class.
   */
  DEAD_PLAYER("Dead Player", true, false),

  /**
   * Player who joined an ongoing match as a non-participant (not on any team). Can spectate any
   * player and use free cam mode.
   */
  NON_PARTICIPANT("Non-Participant", false, true),

  /**
   * Player spectating from outside the match world (via command). Can spectate any player and use
   * free cam mode. Can leave at any time.
   */
  EXTERNAL("External Spectator", false, true);

  private final String displayName;
  private final boolean canChangeClass;
  private final boolean canUseFreeCam;

  SpectatorType(String displayName, boolean canChangeClass, boolean canUseFreeCam) {
    this.displayName = displayName;
    this.canChangeClass = canChangeClass;
    this.canUseFreeCam = canUseFreeCam;
  }

  public String getDisplayName() {
    return displayName;
  }

  /** Returns true if this spectator type can open the class selection menu. */
  public boolean canChangeClass() {
    return canChangeClass;
  }

  /** Returns true if this spectator type can use free cam mode. */
  public boolean canUseFreeCam() {
    return canUseFreeCam;
  }

  /** Returns true if this spectator type can leave spectator mode early. */
  public boolean canLeaveEarly() {
    return this != DEAD_PLAYER;
  }

  /** Returns true if this spectator type is restricted to teammates only. */
  public boolean isRestrictedToTeammates() {
    return this == DEAD_PLAYER;
  }
}
