package me.mortaldev.crusaders.modules.match.components;

import me.mortaldev.crusaders.configs.components.wrappers.TeamComponentWrapper;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScoringComponentTest {

  enum TestTeam implements TeamComponent.ITeamData {
    RED("red", NamedTextColor.RED),
    BLUE("blue", NamedTextColor.BLUE);

    private final String id;
    private final NamedTextColor color;

    TestTeam(String id, NamedTextColor color) {
      this.id = id;
      this.color = color;
    }

    @Override
    public String getId() {
      return id;
    }

    @Override
    public Material getBlockMaterial() {
      return Material.STONE;
    }

    @Override
    public Component getPrefix() {
      return Component.text("[" + name() + "] ");
    }

    @Override
    public NamedTextColor getNamedTextColor() {
      return color;
    }

    @Override
    public String getColorCode() {
      return "&c";
    }

    @Override
    public String getDisplayName() {
      return name();
    }
  }

  static class TestableScoringComponent extends ScoringComponent<TestTeam, MatchContext> {

    public TestableScoringComponent() {
      super(TestTeam.class);
    }

    @Override
    protected int getPointsToWin() {
      return 3; // Fixed value for testing
    }
  }

  // addScore()

  @Test
  void addScore_addNegative() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    assertEquals(0, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 0 score.");
    assertEquals(0, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 0 score.");
    scoringComponent.addScore(TestTeam.RED, -1);
    scoringComponent.addScore(TestTeam.BLUE, -1);
    assertEquals(0, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 0 score.");
    assertEquals(0, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 0 score.");
  }

  @Test
  void addScore_addZero() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    assertEquals(0, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 0 score.");
    assertEquals(0, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 0 score.");
    scoringComponent.addScore(TestTeam.RED, 0);
    scoringComponent.addScore(TestTeam.BLUE, 0);
    assertEquals(0, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 0 score.");
    assertEquals(0, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 0 score.");
  }

  @Test
  void addScore_addOne() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    assertEquals(0, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 0 score.");
    assertEquals(0, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 0 score.");
    scoringComponent.addScore(TestTeam.RED, 1);
    scoringComponent.addScore(TestTeam.BLUE, 1);
    assertEquals(1, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 1 score.");
    assertEquals(1, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 1 score.");
  }

  @Test
  void addScore_addOne_andAnother() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    assertEquals(0, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 0 score.");
    assertEquals(0, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 0 score.");
    scoringComponent.addScore(TestTeam.RED, 1);
    scoringComponent.addScore(TestTeam.BLUE, 1);
    assertEquals(1, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 1 score.");
    assertEquals(1, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 1 score.");
    scoringComponent.addScore(TestTeam.RED, 1);
    scoringComponent.addScore(TestTeam.BLUE, 1);
    assertEquals(2, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 2 score.");
    assertEquals(2, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 2 score.");
  }

  @Test
  void addScore_addTwo() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    assertEquals(0, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 0 score.");
    assertEquals(0, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 0 score.");
    scoringComponent.addScore(TestTeam.RED, 2);
    scoringComponent.addScore(TestTeam.BLUE, 2);
    assertEquals(2, scoringComponent.getScore(TestTeam.RED), "RED TEAM should have 2 score.");
    assertEquals(2, scoringComponent.getScore(TestTeam.BLUE), "BLUE TEAM should have 2 score.");
  }

  // getTeamWithHighestScore()

  @Test
  void getTeamWithHighestScore_equal() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    assertNull(scoringComponent.getTeamWithHighestScore(), "Teams are equal, should be null!");
    scoringComponent.addScore(TestTeam.RED, 1);
    scoringComponent.addScore(TestTeam.BLUE, 1);
    assertNull(scoringComponent.getTeamWithHighestScore(), "Teams are equal, should be null!");
  }

  @Test
  void getTeamWithHighestScore_redHigh() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    scoringComponent.addScore(TestTeam.RED, 1);
    assertEquals(TestTeam.RED, scoringComponent.getTeamWithHighestScore());
    scoringComponent.addScore(TestTeam.BLUE, 1);
    scoringComponent.addScore(TestTeam.RED, 1);
    assertEquals(TestTeam.RED, scoringComponent.getTeamWithHighestScore());
  }

  @Test
  void getTeamWithHighestScore_blueHigh() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    scoringComponent.addScore(TestTeam.BLUE, 1);
    assertEquals(TestTeam.BLUE, scoringComponent.getTeamWithHighestScore());
    scoringComponent.addScore(TestTeam.BLUE, 1);
    scoringComponent.addScore(TestTeam.RED, 1);
    assertEquals(TestTeam.BLUE, scoringComponent.getTeamWithHighestScore());
  }

  // isTied()
  @Test
  void isTied_equal() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    assertTrue(scoringComponent.isTied());
    scoringComponent.addScore(TestTeam.RED, 1);
    scoringComponent.addScore(TestTeam.BLUE, 1);
    assertTrue(scoringComponent.isTied());
  }

  @Test
  void isTied_inequal() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    scoringComponent.addScore(TestTeam.RED, 1);
    assertFalse(scoringComponent.isTied());
  }

  // resetScores()
  @Test
  void resetScores() {
    TestableScoringComponent scoringComponent = new TestableScoringComponent();
    scoringComponent.addScore(TestTeam.RED, 2);
    scoringComponent.addScore(TestTeam.BLUE, 3);
    assertEquals(TestTeam.BLUE, scoringComponent.getTeamWithHighestScore());
    scoringComponent.resetScores();
    assertEquals(0, scoringComponent.getScore(TestTeam.BLUE));
    assertEquals(0, scoringComponent.getScore(TestTeam.RED));
  }

  // win threshold/callback



  // score callback


}
