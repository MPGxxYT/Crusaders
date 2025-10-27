package me.mortaldev.crusaders.modules.match.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.World;

/**
 * Shared context for all match components. Provides access to the lobby, world, and component
 * storage.
 *
 * <p>Components can store and retrieve data from the context using the data map.
 */
public class MatchContext {

  private final Lobby lobby;
  private final Map<String, IMatchComponent<? extends MatchContext>> components = new HashMap<>();
  private final Map<String, Object> data = new HashMap<>();
  private volatile boolean ended = false;

  public MatchContext(Lobby lobby) {
    this.lobby = lobby;
  }

  /**
   * Gets the lobby associated with this match.
   *
   * @return The lobby
   */
  public Lobby getLobby() {
    return lobby;
  }

  /**
   * Gets the world where the match is taking place.
   *
   * @return The world, or null if lobby has no world
   */
  public World getWorld() {
    return lobby != null ? lobby.getWorld() : null;
  }

  /**
   * Registers a component with this context.
   *
   * @param component The component to register
   */
  public void registerComponent(IMatchComponent<? extends MatchContext> component) {
    components.put(component.getComponentId(), component);
  }

  /**
   * Gets a component by its ID.
   *
   * @param componentId The component ID
   * @param <T> The component type
   * @return Optional containing the component if found
   */
  @SuppressWarnings("unchecked")
  public <T extends IMatchComponent<?>> Optional<T> getComponent(String componentId) {
    return Optional.ofNullable((T) components.get(componentId));
  }

  /**
   * Stores data in the context.
   *
   * @param key The data key
   * @param value The data value
   */
  public void setData(String key, Object value) {
    data.put(key, value);
  }

  /**
   * Retrieves data from the context.
   *
   * @param key The data key
   * @param <T> The data type
   * @return Optional containing the data if found
   */
  @SuppressWarnings("unchecked")
  public <T> Optional<T> getData(String key) {
    return Optional.ofNullable((T) data.get(key));
  }

  /**
   * Retrieves data from the context with a default value.
   *
   * @param key The data key
   * @param defaultValue The default value if not found
   * @param <T> The data type
   * @return The data value or default
   */
  @SuppressWarnings("unchecked")
  public <T> T getData(String key, T defaultValue) {
    return (T) data.getOrDefault(key, defaultValue);
  }

  /**
   * Checks if the match has ended.
   *
   * @return true if match has ended
   */
  public boolean isEnded() {
    return ended;
  }

  /**
   * Marks the match as ended.
   */
  public void setEnded(boolean ended) {
    this.ended = ended;
  }

  /**
   * Clears all data from the context.
   */
  public void clearData() {
    data.clear();
  }
}