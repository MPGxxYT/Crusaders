package me.mortaldev.crusaders.modules.holos;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.comphenix.protocol.wrappers.WrappedDataValue;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crudapi.CRUDManager;
import me.mortaldev.crudapi.loading.AutoRegister;
import me.mortaldev.crudapi.loading.CRUDRegistry;
import me.mortaldev.crusaders.Main;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Central manager for all holograms.
 * Handles spawning, despawning, updating, and per-player packet management.
 */
@AutoRegister
public class HologramManager extends CRUDManager<Hologram> {

  // Active entities tracking
  private final Map<String, TextDisplay> activeDisplays = new HashMap<>();
  private final Map<String, Interaction> activeInteractions = new HashMap<>(); // holoId -> Interaction entity
  private final Map<UUID, String> interactionToHologram = new HashMap<>(); // Interaction UUID -> holoId
  private final Map<String, BukkitTask> updateTasks = new HashMap<>();

  // Per-player holograms (packet-based, no real entity)
  private final Map<String, Map<UUID, Integer>> perPlayerEntityIds = new HashMap<>(); // holoId -> (playerUUID -> fakeEntityId)

  private final ProtocolManager protocolManager;
  private int nextFakeEntityId = -1000; // Negative IDs for fake entities

  private static class Singleton {
    private static final HologramManager INSTANCE = new HologramManager();
  }

  public static HologramManager getInstance() {
    return Singleton.INSTANCE;
  }

  private HologramManager() {
    CRUDRegistry.getInstance().register(this);
    this.protocolManager = ProtocolLibrary.getProtocolManager();
  }

  @Override
  public Hologram getNewInstance(String id) {
    return Hologram.create(id);
  }

  @Override
  public CRUD<Hologram> getCRUD() {
    return HologramCRUD.getInstance();
  }

  @Override
  public void log(String string) {
    Main.log(string);
  }

  // Core operations

  /**
   * Spawns a hologram in the world.
   *
   * @param hologram The hologram to spawn
   * @return The spawned hologram
   */
  public Hologram spawn(Hologram hologram) {
    if (hologram == null || hologram.getLocation() == null) {
      Main.warn("Cannot spawn hologram: null or missing location");
      return hologram;
    }

    // Despawn existing if already spawned
    if (activeDisplays.containsKey(hologram.getId())) {
      despawn(hologram.getId());
    }

    Location location = hologram.getLocation();
    World world = location.getWorld();
    if (world == null) {
      Main.warn("Cannot spawn hologram: world is null");
      return hologram;
    }

    // Handle per-player holograms differently
    if (hologram.isPerPlayer()) {
      spawnPerPlayer(hologram);
    } else {
      spawnGlobal(hologram);
    }

    // Start update task if configured
    if (hologram.hasUpdateTask()) {
      startUpdateTask(hologram);
    }

    // Add to cache (don't save to file yet)
    if (getByID(hologram.getId()).isEmpty()) {
      add(hologram, false);
    }

    // Save to file only if persistent
    if (hologram.isPersistent()) {
      update(hologram, true);
    }

    return hologram;
  }

  private void spawnGlobal(Hologram hologram) {
    Location location = hologram.getLocation();
    World world = location.getWorld();

    // Spawn TextDisplay
    TextDisplay display = (TextDisplay) world.spawnEntity(location, EntityType.TEXT_DISPLAY);
    display.text(hologram.toComponent());
    display.setBillboard(hologram.getBillboard());
    display.setShadowed(false);
    display.setDefaultBackground(false);
    display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
    display.setTransformation(createTransformation(hologram.getScale()));

    hologram.setTextDisplayUUID(display.getUniqueId());
    activeDisplays.put(hologram.getId(), display);

    // Spawn interaction entities for buttons
    spawnButtonInteractions(hologram);
  }

  private void spawnPerPlayer(Hologram hologram) {
    // For per-player holograms, we send packets to each player
    Map<UUID, Integer> entityIds = new HashMap<>();
    perPlayerEntityIds.put(hologram.getId(), entityIds);

    for (Player player : Bukkit.getOnlinePlayers()) {
      if (hologram.isVisibleTo(player)) {
        int entityId = nextFakeEntityId--;
        entityIds.put(player.getUniqueId(), entityId);
        sendSpawnPacket(player, hologram, entityId);
      }
    }

    // Still spawn real interaction entities for buttons (they work globally)
    spawnButtonInteractions(hologram);
  }

  private void spawnButtonInteractions(Hologram hologram) {
    // Only spawn interaction if hologram has buttons
    if (hologram.getAllButtons().isEmpty()) {
      return;
    }

    Location baseLoc = hologram.getLocation();
    float scale = hologram.getScale();
    float lineHeight = 0.3f * scale;

    // Calculate hologram bounds
    int totalRows = hologram.getRowCount();
    float totalHeight = totalRows * lineHeight;

    // Calculate max width from all rows
    float maxWidth = 0;
    for (HologramRow row : hologram.getRows()) {
      float rowWidth = row.getTotalWidth(scale);
      if (rowWidth > maxWidth) {
        maxWidth = rowWidth;
      }
    }

    // Minimum bounds
    if (maxWidth < 0.5f) maxWidth = 0.5f;
    if (totalHeight < 0.3f) totalHeight = 0.3f;

    // Spawn single Interaction entity covering the whole hologram
    // Position at the bottom-center of the hologram bounds
    Location interactionLoc = baseLoc.clone();
    interactionLoc.setY(baseLoc.getY() - (totalHeight / 2));

    Interaction interaction = (Interaction) baseLoc.getWorld().spawnEntity(
        interactionLoc, EntityType.INTERACTION);

    interaction.setInteractionWidth(maxWidth);
    interaction.setInteractionHeight(totalHeight);
    interaction.setResponsive(true);

    activeInteractions.put(hologram.getId(), interaction);
    interactionToHologram.put(interaction.getUniqueId(), hologram.getId());
  }

  /**
   * Despawns a hologram.
   *
   * @param id The hologram ID
   */
  public void despawn(String id) {
    despawn(id, true);
  }

  /**
   * Despawns a hologram.
   *
   * @param id The hologram ID
   * @param removeFromManager Whether to remove from the manager (and delete file if persistent)
   */
  public void despawn(String id, boolean removeFromManager) {
    Hologram hologram = getByID(id).orElse(null);
    if (hologram == null) {
      return;
    }

    // Stop update task
    stopUpdateTask(id);

    // Remove global display
    TextDisplay display = activeDisplays.remove(id);
    if (display != null && display.isValid()) {
      display.remove();
    }
    hologram.setTextDisplayUUID(null);

    // Remove per-player packets
    Map<UUID, Integer> entityIds = perPlayerEntityIds.remove(id);
    if (entityIds != null) {
      for (Map.Entry<UUID, Integer> entry : entityIds.entrySet()) {
        Player player = Bukkit.getPlayer(entry.getKey());
        if (player != null && player.isOnline()) {
          sendDespawnPacket(player, entry.getValue());
        }
      }
    }

    // Remove interaction entity
    Interaction interaction = activeInteractions.remove(id);
    if (interaction != null) {
      interactionToHologram.remove(interaction.getUniqueId());
      if (interaction.isValid()) {
        interaction.remove();
      }
    }

    // Remove from manager (deletes file if persistent)
    if (removeFromManager) {
      remove(hologram);
    }
  }

  /**
   * Despawns all active holograms and removes them from manager.
   */
  public void despawnAll() {
    despawnAll(true);
  }

  /**
   * Despawns all active holograms.
   *
   * @param removeFromManager Whether to remove from manager (and delete files)
   */
  public void despawnAll(boolean removeFromManager) {
    // Copy keys to avoid concurrent modification
    for (String id : new ArrayList<>(activeDisplays.keySet())) {
      despawn(id, removeFromManager);
    }
    for (String id : new ArrayList<>(perPlayerEntityIds.keySet())) {
      despawn(id, removeFromManager);
    }
  }

  /**
   * Respawns all persistent holograms.
   * Call this on plugin enable.
   */
  public void respawnPersistent() {
    for (Hologram hologram : getSet()) {
      if (hologram.isPersistent()) {
        spawn(hologram);
      }
    }
  }

  /**
   * Updates a hologram's display without respawning.
   *
   * @param hologram The hologram to update
   */
  public void refresh(Hologram hologram) {
    if (hologram == null) {
      return;
    }

    // Update global display
    TextDisplay display = activeDisplays.get(hologram.getId());
    if (display != null && display.isValid()) {
      display.text(hologram.toComponent());
      display.setBillboard(hologram.getBillboard());
      display.setTransformation(createTransformation(hologram.getScale()));
    }

    // Update per-player displays
    Map<UUID, Integer> entityIds = perPlayerEntityIds.get(hologram.getId());
    if (entityIds != null) {
      for (Map.Entry<UUID, Integer> entry : entityIds.entrySet()) {
        Player player = Bukkit.getPlayer(entry.getKey());
        if (player != null && player.isOnline()) {
          Component content = hologram.toComponentForPlayer(player.getUniqueId());
          sendMetadataPacket(player, entry.getValue(), content);
        }
      }
    }

    // Update interaction entity (respawn with new bounds)
    Interaction oldInteraction = activeInteractions.remove(hologram.getId());
    if (oldInteraction != null) {
      interactionToHologram.remove(oldInteraction.getUniqueId());
      if (oldInteraction.isValid()) {
        oldInteraction.remove();
      }
    }
    spawnButtonInteractions(hologram);

    // Save if persistent
    if (hologram.isPersistent()) {
      update(hologram);
    }
  }

  // Query methods

  /**
   * Gets a hologram by ID.
   *
   * @param id The hologram ID
   * @return Optional containing the hologram
   */
  public Optional<Hologram> get(String id) {
    return getByID(id);
  }

  /**
   * Gets a hologram by its TextDisplay entity UUID.
   *
   * @param displayUUID The TextDisplay UUID
   * @return Optional containing the hologram
   */
  public Optional<Hologram> getByEntity(UUID displayUUID) {
    for (Map.Entry<String, TextDisplay> entry : activeDisplays.entrySet()) {
      if (entry.getValue().getUniqueId().equals(displayUUID)) {
        return getByID(entry.getKey());
      }
    }
    return Optional.empty();
  }

  /**
   * Gets the hologram associated with an Interaction entity.
   *
   * @param interactionUUID The Interaction entity UUID
   * @return Optional containing the hologram
   */
  public Optional<Hologram> getHologramByInteraction(UUID interactionUUID) {
    String holoId = interactionToHologram.get(interactionUUID);
    if (holoId == null) {
      return Optional.empty();
    }
    return getByID(holoId);
  }

  /**
   * Finds which button was clicked based on player's look direction and hologram structure.
   *
   * @param hologram The hologram that was interacted with
   * @param player The player who clicked
   * @return Optional containing the clicked button
   */
  public Optional<HologramButton> getClickedButton(Hologram hologram, Player player) {
    Location holoLoc = hologram.getLocation();
    Location eyeLoc = player.getEyeLocation();
    Vector direction = eyeLoc.getDirection().normalize();

    // Calculate the plane normal based on billboard mode
    Vector planeNormal = calculatePlaneNormal(hologram, player);

    // Find intersection point with the hologram plane
    Vector intersection = rayPlaneIntersection(
        eyeLoc.toVector(),
        direction,
        holoLoc.toVector(),
        planeNormal
    );

    if (intersection == null) {
      return Optional.empty();
    }

    // Convert intersection to local coordinates relative to hologram center
    Vector localPoint = intersection.subtract(holoLoc.toVector());

    // Rotate local point back to "standard" orientation (facing +Z)
    // This undoes the billboard rotation so we can use simple 2D coordinates
    Vector flatPoint = unrotateBillboard(localPoint, hologram, player);

    // Now flatPoint.x is horizontal offset, flatPoint.y is vertical offset
    float scale = hologram.getScale();
    float lineHeight = 0.3f * scale;

    // Calculate which row was clicked
    int totalRows = hologram.getRowCount();
    float totalHeight = totalRows * lineHeight;
    float topY = totalHeight / 2;

    // Y coordinate: positive is up, rows go from top to bottom
    float clickY = (float) flatPoint.getY();
    int rowIndex = (int) ((topY - clickY) / lineHeight);

    if (rowIndex < 0 || rowIndex >= totalRows) {
      return Optional.empty();
    }

    // Get the row and find which element was clicked
    HologramRow row = hologram.getRow(rowIndex);
    if (row == null) {
      return Optional.empty();
    }

    // Calculate X position within the row
    float clickX = (float) flatPoint.getX();
    List<Float> offsets = row.calculateElementOffsets(scale);
    List<HologramElement> elements = row.getElements();

    for (int i = 0; i < elements.size(); i++) {
      HologramElement element = elements.get(i);
      if (element instanceof HologramButtonElement) {
        HologramButton button = ((HologramButtonElement) element).getButton();
        float elementCenter = offsets.get(i);
        float halfWidth = button.getEffectiveWidth(scale) / 2;

        if (clickX >= elementCenter - halfWidth && clickX <= elementCenter + halfWidth) {
          return Optional.of(button);
        }
      }
    }

    return Optional.empty();
  }

  /**
   * Calculates the plane normal for the hologram based on billboard mode.
   */
  private Vector calculatePlaneNormal(Hologram hologram, Player player) {
    Location holoLoc = hologram.getLocation();
    Location playerLoc = player.getLocation();

    switch (hologram.getBillboard()) {
      case CENTER:
        // Face directly at player
        return playerLoc.toVector().subtract(holoLoc.toVector()).normalize();

      case VERTICAL:
        // Face player horizontally only (rotate around Y axis)
        Vector toPlayer = playerLoc.toVector().subtract(holoLoc.toVector());
        toPlayer.setY(0);
        if (toPlayer.lengthSquared() < 0.001) {
          return new Vector(0, 0, 1); // Default facing
        }
        return toPlayer.normalize();

      case HORIZONTAL:
        // Face up/down based on player position
        return new Vector(0, 1, 0);

      case FIXED:
      default:
        // Use hologram's facing direction (from location yaw)
        float yaw = holoLoc.getYaw();
        double radians = Math.toRadians(yaw);
        return new Vector(-Math.sin(radians), 0, Math.cos(radians));
    }
  }

  /**
   * Calculates ray-plane intersection point.
   */
  private Vector rayPlaneIntersection(Vector rayOrigin, Vector rayDir, Vector planePoint, Vector planeNormal) {
    double denom = planeNormal.dot(rayDir);
    if (Math.abs(denom) < 0.0001) {
      return null; // Ray is parallel to plane
    }

    Vector diff = planePoint.clone().subtract(rayOrigin);
    double t = diff.dot(planeNormal) / denom;

    if (t < 0) {
      return null; // Intersection is behind the ray origin
    }

    return rayOrigin.clone().add(rayDir.clone().multiply(t));
  }

  /**
   * Unrotates a point from billboard orientation back to standard orientation.
   */
  private Vector unrotateBillboard(Vector point, Hologram hologram, Player player) {
    Location holoLoc = hologram.getLocation();
    Location playerLoc = player.getLocation();

    switch (hologram.getBillboard()) {
      case CENTER: {
        // Full rotation to face player
        Vector toPlayer = playerLoc.toVector().subtract(holoLoc.toVector());
        double yaw = Math.atan2(toPlayer.getX(), toPlayer.getZ());
        double pitch = Math.atan2(toPlayer.getY(), Math.sqrt(toPlayer.getX() * toPlayer.getX() + toPlayer.getZ() * toPlayer.getZ()));

        // Rotate point by -yaw around Y, then -pitch around X
        Vector rotated = rotateY(point, -yaw);
        rotated = rotateX(rotated, -pitch);
        return rotated;
      }

      case VERTICAL: {
        // Horizontal rotation only
        Vector toPlayer = playerLoc.toVector().subtract(holoLoc.toVector());
        toPlayer.setY(0);
        if (toPlayer.lengthSquared() < 0.001) {
          return point;
        }
        double yaw = Math.atan2(toPlayer.getX(), toPlayer.getZ());
        return rotateY(point, -yaw);
      }

      case HORIZONTAL:
        // No horizontal rotation needed, but may need to handle vertical
        return point;

      case FIXED:
      default:
        // Rotate by hologram's yaw
        float yaw = holoLoc.getYaw();
        return rotateY(point, -Math.toRadians(yaw));
    }
  }

  private Vector rotateY(Vector v, double angle) {
    double cos = Math.cos(angle);
    double sin = Math.sin(angle);
    return new Vector(
        v.getX() * cos - v.getZ() * sin,
        v.getY(),
        v.getX() * sin + v.getZ() * cos
    );
  }

  private Vector rotateX(Vector v, double angle) {
    double cos = Math.cos(angle);
    double sin = Math.sin(angle);
    return new Vector(
        v.getX(),
        v.getY() * cos - v.getZ() * sin,
        v.getY() * sin + v.getZ() * cos
    );
  }

  /**
   * Gets all active holograms.
   *
   * @return Collection of all holograms
   */
  public Collection<Hologram> getAllActive() {
    List<Hologram> active = new ArrayList<>();
    for (String id : activeDisplays.keySet()) {
      getByID(id).ifPresent(active::add);
    }
    for (String id : perPlayerEntityIds.keySet()) {
      if (!activeDisplays.containsKey(id)) {
        getByID(id).ifPresent(active::add);
      }
    }
    return Collections.unmodifiableCollection(active);
  }

  // Update task management

  /**
   * Starts the update task for a hologram.
   *
   * @param hologram The hologram
   */
  public void startUpdateTask(Hologram hologram) {
    if (!hologram.hasUpdateTask()) {
      return;
    }

    // Cancel existing task
    stopUpdateTask(hologram.getId());

    BukkitTask task = new BukkitRunnable() {
      @Override
      public void run() {
        if (getByID(hologram.getId()).isEmpty()) {
          cancel();
          return;
        }
        hologram.runUpdate();
        refresh(hologram);
      }
    }.runTaskTimer(Main.getInstance(), hologram.getUpdateInterval(), hologram.getUpdateInterval());

    updateTasks.put(hologram.getId(), task);
  }

  /**
   * Stops the update task for a hologram.
   *
   * @param id The hologram ID
   */
  public void stopUpdateTask(String id) {
    BukkitTask task = updateTasks.remove(id);
    if (task != null) {
      task.cancel();
    }
  }

  // Per-player management

  /**
   * Shows a per-player hologram to a player.
   *
   * @param hologram The hologram
   * @param player The player
   */
  public void showToPlayer(Hologram hologram, Player player) {
    if (!hologram.isPerPlayer()) {
      return;
    }

    hologram.addViewer(player.getUniqueId());

    Map<UUID, Integer> entityIds = perPlayerEntityIds.get(hologram.getId());
    if (entityIds == null) {
      entityIds = new HashMap<>();
      perPlayerEntityIds.put(hologram.getId(), entityIds);
    }

    if (!entityIds.containsKey(player.getUniqueId())) {
      int entityId = nextFakeEntityId--;
      entityIds.put(player.getUniqueId(), entityId);
      sendSpawnPacket(player, hologram, entityId);
    }
  }

  /**
   * Hides a per-player hologram from a player.
   *
   * @param hologram The hologram
   * @param player The player
   */
  public void hideFromPlayer(Hologram hologram, Player player) {
    hologram.removeViewer(player.getUniqueId());

    Map<UUID, Integer> entityIds = perPlayerEntityIds.get(hologram.getId());
    if (entityIds != null) {
      Integer entityId = entityIds.remove(player.getUniqueId());
      if (entityId != null) {
        sendDespawnPacket(player, entityId);
      }
    }
  }

  /**
   * Updates a player's view of a per-player hologram.
   *
   * @param hologram The hologram
   * @param player The player
   */
  public void updateForPlayer(Hologram hologram, Player player) {
    Map<UUID, Integer> entityIds = perPlayerEntityIds.get(hologram.getId());
    if (entityIds == null) {
      return;
    }

    Integer entityId = entityIds.get(player.getUniqueId());
    if (entityId != null) {
      Component content = hologram.toComponentForPlayer(player.getUniqueId());
      sendMetadataPacket(player, entityId, content);
    }
  }

  // Packet methods

  private void sendSpawnPacket(Player player, Hologram hologram, int entityId) {
    try {
      Location loc = hologram.getLocation();

      // Spawn entity packet
      PacketContainer spawnPacket = protocolManager.createPacket(PacketType.Play.Server.SPAWN_ENTITY);
      spawnPacket.getIntegers().write(0, entityId); // Entity ID
      spawnPacket.getUUIDs().write(0, UUID.randomUUID()); // Entity UUID
      spawnPacket.getEntityTypeModifier().write(0, EntityType.TEXT_DISPLAY);
      spawnPacket.getDoubles()
          .write(0, loc.getX())
          .write(1, loc.getY())
          .write(2, loc.getZ());

      protocolManager.sendServerPacket(player, spawnPacket);

      // Send metadata
      Component content = hologram.toComponentForPlayer(player.getUniqueId());
      sendMetadataPacket(player, entityId, content);

    } catch (Exception e) {
      Main.severe("Error sending spawn packet to " + player.getName());
      e.printStackTrace();
    }
  }

  private void sendMetadataPacket(Player player, int entityId, Component content) {
    try {
      PacketContainer metadataPacket = protocolManager.createPacket(PacketType.Play.Server.ENTITY_METADATA);
      metadataPacket.getIntegers().write(0, entityId);

      // Create metadata values
      List<WrappedDataValue> dataValues = new ArrayList<>();

      // Text content (index 23 for TextDisplay)
      String json = GsonComponentSerializer.gson().serialize(content);
      WrappedChatComponent chatComponent = WrappedChatComponent.fromJson(json);
      dataValues.add(new WrappedDataValue(23,
          WrappedDataWatcher.Registry.getChatComponentSerializer(true),
          Optional.of(chatComponent.getHandle())));

      metadataPacket.getDataValueCollectionModifier().write(0, dataValues);
      protocolManager.sendServerPacket(player, metadataPacket);

    } catch (Exception e) {
      Main.severe("Error sending metadata packet to " + player.getName());
      e.printStackTrace();
    }
  }

  private void sendDespawnPacket(Player player, int entityId) {
    try {
      PacketContainer destroyPacket = protocolManager.createPacket(PacketType.Play.Server.ENTITY_DESTROY);
      destroyPacket.getIntLists().write(0, Collections.singletonList(entityId));
      protocolManager.sendServerPacket(player, destroyPacket);
    } catch (Exception e) {
      Main.severe("Error sending despawn packet to " + player.getName());
      e.printStackTrace();
    }
  }

  private Transformation createTransformation(float scale) {
    return new Transformation(
        new Vector3f(0, 0, 0),
        new AxisAngle4f(),
        new Vector3f(scale, scale, scale),
        new AxisAngle4f()
    );
  }

  /**
   * Handles a player joining - shows per-player holograms.
   *
   * @param player The player who joined
   */
  public void onPlayerJoin(Player player) {
    for (String holoId : perPlayerEntityIds.keySet()) {
      getByID(holoId).ifPresent(hologram -> {
        if (hologram.isVisibleTo(player)) {
          Map<UUID, Integer> entityIds = perPlayerEntityIds.get(holoId);
          int entityId = nextFakeEntityId--;
          entityIds.put(player.getUniqueId(), entityId);
          sendSpawnPacket(player, hologram, entityId);
        }
      });
    }
  }

  /**
   * Handles a player leaving - cleanup.
   *
   * @param player The player who left
   */
  public void onPlayerQuit(Player player) {
    UUID uuid = player.getUniqueId();
    for (Map<UUID, Integer> entityIds : perPlayerEntityIds.values()) {
      entityIds.remove(uuid);
    }
  }
}
