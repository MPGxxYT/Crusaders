package me.mortaldev.crusaders.modules.spectator;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import org.bukkit.entity.Player;

/**
 * Utility class for filtering valid spectate targets based on spectator type and restrictions.
 *
 * <p>This class handles the logic for determining which players a spectator can view:
 *
 * <ul>
 *   <li>DEAD_PLAYER: Only alive teammates
 *   <li>NON_PARTICIPANT: All alive players in the match
 *   <li>EXTERNAL: All alive players in the match
 * </ul>
 */
public class TargetFilter {

  /**
   * Gets all valid spectate targets for the given session.
   *
   * @param session The spectator session
   * @return Set of players that can be spectated
   */
  @SuppressWarnings("rawtypes")
  public static Set<Player> getValidTargets(SpectatorSession session) {
    if (session == null || session.getMatch() == null) {
      return Collections.emptySet();
    }

    Match<?> match = session.getMatch();
    SpectatorType type = session.getType();

    return switch (type) {
      case DEAD_PLAYER -> getTeammateTargets(session, match);
      case NON_PARTICIPANT, EXTERNAL -> getAllTargets(match);
    };
  }

  /**
   * Gets valid targets for DEAD_PLAYER - only alive teammates.
   *
   * @param session The spectator session
   * @param match The match being spectated
   * @return Set of alive teammates
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Set<Player> getTeammateTargets(
      SpectatorSession session, Match<?> match) {
    Enum spectatorTeam = session.getPlayerTeam();

    if (spectatorTeam == null) {
      return Collections.emptySet();
    }

    // Get TeamComponent from match context
    TeamComponent teamComponent =
        (TeamComponent)
            match.getContext().getComponent("team").orElse(null);

    if (teamComponent == null) {
      return Collections.emptySet();
    }

    // Get all players on the same team
    Set<Player> teammates = teamComponent.getTeamPlayers(spectatorTeam);

    if (teammates == null) {
      return Collections.emptySet();
    }

    // Filter to alive players only (exclude self, dead, offline, and other spectators)
    return teammates.stream()
        .filter(p -> !p.getUniqueId().equals(session.getSpectatorId())) // Exclude self
        .filter(p -> p.isOnline()) // Must be online
        .filter(p -> !p.isDead()) // Must be alive
        .filter(p -> !isSpectating(p)) // Exclude other spectators
        .collect(Collectors.toSet());
  }

  /**
   * Gets valid targets for NON_PARTICIPANT and EXTERNAL - all alive players in the match.
   *
   * @param match The match being spectated
   * @return Set of all alive players
   */
  private static Set<Player> getAllTargets(Match<?> match) {
    return match.getLobby().getPlayers().stream()
        .filter(Player::isOnline) // Must be online
        .filter(p -> !p.isDead()) // Must be alive
        .filter(p -> !isSpectating(p)) // Exclude spectators
        .collect(Collectors.toSet());
  }

  /**
   * Checks if a player is currently spectating.
   *
   * @param player The player to check
   * @return true if the player is spectating
   */
  private static boolean isSpectating(Player player) {
    return Main.getInstance().getServices().require(SpectatorManager.class).isSpectating(player);
  }

  /**
   * Validates if a spectator can view a specific target.
   *
   * @param session The spectator session
   * @param target The target player
   * @return true if the spectator can view the target
   */
  public static boolean canSpectate(SpectatorSession session, Player target) {
    if (session == null || target == null) {
      return false;
    }

    // Get all valid targets and check if target is in the set
    return getValidTargets(session).contains(target);
  }
}
