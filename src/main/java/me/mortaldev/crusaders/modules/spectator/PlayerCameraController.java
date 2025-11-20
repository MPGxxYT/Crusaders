package me.mortaldev.crusaders.modules.spectator;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import me.mortaldev.crusaders.Main;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Controls camera locking for spectators using ProtocolLib.
 *
 * <p>This class handles the low-level camera locking mechanism that makes a spectator's camera
 * follow a target player's perspective. It uses ProtocolLib packets to lock the camera and manages
 * the visual state (invisibility, flight, etc.).
 */
public class PlayerCameraController {

  private final ProtocolManager protocolManager;

  public PlayerCameraController() {
    this.protocolManager = ProtocolLibrary.getProtocolManager();
  }

  /**
   * Locks a spectator's camera to a target player's perspective.
   *
   * <p>This sets up the spectator to see from the target's point of view using ProtocolLib
   * packets to send camera entity updates.
   *
   * @param spectator The player who is spectating
   * @param target The player to spectate
   */
  public void lockCamera(Player spectator, Player target) {
    if (spectator == null || target == null) {
      Main.warn("Cannot lock camera: spectator or target is null");
      return;
    }

    try {
      // Send ProtocolLib packet to lock camera
      PacketContainer packet = protocolManager.createPacket(PacketType.Play.Server.CAMERA);
      packet.getIntegers().write(0, target.getEntityId());
      protocolManager.sendServerPacket(spectator, packet);

      Main.debugLog(
          "Locked camera for " + spectator.getName() + " to " + target.getName());

    } catch (Exception e) {
      Main.severe("Error locking camera for " + spectator.getName() + " to " + target.getName());
      e.printStackTrace();
    }
  }

  /**
   * Unlocks a spectator's camera, returning it to their own perspective.
   *
   * @param spectator The spectator to unlock
   */
  public void unlockCamera(Player spectator) {
    if (spectator == null) {
      return;
    }

    try {
      // Send ProtocolLib packet to unlock camera (set to self)
      PacketContainer packet = protocolManager.createPacket(PacketType.Play.Server.CAMERA);
      packet.getIntegers().write(0, spectator.getEntityId());
      protocolManager.sendServerPacket(spectator, packet);

      Main.debugLog("Unlocked camera for " + spectator.getName());

    } catch (Exception e) {
      Main.severe("Error unlocking camera for " + spectator.getName());
      e.printStackTrace();
    }
  }

  /**
   * Sets up a player for spectating in PLAYER_CAM mode.
   *
   * <p>Configures the player's state for spectating:
   *
   * <ul>
   *   <li>Clears inventory
   *   <li>Sets hotbar to slot 4 (empty hand)
   *   <li>Enables flight in ADVENTURE mode
   *   <li>Applies invisibility effect
   * </ul>
   *
   * @param spectator The player to set up
   */
  public void setupSpectatorMode(Player spectator) {
    if (spectator == null) {
      return;
    }

    // Clear inventory
    spectator.getInventory().clear();

    // Lock hotbar to slot 4 (empty slot, so no hand is visible)
    spectator.getInventory().setHeldItemSlot(4);

    // Set to ADVENTURE mode with flight
    spectator.setGameMode(GameMode.ADVENTURE);
    spectator.setAllowFlight(true);
    spectator.setFlying(true);

    // Add invisibility effect to hide hand/body
    spectator.addPotionEffect(
        new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
  }

  /**
   * Sets up a player for free cam mode.
   *
   * <p>Uses ADVENTURE mode with unlocked camera for free-flying spectator mode.
   *
   * @param spectator The player to set up
   */
  public void setupFreeCamMode(Player spectator) {
    if (spectator == null) {
      return;
    }

    // Unlock camera first
    unlockCamera(spectator);

    // Clear inventory
    spectator.getInventory().clear();

    // Set to adventure gamemode with flight
    spectator.setGameMode(GameMode.ADVENTURE);
    spectator.setAllowFlight(true);
    spectator.setFlying(true);

    // Keep invisibility effect for free cam
    spectator.addPotionEffect(
        new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
  }

  /**
   * Cleans up spectator mode, removing effects and unlocking camera.
   *
   * @param spectator The spectator to clean up
   */
  public void cleanup(Player spectator) {
    if (spectator == null) {
      return;
    }

    // Unlock camera
    unlockCamera(spectator);

    // Remove invisibility effect
    spectator.removePotionEffect(PotionEffectType.INVISIBILITY);

    // Gamemode will be restored by session state restoration
  }
}
