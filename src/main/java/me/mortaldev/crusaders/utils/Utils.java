package me.mortaldev.crusaders.utils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;

public class Utils {

  /**
   * Returns the given value clamped between the minimum and maximum values.
   *
   * @param value The value to be clamped.
   * @param min The minimum value.
   * @param max The maximum value.
   * @return The clamped value. If the value is less than the minimum value, the minimum value is
   *     returned. If the value is greater than the maximum value, the maximum value is returned.
   *     Otherwise, the value itself is returned.
   */
  public static int clamp(int value, int min, int max) {
    return Math.max(min, Math.min(max, value));
  }

  /**
   * Generates a set of Blocks in the shape of a sphere around the given location with specified
   * radius.
   *
   * @param location the center location of the sphere
   * @param radius the radius of the sphere
   * @return a Set of Blocks representing the sphere
   */
  public static Set<Block> sphereAround(Location location, int radius) {
    Set<Block> sphere = Collections.newSetFromMap(new ConcurrentHashMap<>());
    Block center = location.getBlock();
    for (int x = -radius; x <= radius; x++) {
      for (int y = -radius; y <= radius; y++) {
        int zsq = radius * radius - x * x - y * y;
        if (zsq < 0) continue;
        int distSqrt = (int) Math.floor(Math.sqrt(zsq));
        for (int z = -distSqrt; z <= distSqrt; z++) {
          Block b = center.getRelative(x, y, z);
          if (center.getLocation().distance(b.getLocation()) < radius - 0.5) {
            sphere.add(b);
          }
        }
      }
    }
    return sphere;
  }

  public static String toRoman(int number) {
    if (number < 1 || number > 3999) {
      throw new IllegalArgumentException(
          "Number must be between 1 and 3999! " + number + " is not valid!");
    }

    int[] VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    String[] NUMERALS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    StringBuilder result = new StringBuilder();
    for (int i = 0; i < VALUES.length; i++) {
      while (number >= VALUES[i]) {
        result.append(NUMERALS[i]);
        number -= VALUES[i];
      }
    }
    return result.toString();
  }

  /**
   * Sets blocks within a specified region, optionally expanding the region by a given thickness.
   * Only blocks matching the materials in {@code materialsToReplace} will be changed.
   *
   * @param loc1 The first corner of the region.
   * @param loc2 The second corner of the region.
   * @param replacementMaterial The material to set the blocks to.
   * @param materialsToReplace A set of materials that will be replaced. If a block's material is
   *     not in this set, it will not be changed.
   * @param thickness The amount to expand the region in all directions (X, Y, Z). A thickness of 0
   *     means no expansion. A thickness of 1 expands by 1 block on each side, effectively adding 2
   *     blocks to each dimension. For example, if the original region is 1x1x1 and thickness is 1,
   *     the new region will be 3x3x3.
   * @throws IllegalArgumentException if loc1 or loc2 are null, or if they are in different worlds,
   *     or if replacementMaterial is null, or if thickness is negative.
   */
  public static Map<Location, BlockData> setBlocksInRegion(
      Location loc1,
      Location loc2,
      Material replacementMaterial,
      Set<Material> materialsToReplace,
      int thickness) {

    if (loc1 == null || loc2 == null) {
      throw new IllegalArgumentException("Locations cannot be null.");
    }
    if (!loc1.getWorld().equals(loc2.getWorld())) {
      throw new IllegalArgumentException("Locations must be in the same world.");
    }
    if (replacementMaterial == null) {
      throw new IllegalArgumentException("Replacement material cannot be null.");
    }
    if (thickness < 0) {
      throw new IllegalArgumentException("Thickness cannot be negative.");
    }

    World world = loc1.getWorld();

    Map<Location, BlockData> originalBlocks = new HashMap<>();
    BlockData replacementData = replacementMaterial.createBlockData();

    // Determine the min and max coordinates of the original region
    int minX = Math.min(loc1.getBlockX(), loc2.getBlockX());
    int minY = Math.min(loc1.getBlockY(), loc2.getBlockY());
    int minZ = Math.min(loc1.getBlockZ(), loc2.getBlockZ());

    int maxX = Math.max(loc1.getBlockX(), loc2.getBlockX());
    int maxY = Math.max(loc1.getBlockY(), loc2.getBlockY());
    int maxZ = Math.max(loc1.getBlockZ(), loc2.getBlockZ());

    // Apply thickness expansion and clamp Y coordinates to world limits
    minX -= thickness;
    minY = Math.max(world.getMinHeight(), minY - thickness);
    minZ -= thickness;

    maxX += thickness;
    maxY = Math.min(world.getMaxHeight() - 1, maxY + thickness); // Max height is exclusive, so -1
    maxZ += thickness;

    // Iterate through the expanded region and set blocks
    for (int x = minX; x <= maxX; x++) {
      for (int y = minY; y <= maxY; y++) {
        for (int z = minZ; z <= maxZ; z++) {
          Block block = world.getBlockAt(x, y, z);
          if (materialsToReplace.isEmpty()) {
            originalBlocks.put(block.getLocation(), block.getBlockData());
            block.setBlockData(replacementData, false);
          } else if (materialsToReplace.contains(block.getType())) {
            originalBlocks.put(block.getLocation(), block.getBlockData());
            block.setBlockData(replacementData, false);
          }
        }
      }
    }
    return originalBlocks;
  }

  /**
   * Reverts a set of blocks to their original state.
   *
   * @param originalBlocks A map where the key is the block's location and the value is the original
   *     BlockData to restore.
   */
  public static void revertBlocks(Map<Location, BlockData> originalBlocks) {
    if (originalBlocks == null || originalBlocks.isEmpty()) {
      return;
    }

    for (Map.Entry<Location, BlockData> entry : originalBlocks.entrySet()) {
      Location loc = entry.getKey();
      BlockData originalData = entry.getValue();
      loc.getBlock().setBlockData(originalData, false); // false = no physics update, faster
    }
  }
}
