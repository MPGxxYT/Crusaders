package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

/**
 * Tracks damage dealt to players for kill/assist attribution.
 * Damage records expire after 10 seconds.
 */
public class DamageTracker {

  private static final long DAMAGE_EXPIRE_TIME = 10_000; // 10 seconds in milliseconds

  // victim UUID -> list of damage records
  private final Map<UUID, List<DamageRecord>> damageMap = new ConcurrentHashMap<>();

  /**
   * Records damage dealt to a victim.
   *
   * @param victim The player who took damage
   * @param attacker The player who dealt damage
   * @param damage The amount of damage dealt
   */
  public void recordDamage(Player victim, Player attacker, double damage) {
    if (victim == null || attacker == null || victim.equals(attacker)) {
      return;
    }

    UUID victimId = victim.getUniqueId();
    damageMap.putIfAbsent(victimId, new ArrayList<>());

    List<DamageRecord> records = damageMap.get(victimId);
    records.add(new DamageRecord(attacker.getUniqueId(), attacker.getName(), damage, System.currentTimeMillis()));

    // Clean up expired records
    cleanExpiredRecords(victimId);
  }

  /**
   * Gets the player who dealt the killing blow (last hit).
   *
   * @param victim The player who died
   * @return The killer Player, or null if natural death or killer is offline
   */
  public Player getKiller(Player victim) {
    if (victim == null) {
      return null;
    }

    List<DamageRecord> records = damageMap.get(victim.getUniqueId());
    if (records == null || records.isEmpty()) {
      return null;
    }

    cleanExpiredRecords(victim.getUniqueId());
    records = damageMap.get(victim.getUniqueId());

    if (records == null || records.isEmpty()) {
      return null;
    }

    // Last hit is the killer
    DamageRecord lastHit = records.get(records.size() - 1);
    return org.bukkit.Bukkit.getPlayer(lastHit.attackerId);
  }

  /**
   * Gets the player who dealt the killing blow (last hit).
   *
   * @param victim The player who died
   * @return The killer's name, or null if natural death
   */
  public String getKillerName(Player victim) {
    if (victim == null) {
      return null;
    }

    List<DamageRecord> records = damageMap.get(victim.getUniqueId());
    if (records == null || records.isEmpty()) {
      return null;
    }

    cleanExpiredRecords(victim.getUniqueId());
    records = damageMap.get(victim.getUniqueId());

    if (records == null || records.isEmpty()) {
      return null;
    }

    // Last hit is the killer
    DamageRecord lastHit = records.get(records.size() - 1);
    return lastHit.attackerName;
  }

  /**
   * Gets the player who dealt the most damage (excluding the killer).
   *
   * @param victim The player who died
   * @return The assist Player, or null if no assist or assist is offline
   */
  public Player getAssist(Player victim) {
    if (victim == null) {
      return null;
    }

    List<DamageRecord> records = damageMap.get(victim.getUniqueId());
    if (records == null || records.size() < 2) {
      return null; // Need at least 2 attackers for an assist
    }

    cleanExpiredRecords(victim.getUniqueId());
    records = damageMap.get(victim.getUniqueId());

    if (records == null || records.size() < 2) {
      return null;
    }

    // Get killer ID
    UUID killerId = records.get(records.size() - 1).attackerId;

    // Sum damage by each attacker (excluding killer)
    Map<UUID, Double> totalDamageByAttacker = new HashMap<>();

    for (DamageRecord record : records) {
      if (!record.attackerId.equals(killerId)) {
        totalDamageByAttacker.merge(record.attackerId, record.damage, Double::sum);
      }
    }

    if (totalDamageByAttacker.isEmpty()) {
      return null;
    }

    // Find attacker with most damage
    UUID assistId = totalDamageByAttacker.entrySet().stream()
        .max(Map.Entry.comparingByValue())
        .map(Map.Entry::getKey)
        .orElse(null);

    return assistId != null ? org.bukkit.Bukkit.getPlayer(assistId) : null;
  }

  /**
   * Gets the player who dealt the most damage (excluding the killer).
   *
   * @param victim The player who died
   * @return The assist player's name, or null if no assist
   */
  public String getAssistName(Player victim) {
    if (victim == null) {
      return null;
    }

    List<DamageRecord> records = damageMap.get(victim.getUniqueId());
    if (records == null || records.size() < 2) {
      return null; // Need at least 2 attackers for an assist
    }

    cleanExpiredRecords(victim.getUniqueId());
    records = damageMap.get(victim.getUniqueId());

    if (records == null || records.size() < 2) {
      return null;
    }

    // Get killer ID
    UUID killerId = records.get(records.size() - 1).attackerId;

    // Sum damage by each attacker (excluding killer)
    Map<UUID, Double> totalDamageByAttacker = new HashMap<>();
    Map<UUID, String> attackerNames = new HashMap<>();

    for (DamageRecord record : records) {
      if (!record.attackerId.equals(killerId)) {
        totalDamageByAttacker.merge(record.attackerId, record.damage, Double::sum);
        attackerNames.put(record.attackerId, record.attackerName);
      }
    }

    if (totalDamageByAttacker.isEmpty()) {
      return null;
    }

    // Find attacker with most damage
    UUID assistId = totalDamageByAttacker.entrySet().stream()
        .max(Map.Entry.comparingByValue())
        .map(Map.Entry::getKey)
        .orElse(null);

    return assistId != null ? attackerNames.get(assistId) : null;
  }

  /**
   * Clears all damage records for a player.
   *
   * @param victim The player to clear records for
   */
  public void clearDamage(Player victim) {
    if (victim != null) {
      damageMap.remove(victim.getUniqueId());
    }
  }

  /**
   * Clears all damage records.
   */
  public void clearAll() {
    damageMap.clear();
  }

  /**
   * Removes expired damage records for a victim.
   *
   * @param victimId The victim's UUID
   */
  private void cleanExpiredRecords(UUID victimId) {
    List<DamageRecord> records = damageMap.get(victimId);
    if (records == null) {
      return;
    }

    long currentTime = System.currentTimeMillis();
    records.removeIf(record -> (currentTime - record.timestamp) > DAMAGE_EXPIRE_TIME);

    if (records.isEmpty()) {
      damageMap.remove(victimId);
    }
  }

  /**
   * Represents a single damage event.
   */
  private static class DamageRecord {
    final UUID attackerId;
    final String attackerName;
    final double damage;
    final long timestamp;

    DamageRecord(UUID attackerId, String attackerName, double damage, long timestamp) {
      this.attackerId = attackerId;
      this.attackerName = attackerName;
      this.damage = damage;
      this.timestamp = timestamp;
    }
  }
}
