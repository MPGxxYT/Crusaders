package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitTask;

public class CapturePoint {
  private static final int CAPTURE_TIME_SECONDS = 5;
  private static final double CAPTURE_RADIUS = 2.5;
  private static final int BLOCK_RADIUS = 3;
  private static final Material WHITE_GLASS = Material.WHITE_STAINED_GLASS;
  private static final Material RED_GLASS = Material.RED_STAINED_GLASS;
  private static final Material BLUE_GLASS = Material.BLUE_STAINED_GLASS;

  private CapturePointStatus status;
  private CapturePointTypes type;
  private final Location point;

  // Capture progress tracking
  private CTFTeam capturingTeam; // Team currently capturing
  private CTFTeam lastCapturingTeam; // Team that was last capturing (for decay visuals)
  private double captureProgress; // 0.0 to 1.0 (0% to 100%)
  private BukkitTask captureTask;
  private final Set<UUID> playersOnPoint = new HashSet<>();
  private final List<Block> glassBlocks = new ArrayList<>();
  private final List<Integer> glassBlockOrder = new ArrayList<>(); // Randomized order for conversion

  // Decay tracking
  private int ticksSinceLastPlayer = 0;
  private static final int DECAY_DELAY_TICKS = 20; // 1 second delay before decay starts

  // Animation tracking
  private int animationTick = 0;

  public CapturePoint(Location point) {
    this.status = CapturePointStatus.UNCAPPED;
    this.type = CapturePointTypes.getRandom();
    this.point = point;
    this.captureProgress = 0.0;
    this.capturingTeam = null;
    findGlassBlocks();
  }

  private void findGlassBlocks() {
    if (point == null || point.getWorld() == null) {
      return;
    }

    // Find all glass blocks within a 3-block radius
    for (int x = -BLOCK_RADIUS; x <= BLOCK_RADIUS; x++) {
      for (int y = -BLOCK_RADIUS; y <= BLOCK_RADIUS; y++) {
        for (int z = -BLOCK_RADIUS; z <= BLOCK_RADIUS; z++) {
          Block block = point.clone().add(x, y, z).getBlock();
          Material type = block.getType();
          if (type == WHITE_GLASS || type == RED_GLASS || type == BLUE_GLASS) {
            glassBlocks.add(block);
          }
        }
      }
    }

    // Create randomized order for glass block conversion
    for (int i = 0; i < glassBlocks.size(); i++) {
      glassBlockOrder.add(i);
    }
    Collections.shuffle(glassBlockOrder);
  }

  public void tick(CTFMatch match) {
    if (match == null) {
      return;
    }

    // Update players on point
    updatePlayersOnPoint(match);

    // Increment animation tick
    animationTick++;

    // Count teams on point
    Map<CTFTeam, Integer> teamCounts = new HashMap<>();
    for (UUID playerId : playersOnPoint) {
      Player player = Bukkit.getPlayer(playerId);
      if (player == null) {
        continue;
      }
      CTFTeam team = match.getPlayerTeam(player);
      if (team != null) {
        teamCounts.put(team, teamCounts.getOrDefault(team, 0) + 1);
      }
    }

    // Determine capture state
    boolean contested = teamCounts.size() > 1;
    CTFTeam dominantTeam = null;

    if (!contested && teamCounts.size() == 1) {
      dominantTeam = teamCounts.keySet().iterator().next();
    }

    // Handle capture logic
    if (contested) {
      // Point is contested - pause capture
      capturingTeam = null;
    } else if (dominantTeam != null) {
      // Team is on point
      CapturePointStatus targetStatus = getStatusFromTeam(dominantTeam);

      if (status == targetStatus) {
        // Team already owns this point
        if (captureProgress < 1.0) {
          // Point was being cleared - restore it back to fully captured
          capturingTeam = dominantTeam; // Set capturing team for restoration animation
          double progressPerTick = 1.0 / (CAPTURE_TIME_SECONDS * 20.0);
          captureProgress += progressPerTick;

          if (captureProgress >= 1.0) {
            captureProgress = 1.0;
            capturingTeam = null; // Done restoring
          }

          // Update visual during restoration
          updateGlassVisualProgress();
        } else {
          // Point is fully captured and secure - nothing to do
          captureProgress = 1.0;
          capturingTeam = null;
        }
      } else {
        // Team is capturing/clearing
        if (capturingTeam != dominantTeam) {
          // New team started capturing
          capturingTeam = dominantTeam;

          // If the point was fully captured by another team, set progress to 1.0 to start clearing
          if (status != CapturePointStatus.UNCAPPED && captureProgress == 0.0) {
            captureProgress = 1.0;
          }

          // For uncapped points: if there's existing progress, update lastCapturingTeam
          // to whoever made that progress (so we know what color to clear)
          if (status == CapturePointStatus.UNCAPPED && captureProgress > 0.0) {
            // Don't update lastCapturingTeam here - it should already be set to whoever
            // was last making progress. We only set it when they LEAVE the point.
          }
        }

        // Progress capture
        double progressPerTick = 1.0 / (CAPTURE_TIME_SECONDS * 20.0); // 20 ticks per second

        if (status == CapturePointStatus.UNCAPPED) {
          // Check if there's existing progress from another team
          if (captureProgress > 0.0 && lastCapturingTeam != null && lastCapturingTeam != dominantTeam) {
            // Different team is now on the point - must clear existing progress first
            captureProgress -= progressPerTick;

            if (captureProgress <= 0.0) {
              captureProgress = 0.0;
              lastCapturingTeam = dominantTeam; // Now this team can start capturing
            }
          } else {
            // Capturing uncapped point (no existing progress or same team)
            captureProgress += progressPerTick;
            lastCapturingTeam = dominantTeam; // Track who is making this progress
          }
        } else {
          // Clearing enemy-held point
          captureProgress -= progressPerTick;

          if (captureProgress <= 0.0) {
            // Point cleared, now start capturing
            captureProgress = 0.0;
            CapturePointStatus oldStatus = status;
            status = CapturePointStatus.UNCAPPED;
            updateGlassVisual();

            // Remove buffs from the team that lost the point
            if (oldStatus == CapturePointStatus.RED_TEAM && match != null) {
              removeBuffsFromTeam(match, CTFTeam.RED);
            } else if (oldStatus == CapturePointStatus.BLUE_TEAM && match != null) {
              removeBuffsFromTeam(match, CTFTeam.BLUE);
            }
          }
        }

        // Check if capture complete
        if (captureProgress >= 1.0 && status == CapturePointStatus.UNCAPPED) {
          status = targetStatus;
          capturingTeam = null;
          // Keep progress at 1.0 to indicate fully captured
          captureProgress = 1.0;
          updateGlassVisual();
          onCaptured(match, dominantTeam);
        } else {
          // Update visual during capture
          updateGlassVisualProgress();
        }
      }
    } else {
      // No one on point
      // Note: lastCapturingTeam is already set during active capture, don't overwrite it here
      capturingTeam = null;
      ticksSinceLastPlayer++;

      // After 1 second delay, start decaying progress
      if (ticksSinceLastPlayer > DECAY_DELAY_TICKS && captureProgress > 0.0 && captureProgress < 1.0) {
        // Calculate decay speed based on how much progress needs to be reversed
        // This makes decay time proportional to the progress made
        double progressPerTick = 1.0 / (CAPTURE_TIME_SECONDS * 20.0);

        if (status == CapturePointStatus.UNCAPPED) {
          // Uncapped point being abandoned - decay back to 0 (white)
          // Decay at the same rate as capture (takes same time to reverse)
          captureProgress -= progressPerTick;

          if (captureProgress <= 0.0) {
            captureProgress = 0.0;
          }
        } else {
          // Owned point being cleared - decay back to 1.0 (team color)
          // Decay at the same rate as capture (takes same time to reverse)
          captureProgress += progressPerTick;

          if (captureProgress >= 1.0) {
            captureProgress = 1.0;
          }
        }

        // Update visual during decay
        updateGlassVisualProgress();
      }
    }

    // Reset decay timer if someone is on the point
    if (!playersOnPoint.isEmpty()) {
      ticksSinceLastPlayer = 0;
    }

    // Play idle animation every 20 ticks (1 second)
    if (animationTick % 20 == 0) {
      playIdleAnimation();
    }
  }

  private void updatePlayersOnPoint(CTFMatch match) {
    playersOnPoint.clear();
    if (match == null || match.getLobby() == null) {
      return;
    }

    // Get the current phase to check spectator status
    CTFPVPPhase phase = null;
    if (match.getCurrentPhase() instanceof CTFPVPPhase pvpPhase) {
      phase = pvpPhase;
    }

    for (Player player : match.getLobby().getPlayers()) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      // Skip spectators (dead players)
      if (phase != null && phase.getSpectatorCameraManager() != null
          && phase.getSpectatorCameraManager().isSpectating(player)) {
        continue;
      }

      Location playerLoc = player.getLocation();
      if (playerLoc.getWorld() != point.getWorld()) {
        continue;
      }

      // Check if player is within capture radius
      double distance = playerLoc.distance(point);
      if (distance <= CAPTURE_RADIUS + 1) {
        // Check if player is standing on glass or gold block
        Block blockBelow = playerLoc.clone().subtract(0, 1, 0).getBlock();
        Material blockType = blockBelow.getType();

        if (blockType == Material.WHITE_STAINED_GLASS
            || blockType == Material.RED_STAINED_GLASS
            || blockType == Material.BLUE_STAINED_GLASS
            || blockType == Material.GOLD_BLOCK) {
          playersOnPoint.add(player.getUniqueId());
        }
      }
    }
  }

  private void updateGlassVisual() {
    Material targetMaterial = switch (status) {
      case RED_TEAM -> RED_GLASS;
      case BLUE_TEAM -> BLUE_GLASS;
      case UNCAPPED -> WHITE_GLASS;
    };

    for (Block block : glassBlocks) {
      block.setType(targetMaterial);
    }
  }

  private void updateGlassVisualProgress() {
    if (glassBlocks.isEmpty()) {
      return;
    }

    Material currentMaterial = switch (status) {
      case RED_TEAM -> RED_GLASS;
      case BLUE_TEAM -> BLUE_GLASS;
      case UNCAPPED -> WHITE_GLASS;
    };

    // Calculate how many blocks should be converted based on progress
    int totalBlocks = glassBlocks.size();
    int blocksToConvert;

    if (capturingTeam == null) {
      // Decay happening (no one on point)

      if (status == CapturePointStatus.UNCAPPED && lastCapturingTeam != null) {
        // Uncapped point decaying back to white (progress going from >0.0 back to 0.0)
        // As progress decreases, fewer blocks should have color
        Material decayingMaterial = switch (lastCapturingTeam) {
          case RED -> RED_GLASS;
          case BLUE -> BLUE_GLASS;
        };

        blocksToConvert = (int) (totalBlocks * captureProgress);

        for (int i = 0; i < glassBlocks.size(); i++) {
          int index = glassBlockOrder.get(i);
          Block block = glassBlocks.get(index);

          if (i < blocksToConvert) {
            // Still has partial capture color (decaying)
            block.setType(decayingMaterial);
          } else {
            // Already decayed to white
            block.setType(WHITE_GLASS);
          }
        }
      } else {
        // Owned point decaying back to team color (progress going from <1.0 back to 1.0)
        // Show restoration of team color in REVERSE order (last cleared = first restored)
        blocksToConvert = (int) (totalBlocks * captureProgress);

        for (int i = 0; i < glassBlocks.size(); i++) {
          int index = glassBlockOrder.get(i);
          Block block = glassBlocks.get(index);

          // Reverse the order: count from the end
          int reverseI = totalBlocks - 1 - i;

          if (reverseI < blocksToConvert) {
            // Restore team color (from end backwards)
            block.setType(currentMaterial);
          } else {
            // Still white (not yet restored)
            block.setType(WHITE_GLASS);
          }
        }
      }
    } else {
      // Someone is actively capturing
      Material capturingMaterial = switch (capturingTeam) {
        case RED -> RED_GLASS;
        case BLUE -> BLUE_GLASS;
      };

      if (status == CapturePointStatus.UNCAPPED) {
        // Check if we're clearing another team's progress or actively capturing
        if (lastCapturingTeam != null && lastCapturingTeam != capturingTeam) {
          // Different team - currently clearing existing progress
          // Show the OLD team's color decreasing (turning to white)
          Material oldTeamMaterial = switch (lastCapturingTeam) {
            case RED -> RED_GLASS;
            case BLUE -> BLUE_GLASS;
          };

          blocksToConvert = (int) (totalBlocks * captureProgress);

          for (int i = 0; i < glassBlocks.size(); i++) {
            int index = glassBlockOrder.get(i);
            Block block = glassBlocks.get(index);

            if (i < blocksToConvert) {
              // Still showing old team's color (being cleared)
              block.setType(oldTeamMaterial);
            } else {
              // Already cleared to white
              block.setType(WHITE_GLASS);
            }
          }
        } else {
          // Capturing uncapped point (no conflicting progress)
          blocksToConvert = (int) (totalBlocks * captureProgress);

          for (int i = 0; i < glassBlocks.size(); i++) {
            int index = glassBlockOrder.get(i);
            Block block = glassBlocks.get(index);

            if (i < blocksToConvert) {
              block.setType(capturingMaterial);
            } else {
              block.setType(WHITE_GLASS);
            }
          }
        }
      } else {
        // Point is owned by a team
        CapturePointStatus owningTeamStatus = status;
        CTFTeam owningTeam = switch (owningTeamStatus) {
          case RED_TEAM -> CTFTeam.RED;
          case BLUE_TEAM -> CTFTeam.BLUE;
          default -> null;
        };

        if (owningTeam != null && capturingTeam == owningTeam) {
          // Owning team is actively restoring their point (progress going from <1.0 to 1.0)
          // Restore in REVERSE order (last cleared = first restored)
          blocksToConvert = (int) (totalBlocks * captureProgress);

          for (int i = 0; i < glassBlocks.size(); i++) {
            int index = glassBlockOrder.get(i);
            Block block = glassBlocks.get(index);

            // Reverse the order: count from the end
            int reverseI = totalBlocks - 1 - i;

            if (reverseI < blocksToConvert) {
              // Restore team color (from end backwards)
              block.setType(currentMaterial);
            } else {
              // Still white (being restored)
              block.setType(WHITE_GLASS);
            }
          }
        } else {
          // Enemy is clearing the point (progress goes backwards from 1.0 to 0.0)
          blocksToConvert = (int) (totalBlocks * (1.0 - captureProgress));

          for (int i = 0; i < glassBlocks.size(); i++) {
            int index = glassBlockOrder.get(i);
            Block block = glassBlocks.get(index);

            if (i < blocksToConvert) {
              // Convert to white (clearing)
              block.setType(WHITE_GLASS);
            } else {
              // Still team color
              block.setType(currentMaterial);
            }
          }
        }
      }
    }
  }

  private void playIdleAnimation() {
    if (point == null || point.getWorld() == null) {
      return;
    }

    World world = point.getWorld();
    Location centerLoc = point.clone().add(0.5, 0.5, 0.5);

    // Determine the team color based on status
    Color teamColor;
    Particle teamParticle;

    switch (status) {
      case RED_TEAM -> {
        teamColor = Color.RED;
        teamParticle = Particle.FLAME;
      }
      case BLUE_TEAM -> {
        teamColor = Color.BLUE;
        teamParticle = Particle.SOUL;
      }
      case UNCAPPED -> {
        teamColor = Color.WHITE;
        teamParticle = Particle.END_ROD;
      }
      default -> {
        return;
      }
    }

    // Create a subtle spiral effect around the capture point
    double angle = (animationTick % 360) * (Math.PI / 180.0);
    double radius = 1.5;
    double height = Math.sin(animationTick * 0.05) * 0.3; // Gentle up/down motion

    // Main spiral particle
    double x = centerLoc.getX() + Math.cos(angle) * radius;
    double z = centerLoc.getZ() + Math.sin(angle) * radius;
    double y = centerLoc.getY() + 1.5 + height;
    Location spiralLoc = new Location(world, x, y, z);

    // Spawn team-colored particle
    world.spawnParticle(
        Particle.DUST, spiralLoc, 1, 0, 0, 0, 0, new Particle.DustOptions(teamColor, 0.8f));

    // Add buff-type specific particle every 3 seconds
    if (animationTick % 60 == 0 && status != CapturePointStatus.UNCAPPED) {
      Particle buffParticle = switch (type) {
        case SPEED -> Particle.CLOUD; // Fast moving particles for speed
        case REGEN -> Particle.HEART; // Hearts for regen
        case RESISTANCE -> Particle.CRIT; // Crit particles for resistance
      };

      // Spawn a small burst of buff-type particles
      world.spawnParticle(buffParticle, centerLoc.clone().add(0, 1, 0), 3, 0.3, 0.3, 0.3, 0.01);
    }

    // Add a subtle pulse when contested (players on point)
    if (!playersOnPoint.isEmpty() && capturingTeam != null) {
      // Ring of particles showing active capture
      for (int i = 0; i < 8; i++) {
        double ringAngle = (i / 8.0) * 2 * Math.PI;
        double ringRadius = 2.0;
        double ringX = centerLoc.getX() + Math.cos(ringAngle) * ringRadius;
        double ringZ = centerLoc.getZ() + Math.sin(ringAngle) * ringRadius;
        Location ringLoc = new Location(world, ringX, centerLoc.getY() + 0.1, ringZ);

        Color capturingColor = capturingTeam == CTFTeam.RED ? Color.RED : Color.BLUE;
        world.spawnParticle(
            Particle.DUST, ringLoc, 1, 0, 0, 0, 0, new Particle.DustOptions(capturingColor, 0.5f));
      }
    }
  }

  private void onCaptured(CTFMatch match, CTFTeam team) {
    // Point was successfully captured
    if (match == null || match.getLobby() == null) {
      return;
    }

    // Send capture message
    World world = match.getLobby().getWorld();
    if (world != null) {
      world.sendMessage(
          TextUtil.format(
              team.getColorCode()
                  + "&l"
                  + team.getName()
                  + " Team &fcaptured the &e"
                  + type.getName()
                  + " &fpoint!"));
    }

    // Play capture sound
    Location soundLoc = point.clone();
    if (soundLoc.getWorld() != null) {
      soundLoc.getWorld().playSound(soundLoc, Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.5f);
    }

    // Spawn particles at the capture point
    spawnCaptureParticles(team);
  }

  private void spawnCaptureParticles(CTFTeam team) {
    if (point == null || point.getWorld() == null) {
      return;
    }

    World world = point.getWorld();
    Location center = point.clone().add(0, 1, 0).toCenterLocation();

    // Create a burst of team-colored particles
    for (int i = 0; i < 20; i++) {
      double angle = (i / 20.0) * 2 * Math.PI;
      double radius = 2.0;
      double x = center.getX() + Math.cos(angle) * radius;
      double z = center.getZ() + Math.sin(angle) * radius;
      Location particleLoc = new Location(world, x, center.getY(), z);

      if (team == CTFTeam.RED) {
        world.spawnParticle(Particle.FLAME, particleLoc, 5, 0.1, 0.1, 0.1, 0.02);
        world.spawnParticle(
            Particle.DUST,
            particleLoc,
            3,
            0.1,
            0.1,
            0.1,
            new Particle.DustOptions(Color.RED, 1.5f));
      } else {
        world.spawnParticle(Particle.SOUL, particleLoc, 3, 0.1, 0.1, 0.1, 0.02);
        world.spawnParticle(
            Particle.DUST,
            particleLoc,
            3,
            0.1,
            0.1,
            0.1,
            new Particle.DustOptions(Color.BLUE, 1.5f));
      }
    }
  }

  public void applyBuffsToTeam(CTFMatch match, CTFTeam team) {
    if (match == null || status != getStatusFromTeam(team)) {
      return; // Only apply buffs if the team owns the point
    }

    Set<Player> teamPlayers = match.getTeam(team);
    if (teamPlayers == null) {
      return;
    }

    // Apply the buff based on the capture point type
    int duration = 20 * 60; // 60 seconds (infinite until they lose the point)

    for (Player player : teamPlayers) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      // Check if player already has this effect from the capture point
      PotionEffect existingEffect = player.getPotionEffect(type.getEffectType());
      int baseAmplifier = 0; // Default level 1 (amplifier 0)

      // Check if the existing effect is from a kit (duration is very long or infinite)
      // If they have a kit effect, we want to add 1 to that level
      // Otherwise, just give them the base level
      if (existingEffect != null && existingEffect.getDuration() > duration) {
        // This is a kit effect (longer duration than what we apply)
        // Don't touch it, they already have a permanent effect
        baseAmplifier = existingEffect.getAmplifier() + 1;
      } else if (existingEffect != null && existingEffect.getDuration() <= duration) {
        // This is our capture point effect, check if we already applied the boost
        // Only re-apply if duration is running low (less than 30 seconds)
        if (existingEffect.getDuration() > 20 * 30) {
          continue; // Effect still has plenty of time, skip
        }
        // Re-calculate base amplifier from kit effects by checking if they respawned recently
        baseAmplifier = existingEffect.getAmplifier();
      }

      // ambient = false, particles = false (hidden), icon = true (show in inventory)
      PotionEffect effect = new PotionEffect(type.getEffectType(), duration, baseAmplifier, false, false, true);
      player.addPotionEffect(effect);
    }
  }

  public void removeBuffsFromTeam(CTFMatch match, CTFTeam team) {
    if (match == null) {
      return;
    }

    Set<Player> teamPlayers = match.getTeam(team);
    if (teamPlayers == null) {
      return;
    }

    // Remove the capture point buff, but restore kit effects if they had them
    for (Player player : teamPlayers) {
      if (player == null || !player.isOnline()) {
        continue;
      }

      PotionEffect currentEffect = player.getPotionEffect(type.getEffectType());
      if (currentEffect == null) {
        continue; // No effect to remove
      }

      // Check if they have a boosted effect (amplifier > 0 means they likely had a base kit effect)
      // We need to restore their original kit effect
      player.removePotionEffect(type.getEffectType());

      // Re-apply the kit effect by re-equipping their class
      // This should be handled by the match's equipClass method
      // For now, we'll check if they had an amplifier > 0 and restore the base level
      if (currentEffect.getAmplifier() > 0) {
        // They had a boosted effect, restore to base level (amplifier - 1)
        // Use very long duration to indicate it's a kit effect
        int baseDuration = Integer.MAX_VALUE; // Infinite duration for kit effects
        int baseAmplifier = currentEffect.getAmplifier() - 1;

        PotionEffect kitEffect = new PotionEffect(
            type.getEffectType(),
            baseDuration,
            baseAmplifier,
            false,
            false,
            true);
        player.addPotionEffect(kitEffect);
      }
      // If amplifier was 0, they had no base kit effect, so just remove it completely
    }
  }

  private CapturePointStatus getStatusFromTeam(CTFTeam team) {
    return switch (team) {
      case RED -> CapturePointStatus.RED_TEAM;
      case BLUE -> CapturePointStatus.BLUE_TEAM;
    };
  }

  // Getters and setters
  public CapturePointStatus getStatus() {
    return status;
  }

  public void setStatus(CapturePointStatus status) {
    this.status = status;
    updateGlassVisual();
  }

  public CapturePointTypes getType() {
    return type;
  }

  public void setType(CapturePointTypes type) {
    this.type = type;
  }

  public Location getPoint() {
    return point;
  }

  public double getCaptureProgress() {
    return captureProgress;
  }

  public CTFTeam getCapturingTeam() {
    return capturingTeam;
  }

  public Set<UUID> getPlayersOnPoint() {
    return Collections.unmodifiableSet(playersOnPoint);
  }

  public void cleanup() {
    if (captureTask != null && !captureTask.isCancelled()) {
      captureTask.cancel();
    }
    playersOnPoint.clear();
    glassBlocks.clear();
  }
}
