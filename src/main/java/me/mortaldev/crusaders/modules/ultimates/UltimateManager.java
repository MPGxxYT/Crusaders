package me.mortaldev.crusaders.modules.ultimates;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.wrappers.UltimateComponentWrapper;
import me.mortaldev.crusaders.modules.buttons.Button;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.UltimateComponent;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Thread-safe singleton manager for ultimate abilities in the game.
 *
 * <p>Ultimates are powerful special abilities that players can activate during matches. Each
 * ultimate has a unique ID, icon, and execution behavior. This manager handles registration,
 * retrieval, and UI representation of ultimates.
 *
 * <p><b>Thread Safety:</b> All operations are thread-safe using ConcurrentHashMap.newKeySet().
 */
public class UltimateManager {

  private static class Singleton {
    private static final UltimateManager INSTANCE = new UltimateManager();
  }

  /**
   * Gets the singleton instance of UltimateManager.
   *
   * @return The UltimateManager instance
   */
  public static UltimateManager getInstance() {
    return Singleton.INSTANCE;
  }

  private UltimateManager() {}

  /** Thread-safe set of all registered ultimates */
  private final Set<Ultimate> ultimates = ConcurrentHashMap.newKeySet();

  /**
   * Creates a display ItemStack for an ultimate ability (typically for menu/selection UI).
   *
   * @param ultimate The ultimate to create an item for
   * @return ItemStack representing the ultimate with name, description, and lore
   */
  public ItemStack getItemStack(Ultimate ultimate) {
    return ItemStackHelper.builder(ultimate.getIconStack())
        .name("&3&l" + ultimate.getName())
        .addLore(
            ultimate.getDescription() == null || ultimate.getDescription().isEmpty()
                ? "&f<no description>"
                : "&f " + ultimate.getDescription())
        .addLore()
        .addLore("&7( click to edit )")
        .build();
  }

  public Button getButton() {
    return new Button("ultDiamond")
        .creator(
            player ->
                ItemStackHelper.builder(UltimateComponentWrapper.Ultimate.material())
                    .name(UltimateComponentWrapper.Ultimate.name() + " &7(right-click)")
                    .build())
        .consumer(
            event -> {
              Player player = event.getPlayer();
              Profile profile =
                  Main.getInstance().getServices().profiles().getByIDCreate(player.getUniqueId().toString());
              Optional<Ultimate> ultimateOptional =
                  UltimateManager.getInstance().getByID(profile.getUltimateID());
              if (ultimateOptional.isEmpty()) {
                Main.warn(
                    "ultDiamond button error - profile has invalid ultimate id or ultimate does not exist: "
                        + profile.getUltimateID());
                return;
              }
              ultimateOptional.get().execute(event);
              player.getInventory().setItem(event.getHand(), new ItemStack(Material.AIR));
              Lobby lobby = Main.getInstance().getServices().lobbyManager().getLobbyByPlayer(player);
              Match<?> match = lobby.getMatch();
              if (match == null) {
                Main.warn("ultDiamond button error - no match found");
                return;
              }
              Optional<UltimateComponent<MatchContext>> ultimateComponentOptional =
                  match.getContext().getComponent("ultimate");
              if (ultimateComponentOptional.isEmpty()) {
                Main.warn("ultDiamond button error - no ultimate component found");
                return;
              }
              UltimateComponent<MatchContext> ultimateComponent = ultimateComponentOptional.get();
              ultimateComponent.handleUltimateExecution();
            });
  }

  /**
   * Gets the set of all registered ultimates.
   *
   * @return Thread-safe set of ultimates
   */
  public Set<Ultimate> getSet() {
    return ultimates;
  }

  /**
   * Initializes and registers all default ultimates.
   *
   * <p>Called during plugin startup to populate the ultimate registry.
   */
  public void init() {
    ultimates.add(new ZeusWrathUltimate());
    ultimates.add(new BerserkerUltimate());
    ultimates.add(new AntiGravityUltimate());
    ultimates.add(new CurseOfBurdenUltimate());
    ultimates.add(new TailwindUltimate());
    ultimates.add(new GuardiansBlessingUltimate());
  }

  /**
   * Retrieves an ultimate by its unique ID.
   *
   * <p>ID comparison is case-insensitive.
   *
   * @param id The ultimate ID to search for
   * @return Optional containing the ultimate if found, empty otherwise
   */
  public Optional<Ultimate> getByID(String id) {
    return ultimates.stream().filter(ult -> ult.getId().equalsIgnoreCase(id)).findFirst();
  }
}
