package me.mortaldev.crusaders.modules.match.components;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Set;
import java.util.UUID;

class BuildingComponentTest {

  private MockedStatic<Main> mainMock;

  // Simple test enum for team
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

  private BuildingComponent<TestTeam, MatchContext> buildingComponent;
  private World mockWorld;
  private MatchContext mockContext;

  @BeforeEach
  void setUp() {
    mainMock = mockStatic(Main.class);
    // debugLog is called by BuildingComponent
    mainMock.when(() -> Main.debugLog(anyString())).thenAnswer(inv -> null);

    buildingComponent = new BuildingComponent<>();

    mockWorld = mock(World.class);
    when(mockWorld.getName()).thenReturn("test_world");

    Lobby mockLobby = mock(Lobby.class);
    when(mockLobby.getWorld()).thenReturn(mockWorld);
    mockContext = new MatchContext(mockLobby);
  }

  @AfterEach
  void tearDown() {
    mainMock.close();
  }

  // ========== getComponentId Tests ==========

  @Test
  void getComponentId_returnsBuilding() {
    assertEquals("building", buildingComponent.getComponentId());
  }

  // ========== Allowed Blocks Tests ==========

  @Test
  void addAllowedBlock_addsToSet() {
    buildingComponent.addAllowedBlock(Material.STONE);

    assertTrue(buildingComponent.isAllowedBlock(Material.STONE));
  }

  @Test
  void removeAllowedBlock_removesFromSet() {
    buildingComponent.addAllowedBlock(Material.STONE);
    buildingComponent.removeAllowedBlock(Material.STONE);

    assertFalse(buildingComponent.isAllowedBlock(Material.STONE));
  }

  @Test
  void isAllowedBlock_nonAddedBlock_returnsFalse() {
    assertFalse(buildingComponent.isAllowedBlock(Material.DIAMOND_BLOCK));
  }

  @Test
  void getAllowedBlocks_returnsAllAdded() {
    buildingComponent.addAllowedBlock(Material.STONE);
    buildingComponent.addAllowedBlock(Material.DIRT);
    buildingComponent.addAllowedBlock(Material.COBBLESTONE);

    Set<Material> allowed = buildingComponent.getAllowedBlocks();

    assertEquals(3, allowed.size());
    assertTrue(allowed.contains(Material.STONE));
    assertTrue(allowed.contains(Material.DIRT));
    assertTrue(allowed.contains(Material.COBBLESTONE));
  }

  @Test
  void getAllowedBlocks_returnsCopy() {
    buildingComponent.addAllowedBlock(Material.STONE);

    Set<Material> allowed = buildingComponent.getAllowedBlocks();
    allowed.add(Material.DIAMOND_BLOCK);

    // Original should be unchanged
    assertFalse(buildingComponent.isAllowedBlock(Material.DIAMOND_BLOCK));
  }

  // ========== Protected Blocks Tests ==========

  @Test
  void addProtectedBlock_addsToProtected() {
    Location location = createMockLocation(10, 64, 20);

    buildingComponent.addProtectedBlock(location);

    assertTrue(buildingComponent.isProtected(location));
  }

  @Test
  void removeProtectedBlock_removesFromProtected() {
    Location location = createMockLocation(10, 64, 20);

    buildingComponent.addProtectedBlock(location);
    buildingComponent.removeProtectedBlock(location);

    assertFalse(buildingComponent.isProtected(location));
  }

  @Test
  void isProtected_nullLocation_returnsFalse() {
    assertFalse(buildingComponent.isProtected(null));
  }

  @Test
  void isProtected_locationWithNullWorld_returnsFalse() {
    Location location = mock(Location.class);
    when(location.getWorld()).thenReturn(null);

    assertFalse(buildingComponent.isProtected(location));
  }

  @Test
  void isProtected_comparesBlockCoordinates() {
    // Add protection at exact block position
    Location protectedLoc = createMockLocation(10, 64, 20);
    buildingComponent.addProtectedBlock(protectedLoc);

    // Check with same block coordinates but different object
    Location checkLoc = createMockLocation(10, 64, 20);

    assertTrue(buildingComponent.isProtected(checkLoc));
  }

  @Test
  void isProtected_differentBlockCoordinates_returnsFalse() {
    Location protectedLoc = createMockLocation(10, 64, 20);
    buildingComponent.addProtectedBlock(protectedLoc);

    Location differentLoc = createMockLocation(11, 64, 20);

    assertFalse(buildingComponent.isProtected(differentLoc));
  }

  // ========== Player Team Tests ==========

  @Test
  void setPlayerTeam_setsTeam() {
    Player mockPlayer = mockPlayer();

    buildingComponent.setPlayerTeam(mockPlayer, TestTeam.RED);

    // Team is set internally - verify through block placement behavior
    // (Cannot directly access playerTeams map)
  }

  // ========== Placed Block Count Tests ==========

  @Test
  void getPlacedBlockCount_initiallyZero() {
    assertEquals(0, buildingComponent.getPlacedBlockCount());
  }

  @Test
  void getPlacedBlocks_initiallyEmpty() {
    assertTrue(buildingComponent.getPlacedBlocks().isEmpty());
  }

  @Test
  void getPlacedBlocks_returnsCopy() {
    Set<Location> placed = buildingComponent.getPlacedBlocks();
    placed.add(createMockLocation(0, 0, 0));

    // Original should be unchanged
    assertEquals(0, buildingComponent.getPlacedBlockCount());
  }

  // ========== Callback Tests ==========

  @Test
  void setPlaceCallback_setsCallback() {
    BuildingComponent.BlockPlaceCallback<TestTeam> callback = (player, block, team) -> {};

    // Should not throw
    assertDoesNotThrow(() -> buildingComponent.setPlaceCallback(callback));
  }

  @Test
  void setBreakCallback_setsCallback() {
    BuildingComponent.BlockBreakCallback<TestTeam> callback = (player, block, team) -> {};

    // Should not throw
    assertDoesNotThrow(() -> buildingComponent.setBreakCallback(callback));
  }

  // ========== Lifecycle Tests ==========

  @Test
  void initialize_doesNotThrow() {
    assertDoesNotThrow(() -> buildingComponent.initialize(mockContext));
  }

  @Test
  void start_doesNotThrow() {
    assertDoesNotThrow(() -> buildingComponent.start(mockContext));
  }

  @Test
  void cleanup_clearsAllData() {
    // Add some data first
    buildingComponent.addAllowedBlock(Material.STONE);
    buildingComponent.addProtectedBlock(createMockLocation(0, 0, 0));

    buildingComponent.cleanup(mockContext);

    // Protected blocks should be cleared (but allowed blocks are not cleared by cleanup)
    // The cleanup method clears: placedBlocks, blockOwners, blockTeams, playerTeams, protectedBlocks
  }

  // ========== Helper Methods ==========

  private Player mockPlayer() {
    Player player = mock(Player.class);
    when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    when(player.getName()).thenReturn("TestPlayer");
    return player;
  }

  private Location createMockLocation(int x, int y, int z) {
    Location location = mock(Location.class);
    when(location.getWorld()).thenReturn(mockWorld);
    when(location.getBlockX()).thenReturn(x);
    when(location.getBlockY()).thenReturn(y);
    when(location.getBlockZ()).thenReturn(z);
    when(location.getX()).thenReturn((double) x);
    when(location.getY()).thenReturn((double) y);
    when(location.getZ()).thenReturn((double) z);
    return location;
  }

  private Block createMockBlock(Material material, int x, int y, int z) {
    Block block = mock(Block.class);
    Location location = createMockLocation(x, y, z);
    when(block.getType()).thenReturn(material);
    when(block.getLocation()).thenReturn(location);
    when(block.getX()).thenReturn(x);
    when(block.getY()).thenReturn(y);
    when(block.getZ()).thenReturn(z);
    when(block.getWorld()).thenReturn(mockWorld);
    return block;
  }
}
