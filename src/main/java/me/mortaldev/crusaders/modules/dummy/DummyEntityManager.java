package me.mortaldev.crusaders.modules.dummy;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import me.mortaldev.crusaders.Main;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * Manages all dummy entities in the plugin.
 * Provides methods for spawning, despawning, and retrieving dummies.
 */
public class DummyEntityManager {

  private static class Singleton {
    private static final DummyEntityManager INSTANCE = new DummyEntityManager();
  }

  public static DummyEntityManager getInstance() {
    return Singleton.INSTANCE;
  }

  private final Map<String, DummyEntity> dummiesById = new HashMap<>();
  private final Map<UUID, DummyEntity> dummiesByEntityUUID = new HashMap<>();

  private DummyEntityManager() {}

  /**
   * Spawns a new dummy entity at the specified location.
   *
   * @param id The unique identifier for this dummy
   * @param location The spawn location
   * @param ownerUUID The UUID of the player who spawned this dummy
   * @return The created DummyEntity, or null if a dummy with that ID already exists
   */
  public DummyEntity spawn(String id, Location location, UUID ownerUUID) {
    if (dummiesById.containsKey(id)) {
      Main.warn("Dummy with ID '" + id + "' already exists!");
      return null;
    }

    DummyEntity dummy = DummyEntity.spawn(id, location, ownerUUID);
    dummiesById.put(id, dummy);
    dummiesByEntityUUID.put(dummy.getEntityUUID(), dummy);

    Main.debugLog("Spawned dummy '" + id + "' at " + location);
    return dummy;
  }

  /**
   * Despawns and removes a dummy by its ID.
   *
   * @param id The dummy ID
   * @return true if the dummy was removed, false if not found
   */
  public boolean despawn(String id) {
    DummyEntity dummy = dummiesById.remove(id);
    if (dummy != null) {
      dummiesByEntityUUID.remove(dummy.getEntityUUID());
      dummy.remove();
      Main.debugLog("Despawned dummy '" + id + "'");
      return true;
    }
    return false;
  }

  /**
   * Despawns all dummy entities.
   */
  public void despawnAll() {
    for (DummyEntity dummy : dummiesById.values()) {
      dummy.remove();
    }
    dummiesById.clear();
    dummiesByEntityUUID.clear();
    Main.debugLog("Despawned all dummies");
  }

  /**
   * Gets a dummy by its ID.
   *
   * @param id The dummy ID
   * @return Optional containing the dummy, or empty if not found
   */
  public Optional<DummyEntity> getById(String id) {
    return Optional.ofNullable(dummiesById.get(id));
  }

  /**
   * Gets a dummy by its entity UUID.
   *
   * @param entityUUID The UUID of the ArmorStand entity
   * @return Optional containing the dummy, or empty if not found
   */
  public Optional<DummyEntity> getByEntityUUID(UUID entityUUID) {
    return Optional.ofNullable(dummiesByEntityUUID.get(entityUUID));
  }

  /**
   * Gets a dummy by its Entity.
   *
   * @param entity The entity
   * @return Optional containing the dummy, or empty if not found
   */
  public Optional<DummyEntity> getByEntity(Entity entity) {
    return getByEntityUUID(entity.getUniqueId());
  }

  /**
   * Checks if an entity is a dummy.
   *
   * @param entity The entity to check
   * @return true if the entity is a dummy
   */
  public boolean isDummy(Entity entity) {
    return dummiesByEntityUUID.containsKey(entity.getUniqueId());
  }

  /**
   * Gets all active dummies.
   *
   * @return Collection of all dummies
   */
  public Collection<DummyEntity> getAll() {
    return dummiesById.values();
  }

  /**
   * Gets all dummy IDs.
   *
   * @return Collection of all dummy IDs
   */
  public Collection<String> getAllIds() {
    return dummiesById.keySet();
  }

  /**
   * Checks if a dummy with the given ID exists.
   *
   * @param id The dummy ID
   * @return true if the dummy exists
   */
  public boolean exists(String id) {
    return dummiesById.containsKey(id);
  }
}
