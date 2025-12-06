package me.mortaldev.crusaders.modules.classes.abilities;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.AbilitiesWrapper;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.MatchListener;
import me.mortaldev.crusaders.modules.match.components.BuildingComponent;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class Garrison extends Ability implements Listen {

  private static class Singleton {
    private static final Garrison INSTANCE = new Garrison();
  }

  public static Garrison getInstance() {
    return Singleton.INSTANCE;
  }

  private Garrison() {}

  @Override
  public void execute(PlayerInteractEvent event) {}

  @Override
  public void apply(Lobby lobby, Player player) {}

  @Override
  public void remove(Lobby lobby, Player player) {}

  @EventHandler
  public void onBlockPlace(BlockPlaceEvent event) {
    if (event.isCancelled()) {
      return;
    }
    ItemStack itemInHand = event.getItemInHand();
    if (!itemInHand.isSimilar(getLoadoutItem().getAdjustedStack())) {
      return;
    }

    Player player = event.getPlayer();
    Location blockLocation = event.getBlock().getLocation();

    // Get player's team to determine block material
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }

    Optional<TeamComponent<?, ?>> teamComponentOptional =
        lobby.getMatch().getContext().getComponent("team");
    if (teamComponentOptional.isEmpty()) {
      return;
    }

    TeamComponent<?, ?> teamComponent = teamComponentOptional.get();
    Material teamBlockMaterial = teamComponent.getPlayerTeam(player).getBlockMaterial();

    // Register all wall blocks with the building component
    Optional<BuildingComponent<?, ?>> buildingComponentOptional =
        lobby.getMatch().getContext().getComponent("building");
    if (buildingComponentOptional.isEmpty()) {
      Main.log("Failed to get building component for Garrison Ability");
      return;
    }
    BuildingComponent<?, ?> buildingComponent = buildingComponentOptional.get();
    // Let the event place the center block naturally, then deploy the rest of the wall
    Set<Block> wallBlocks =
        deployWall(blockLocation, player.getYaw(), teamBlockMaterial, buildingComponent, player);
    event.getBlock().setType(teamBlockMaterial);

    // Add the center block that will be placed by the event
    wallBlocks.add(event.getBlock());
    for (Block wallBlock : wallBlocks) {
      buildingComponent.registerPlacedBlock(player, wallBlock);
    }
  }

  private Set<Block> deployWall(
      Location location,
      float yaw,
      Material blockMaterial,
      BuildingComponent<?, ?> buildingComponent,
      Player player) {
    // Get direction from yaw (converts to 8 cardinal/diagonal directions)
    BlockFace direction = getSimplifiedBlockFace(yaw);

    Set<Block> blocks = new HashSet<>();

    // Place 3x3 wall starting at the bottom center
    for (int height = 0; height < AbilitiesWrapper.Garrison.wallSize(); height++) {
      for (int width = -1; width <= 1; width++) {
        Location blockLocation = getWallBlockLocation(location.clone(), direction, width, height);
        Block block = blockLocation.getBlock();

        // Only place if block is air or replaceable decoration
        if ((block.getType() == Material.AIR
                || MatchListener.DESTRUCTIBLE_DECORATION.contains(block.getType()))
            && buildingComponent.canPlaceBlock(player, block)) {
          blocks.add(block);
          block.setType(blockMaterial);
        }
      }
    }
    return blocks;
  }

  /**
   * Converts yaw to simplified 8-directional BlockFace (45-degree increments). N, NE, E, SE, S, SW,
   * W, NW
   */
  private BlockFace getSimplifiedBlockFace(float yaw) {
    yaw = yaw % 360;
    if (yaw < 0) yaw += 360;

    // Round to nearest 45 degrees
    if (yaw >= 337.5 || yaw < 22.5) return BlockFace.SOUTH; // 0°
    else if (yaw < 67.5) return BlockFace.SOUTH_WEST; // 45°
    else if (yaw < 112.5) return BlockFace.WEST; // 90°
    else if (yaw < 157.5) return BlockFace.NORTH_WEST; // 135°
    else if (yaw < 202.5) return BlockFace.NORTH; // 180°
    else if (yaw < 247.5) return BlockFace.NORTH_EAST; // 225°
    else if (yaw < 292.5) return BlockFace.EAST; // 270°
    else return BlockFace.SOUTH_EAST; // 315°
  }

  /**
   * Gets the location for a wall block based on direction and offset.
   *
   * @param center The center bottom location
   * @param direction The direction the wall is facing
   * @param widthOffset Offset along the wall (-1, 0, 1)
   * @param heightOffset Height above the base (0, 1, 2)
   * @return Location for the block
   */
  private Location getWallBlockLocation(
      Location center, BlockFace direction, int widthOffset, int heightOffset) {
    Location loc = center.clone();

    // Add height
    loc.add(0, heightOffset, 0);

    // Add width offset perpendicular to direction
    switch (direction) {
      case NORTH: // Facing North - wall runs East-West
        loc.add(widthOffset, 0, 0);
        break;
      case SOUTH: // Facing South - wall runs East-West
        loc.add(widthOffset, 0, 0);
        break;
      case EAST: // Facing East - wall runs North-South
        loc.add(0, 0, widthOffset);
        break;
      case WEST: // Facing West - wall runs North-South
        loc.add(0, 0, widthOffset);
        break;
      case NORTH_EAST: // Facing NE - wall runs NW-SE (perpendicular)
        loc.add(-widthOffset, 0, -widthOffset);
        break;
      case NORTH_WEST: // Facing NW - wall runs NE-SW (perpendicular)
        loc.add(widthOffset, 0, -widthOffset);
        break;
      case SOUTH_EAST: // Facing SE - wall runs NE-SW (perpendicular)
        loc.add(-widthOffset, 0, widthOffset);
        break;
      case SOUTH_WEST: // Facing SW - wall runs NW-SE (perpendicular)
        loc.add(widthOffset, 0, widthOffset);
        break;
    }

    return loc;
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    ItemStack stack =
        ItemStackHelper.builder(Material.BRICKS)
            .name(
                "&#903925&lG&#97422E&la&#9F4C36&lr&#A6553F&lr&#AE5E47&li&#B56750&ls&#BD7158&lo&#C47A61&ln")
            .addLore("&7 - Deploys a " + AbilitiesWrapper.Garrison.wallSize() + "x" + AbilitiesWrapper.Garrison.wallSize() + " wall at it's location.")
            .build();
    stack.setAmount(AbilitiesWrapper.Garrison.amount());
    return new LoadoutItem(stack);
  }

  @Override
  public String getDefaultName() {
    return "Garrison";
  }

  @Override
  public String getDefaultDescription() {
    return "Deploys a " + AbilitiesWrapper.Garrison.wallSize() + "x" + AbilitiesWrapper.Garrison.wallSize() + " wall at it's location.";
  }
}
