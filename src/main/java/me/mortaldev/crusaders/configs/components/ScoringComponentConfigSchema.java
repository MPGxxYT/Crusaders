package me.mortaldev.crusaders.configs.components;

import me.mortaldev.config2.ConfigSchema;
import me.mortaldev.config2.GenerateWrapper;
import me.mortaldev.config2.RegisterConfig;
import me.mortaldev.config2.Validator;

@RegisterConfig(path = "components/scoring.yml")
@GenerateWrapper
public class ScoringComponentConfigSchema extends ConfigSchema {

  public ScoringComponentConfigSchema() {
    super("scoring");

    header(
        """
            ====================================================================
                            Scoring Component Configuration
            ====================================================================
            Configuration for win conditions, points, and rewards.
            ====================================================================""");

    section("scoring")
        .header("Win Conditions")
        .intValue("points-to-win", 3, Validator.min(1), "First team to X points wins")
        .intValue("points-per-capture", 1, Validator.min(1), "Points awarded per flag capture")
        .boolValue("allow-draw", true, "If time runs out with tied score")
        .intValue(
            "end-game-delay", 15, Validator.min(0), "Seconds before closing lobby after game ends")
        .header("Rewards (future: integrate with economy/xp system)")
        .section("rewards")
        .section("capture-flag")
        .intValue("coins", 10, Validator.min(0), "Coins for capturing a flag")
        .intValue("xp", 15, Validator.min(0), "XP for capturing a flag")
        .parent()
        .section("win-game")
        .intValue("coins", 30, Validator.min(0), "Coins for winning the game")
        .intValue("xp", 20, Validator.min(0), "XP for winning the game")
        .parent()
        .section("lose-game")
        .intValue("coins", 5, Validator.min(0), "Coins for losing the game")
        .intValue("xp", 5, Validator.min(0), "XP for losing the game");
  }
}
