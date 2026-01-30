package me.mortaldev.crusaders.modules.match.components;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class TeamComponentTest {

  // Simple test enum that doesn't depend on config wrappers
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

  // Subclass that lets us inject preferences for testing
  static class TestableTeamComponent extends TeamComponent<TestTeam, MatchContext> {
    private Map<Player, TestTeam> injectedPrefs = Collections.emptyMap();

    TestableTeamComponent(int maxPlayersPerTeam) {
      super(TestTeam.class, maxPlayersPerTeam);
    }

    void setPreferences(Map<Player, TestTeam> prefs) {
      this.injectedPrefs = prefs;
    }

    @Override
    protected Map<Player, TestTeam> getPreferredTeams(Lobby lobby) {
      return injectedPrefs;
    }
  }

  private MockedStatic<Main> mainMock;

  @BeforeEach
  void setUp() {
    // Main.log() is called at end of sortTeams — mock it to avoid NPE
    mainMock = mockStatic(Main.class);
  }

  @AfterEach
  void tearDown() {
    mainMock.close();
  }

  // ========== Helper Methods ==========

  private Player mockPlayer() {
    Player player = mock(Player.class);
    when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    return player;
  }

  private Lobby mockLobby(Player... players) {
    Lobby lobby = mock(Lobby.class);
    when(lobby.getPlayers()).thenReturn(new LinkedHashSet<>(Arrays.asList(players)));
    when(lobby.getId()).thenReturn("TEST01");
    return lobby;
  }

  /**
   * Gets which TestTeam a player was assigned to by checking the component's playerTeams map via
   * the public API.
   */
  private TestTeam getAssignedTeam(TestableTeamComponent component, Player player) {
    return component.getPlayerTeam(player);
  }

  private int teamSize(TestableTeamComponent component, TestTeam team) {
    // Count players assigned to this team by checking each player
    int count = 0;
    for (UUID uuid : getTeamUUIDs(component, team)) {
      count++;
    }
    return count;
  }

  private Set<UUID> getTeamUUIDs(TestableTeamComponent component, TestTeam team) {
    return component.getTeams().contains(team)
        ? component.getTeamPlayers(team).stream()
            .map(Player::getUniqueId)
            .collect(java.util.stream.Collectors.toSet())
        : Collections.emptySet();
  }

  // ========== Tests ==========

  @Test
  void sortTeams_evenPlayers_noPreferences_splitEvenly() {
    TestableTeamComponent component = new TestableTeamComponent(10);
    component.initialize(mock(MatchContext.class));

    Player p1 = mockPlayer(), p2 = mockPlayer(), p3 = mockPlayer(), p4 = mockPlayer();
    Lobby lobby = mockLobby(p1, p2, p3, p4);

    component.sortTeams(lobby);

    // All 4 players assigned
    assertNotNull(getAssignedTeam(component, p1));
    assertNotNull(getAssignedTeam(component, p2));
    assertNotNull(getAssignedTeam(component, p3));
    assertNotNull(getAssignedTeam(component, p4));

    // Count per team — should be 2 and 2
    int redCount = 0, blueCount = 0;
    for (Player p : new Player[] {p1, p2, p3, p4}) {
      if (getAssignedTeam(component, p) == TestTeam.RED) redCount++;
      else blueCount++;
    }
    assertEquals(2, redCount, "RED team should have 2 players");
    assertEquals(2, blueCount, "BLUE team should have 2 players");
  }

  @Test
  void sortTeams_oddPlayers_noPreferences_splitWithOneExtra() {
    TestableTeamComponent component = new TestableTeamComponent(10);
    component.initialize(mock(MatchContext.class));

    Player p1 = mockPlayer(), p2 = mockPlayer(), p3 = mockPlayer(),
        p4 = mockPlayer(), p5 = mockPlayer();
    Lobby lobby = mockLobby(p1, p2, p3, p4, p5);

    component.sortTeams(lobby);

    int redCount = 0, blueCount = 0;
    for (Player p : new Player[] {p1, p2, p3, p4, p5}) {
      if (getAssignedTeam(component, p) == TestTeam.RED) redCount++;
      else blueCount++;
    }

    // One team gets 3, the other gets 2
    assertTrue(
        (redCount == 3 && blueCount == 2) || (redCount == 2 && blueCount == 3),
        "Teams should be 3/2 split, got RED=" + redCount + " BLUE=" + blueCount);
  }

  @Test
  void sortTeams_allPreferSameTeam_overflowToOther() {
    TestableTeamComponent component = new TestableTeamComponent(10);
    component.initialize(mock(MatchContext.class));

    Player p1 = mockPlayer(), p2 = mockPlayer(), p3 = mockPlayer(), p4 = mockPlayer();
    Lobby lobby = mockLobby(p1, p2, p3, p4);

    // All 4 prefer RED — but balancedMax = (4+1)/2 = 2, so only 2 can be on RED
    Map<Player, TestTeam> prefs = new LinkedHashMap<>();
    prefs.put(p1, TestTeam.RED);
    prefs.put(p2, TestTeam.RED);
    prefs.put(p3, TestTeam.RED);
    prefs.put(p4, TestTeam.RED);
    component.setPreferences(prefs);

    component.sortTeams(lobby);

    int redCount = 0, blueCount = 0;
    for (Player p : new Player[] {p1, p2, p3, p4}) {
      if (getAssignedTeam(component, p) == TestTeam.RED) redCount++;
      else blueCount++;
    }
    assertEquals(2, redCount, "RED should be capped at balancedMax=2");
    assertEquals(2, blueCount, "Overflow should go to BLUE");

    // First-come-first-served: p1 and p2 should get RED
    assertEquals(TestTeam.RED, getAssignedTeam(component, p1), "p1 (first preference) should get RED");
    assertEquals(TestTeam.RED, getAssignedTeam(component, p2), "p2 (second preference) should get RED");
  }

  @Test
  void sortTeams_mixedPreferences_respected() {
    TestableTeamComponent component = new TestableTeamComponent(10);
    component.initialize(mock(MatchContext.class));

    Player p1 = mockPlayer(), p2 = mockPlayer(), p3 = mockPlayer(), p4 = mockPlayer();
    Lobby lobby = mockLobby(p1, p2, p3, p4);

    // p1 wants RED, p2 wants BLUE, p3 and p4 have no preference
    Map<Player, TestTeam> prefs = new LinkedHashMap<>();
    prefs.put(p1, TestTeam.RED);
    prefs.put(p2, TestTeam.BLUE);
    component.setPreferences(prefs);

    component.sortTeams(lobby);

    assertEquals(TestTeam.RED, getAssignedTeam(component, p1), "p1 preference for RED should be respected");
    assertEquals(TestTeam.BLUE, getAssignedTeam(component, p2), "p2 preference for BLUE should be respected");

    // p3 and p4 should be assigned (don't care which team, just assigned)
    assertNotNull(getAssignedTeam(component, p3));
    assertNotNull(getAssignedTeam(component, p4));
  }

  @Test
  void sortTeams_maxTeamSizeCap() {
    // maxPlayersPerTeam = 2, with 6 players
    // balancedMax = (6+1)/2 = 3, maxTeamSize = min(2, 3) = 2
    // Only 4 can fit (2 per team), remaining 2 overflow to smallest teams
    TestableTeamComponent component = new TestableTeamComponent(2);
    component.initialize(mock(MatchContext.class));

    Player p1 = mockPlayer(), p2 = mockPlayer(), p3 = mockPlayer(),
        p4 = mockPlayer(), p5 = mockPlayer(), p6 = mockPlayer();
    Lobby lobby = mockLobby(p1, p2, p3, p4, p5, p6);

    component.sortTeams(lobby);

    // All players should be assigned
    for (Player p : new Player[] {p1, p2, p3, p4, p5, p6}) {
      assertNotNull(getAssignedTeam(component, p), "All players should be assigned a team");
    }

    // Note: the algorithm assigns overflow to the smallest team,
    // so teams may exceed maxPlayersPerTeam when there are more players than total capacity.
    // This verifies the algorithm doesn't crash — the balance logic handles the rest.
    int redCount = 0, blueCount = 0;
    for (Player p : new Player[] {p1, p2, p3, p4, p5, p6}) {
      if (getAssignedTeam(component, p) == TestTeam.RED) redCount++;
      else blueCount++;
    }
    assertEquals(3, redCount, "RED should have 3 (balanced split of 6)");
    assertEquals(3, blueCount, "BLUE should have 3 (balanced split of 6)");
  }

  @Test
  void sortTeams_singlePlayer_assignedToTeam() {
    TestableTeamComponent component = new TestableTeamComponent(10);
    component.initialize(mock(MatchContext.class));

    Player p1 = mockPlayer();
    Lobby lobby = mockLobby(p1);

    component.sortTeams(lobby);

    assertNotNull(getAssignedTeam(component, p1), "Single player should be assigned to a team");
  }

  @Test
  void sortTeams_emptyLobby_noCrash() {
    TestableTeamComponent component = new TestableTeamComponent(10);
    component.initialize(mock(MatchContext.class));

    Lobby lobby = mockLobby();

    assertDoesNotThrow(() -> component.sortTeams(lobby));
  }
}
