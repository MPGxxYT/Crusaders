package me.mortaldev.crusaders.menus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * A quick and easy selection menu for choosing from a collection of data. Uses builder pattern for
 * clean, reusable creation.
 *
 * <h2>Usage Examples:</h2>
 *
 * <h3>Basic Example - Select from enum values:</h3>
 *
 * <pre>{@code
 * QuickSelectionMenu.builder(Arrays.asList(GearType.values()))
 *     .title("&3Select Gear Type")
 *     .toItemStack(gearType ->
 *         ItemStackHelper.builder(gearType.getBaseMaterial())
 *             .name("&3&l" + gearType.getDisplayName())
 *             .build())
 *     .onSelect((gearType, player) -> {
 *         player.sendMessage("You selected: " + gearType.name());
 *     })
 *     .open(player);
 * }</pre>
 *
 * <h3>With Return Menu:</h3>
 *
 * <pre>{@code
 * QuickSelectionMenu.builder(Arrays.asList(Rarity.values()))
 *     .title("&3Select Rarity")
 *     .toItemStack(rarity -> {
 *         Material mat = switch (rarity) {
 *             case COMMON -> Material.IRON_INGOT;
 *             case RARE -> Material.GOLD_INGOT;
 *             case EPIC -> Material.DIAMOND;
 *             case LEGENDARY -> Material.NETHERITE_INGOT;
 *         };
 *         return ItemStackHelper.builder(mat)
 *             .name("&3&l" + rarity.name())
 *             .build();
 *     })
 *     .onSelect((rarity, player) -> {
 *         // Update your data here
 *         updateRarity(rarity);
 *     })
 *     .returnTo(previousMenu) // Automatically returns after selection
 *     .open(player);
 * }</pre>
 *
 * <h3>Custom Data Collection:</h3>
 *
 * <pre>{@code
 * List<CustomClass> options = Arrays.asList(option1, option2, option3);
 * QuickSelectionMenu.builder(options)
 *     .title("Choose Option")
 *     .toItemStack(option ->
 *         ItemStackHelper.builder(Material.PAPER)
 *             .name(option.getName())
 *             .addLore(option.getDescription())
 *             .build())
 *     .onSelect((option, player) -> {
 *         option.execute(player);
 *     })
 *     .open(player);
 * }</pre>
 *
 * <h3>Build Without Opening:</h3>
 *
 * <pre>{@code
 * QuickSelectionMenu<String> menu = QuickSelectionMenu.builder(stringList)
 *     .toItemStack(str -> new ItemStack(Material.PAPER))
 *     .onSelect((str, p) -> p.sendMessage(str))
 *     .build(); // Returns the menu without opening
 *
 * // Open later
 * GUIManager.getInstance().openGUI(menu, player);
 * }</pre>
 *
 * @param <T> The type of data to select from
 */
public class QuickSelectionMenu<T> extends InventoryGUI {

  private final Collection<T> data;
  private final Function<T, ItemStack> itemStackMapper;
  private final BiConsumer<T, Player> onSelect;
  private final String title;
  private final Supplier<InventoryGUI> returnMenuSupplier;
  private final Consumer<Player> returnMenuConsumer;

  private QuickSelectionMenu(Builder<T> builder) {
    this.data = builder.data;
    this.itemStackMapper = builder.itemStackMapper;
    this.onSelect = builder.onSelect;
    this.title = builder.title;
    this.returnMenuSupplier = builder.returnMenuSupplier;
    this.returnMenuConsumer = builder.returnMenuConsumer;
  }

  @Override
  public void decorate(Player player) {
    List<T> dataList = new ArrayList<>(data);

    int slot = 0;
    for (T item : dataList) {
      if (slot >= 54) break; // Don't overflow inventory
      addButton(slot, createButton(item));
      slot++;
    }

    super.decorate(player);
  }

  @Override
  protected Inventory createInventory() {
    int size = Math.min(54, ((data.size() + 8) / 9) * 9); // Round up to nearest row, max 6 rows
    return Bukkit.createInventory(null, size, TextUtil.format(title));
  }

  private InventoryButton createButton(T item) {
    return new InventoryButton()
        .creator(player -> itemStackMapper.apply(item))
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              onSelect.accept(item, player);

              // Return to previous menu if set
              if (returnMenuSupplier != null) {
                GUIManager.getInstance().openGUI(returnMenuSupplier.get(), player);
              } else if (returnMenuConsumer != null) {
                returnMenuConsumer.accept(player);
              } else {
                player.closeInventory();
              }
            });
  }

  /**
   * Creates a new builder for QuickSelectionMenu.
   *
   * @param data The collection of data to select from
   * @param <T> The type of data
   * @return A new builder instance
   */
  public static <T> Builder<T> builder(Collection<T> data) {
    return new Builder<>(data);
  }

  /**
   * Builder class for QuickSelectionMenu.
   *
   * @param <T> The type of data to select from
   */
  public static class Builder<T> {
    private final Collection<T> data;
    private Function<T, ItemStack> itemStackMapper;
    private BiConsumer<T, Player> onSelect;
    private String title = "Select an Option";
    private Supplier<InventoryGUI> returnMenuSupplier;
    private Consumer<Player> returnMenuConsumer;

    private Builder(Collection<T> data) {
      this.data = data;
    }

    /**
     * Sets the function to convert data items into ItemStacks for display.
     *
     * @param mapper Function that takes data and returns an ItemStack
     * @return This builder
     */
    public Builder<T> toItemStack(Function<T, ItemStack> mapper) {
      this.itemStackMapper = mapper;
      return this;
    }

    /**
     * Sets the action to perform when an item is selected.
     *
     * @param consumer BiConsumer that receives the selected data and the player
     * @return This builder
     */
    public Builder<T> onSelect(BiConsumer<T, Player> consumer) {
      this.onSelect = consumer;
      return this;
    }

    /**
     * Sets the menu title.
     *
     * @param title The title to display
     * @return This builder
     */
    public Builder<T> title(String title) {
      this.title = title;
      return this;
    }

    /**
     * Sets the menu to return to after selection.
     *
     * @param menuSupplier Supplier that creates a fresh menu instance when called
     * @return This builder
     */
    public Builder<T> returnTo(Supplier<InventoryGUI> menuSupplier) {
      this.returnMenuSupplier = menuSupplier;
      return this;
    }

    /**
     * Sets the menu to return to after selection.
     *
     * @param returnMenuConsumer Runs the action when trying to return.
     * @return This builder
     */
    public Builder<T> returnTo(Consumer<Player> returnMenuConsumer) {
      this.returnMenuConsumer = returnMenuConsumer;
      return this;
    }

    /**
     * Builds and opens the menu for the given player.
     *
     * @param player The player to open the menu for
     */
    public void open(Player player) {
      if (itemStackMapper == null) {
        throw new IllegalStateException("ItemStack mapper must be set using toItemStack()");
      }
      if (onSelect == null) {
        throw new IllegalStateException("Selection handler must be set using onSelect()");
      }

      QuickSelectionMenu<T> menu = new QuickSelectionMenu<>(this);
      GUIManager.getInstance().openGUI(menu, player);
    }

    /**
     * Builds the menu without opening it.
     *
     * @return The built QuickSelectionMenu
     */
    public QuickSelectionMenu<T> build() {
      if (itemStackMapper == null) {
        throw new IllegalStateException("ItemStack mapper must be set using toItemStack()");
      }
      if (onSelect == null) {
        throw new IllegalStateException("Selection handler must be set using onSelect()");
      }

      return new QuickSelectionMenu<>(this);
    }
  }
}
