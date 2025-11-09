package me.mortaldev.crusaders.modules.match.components;

import java.util.EnumMap;
import java.util.Map;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.ScoringComponentConfig;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;

/**
 * Generic scoring component for team-based matches. Tracks scores and determines winners.
 *
 * @param <T> The team enum type
 * @param <C> The match context type
 */
public class ScoringComponent<T extends Enum<T>, C extends MatchContext> extends AbstractMatchComponent<C> {

  private final Class<T> teamClass;
  private final ScoringComponentConfig config;
  private final Map<T, Integer> scores;

  private WinCallback<T> winCallback;
  private DrawCallback drawCallback;
  private ScoreCallback<T> scoreCallback;

  public ScoringComponent(Class<T> teamClass, ScoringComponentConfig config) {
    this.teamClass = teamClass;
    this.config = config;
    this.scores = new EnumMap<>(teamClass);
  }

  @Override
  public String getComponentId() {
    return "scoring";
  }

  @Override
  public void initialize(C context) {
    // Initialize all scores to 0
    for (T team : teamClass.getEnumConstants()) {
      scores.put(team, 0);
    }
  }

  @Override
  public void start(C context) {
    // Nothing to do on start
  }

  @Override
  public void end(C context) {
    // Determine winner if game ends naturally
    T winner = getTeamWithHighestScore();
    if (winner != null && winCallback != null) {
      winCallback.onWin(winner);
    } else if (winner == null && config.isAllowDraw() && drawCallback != null) {
      drawCallback.onDraw();
    }
  }

  @Override
  public void cleanup(C context) {
    scores.clear();
  }

  // ========== Scoring API ==========

  /**
   * Adds points to a team's score. Checks for win condition.
   *
   * @param team The team to award points to
   * @return true if the team won with this score
   */
  public boolean addScore(T team) {
    return addScore(team, config.getPointsPerCapture());
  }

  /**
   * Adds a specific number of points to a team's score. Checks for win condition.
   *
   * @param team The team to award points to
   * @param points The number of points to add
   * @return true if the team won with this score
   */
  public boolean addScore(T team, int points) {
    int currentScore = scores.getOrDefault(team, 0);
    int newScore = currentScore + points;
    scores.put(team, newScore);

    // Notify score callback
    if (scoreCallback != null) {
      scoreCallback.onScore(team, newScore);
    }

    // Check for win
    if (newScore >= config.getPointsToWin()) {
      if (winCallback != null) {
        winCallback.onWin(team);
      }
      return true;
    }

    return false;
  }

  /**
   * Gets the current score for a team.
   *
   * @param team The team
   * @return The team's score
   */
  public int getScore(T team) {
    return scores.getOrDefault(team, 0);
  }

  /**
   * Gets all team scores.
   *
   * @return Map of team scores
   */
  public Map<T, Integer> getAllScores() {
    return new EnumMap<>(scores);
  }

  /**
   * Gets the team with the highest score. Returns null if tied.
   *
   * @return The leading team, or null if tied
   */
  public T getTeamWithHighestScore() {
    T highestTeam = null;
    int highestScore = -1;
    boolean tied = false;

    for (Map.Entry<T, Integer> entry : scores.entrySet()) {
      int score = entry.getValue();
      if (score > highestScore) {
        highestScore = score;
        highestTeam = entry.getKey();
        tied = false;
      } else if (score == highestScore) {
        tied = true;
      }
    }

    return tied ? null : highestTeam;
  }

  /**
   * Checks if the scores are tied.
   *
   * @return true if all teams have the same score
   */
  public boolean isTied() {
    if (scores.isEmpty()) {
      return true;
    }

    int firstScore = scores.values().iterator().next();
    return scores.values().stream().allMatch(score -> score == firstScore);
  }

  /**
   * Resets all scores to 0.
   */
  public void resetScores() {
    for (T team : teamClass.getEnumConstants()) {
      scores.put(team, 0);
    }
  }

  // ========== Callbacks ==========

  /**
   * Sets the callback for when a team wins.
   *
   * @param callback The callback
   */
  public void setWinCallback(WinCallback<T> callback) {
    this.winCallback = callback;
  }

  /**
   * Sets the callback for when the game ends in a draw.
   *
   * @param callback The callback
   */
  public void setDrawCallback(DrawCallback callback) {
    this.drawCallback = callback;
  }

  /**
   * Sets the callback for when a team scores.
   *
   * @param callback The callback
   */
  public void setScoreCallback(ScoreCallback<T> callback) {
    this.scoreCallback = callback;
  }

  // ========== Callback Interfaces ==========

  /** Callback for when a team wins. */
  @FunctionalInterface
  public interface WinCallback<T> {
    void onWin(T winningTeam);
  }

  /** Callback for when the game ends in a draw. */
  @FunctionalInterface
  public interface DrawCallback {
    void onDraw();
  }

  /** Callback for when a team scores points. */
  @FunctionalInterface
  public interface ScoreCallback<T> {
    void onScore(T team, int newScore);
  }
}
