package me.mortaldev.crusaders.menus.choice;

import com.destroystokyo.paper.MaterialTags;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class WorldChoiceMenu extends BasicMenu<World> {

  private final String title;
  private final Consumer<World> worldConsumer;
  private final World currentWorld;

  public WorldChoiceMenu(
      String title, Consumer<World> worldConsumer, World currentWorld, MenuData menuData) {
    super(menuData, new HashSet<>(Bukkit.getWorlds()));
    this.title = title;
    this.worldConsumer = worldConsumer;
    this.currentWorld = currentWorld;
  }

  @Override
  public Predicate<World> getSearchPredicate(String searchQuery) {
    return world -> world.getName().toLowerCase().contains(searchQuery);
  }

  @Override
  public boolean isDuplicate(String id) {
    return false;
  }

  @Override
  public BasicMenu<World> getNewMenuInstance(MenuData menuData, Set<World> dataSet) {
    return new WorldChoiceMenu(title, worldConsumer, currentWorld, menuData);
  }

  @Override
  public String getInventoryName() {
    return title;
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> worldConsumer.accept(null);
  }

  @Override
  public boolean hasCreateButton() {
    return false;
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return null;
  }

  @Override
  public ItemStack getDataButtonDisplayStack(World data, Player player) {
    ItemStackHelper.Builder builder = ItemStackHelper.builder(getRandomDye());
    if (data.equals(currentWorld)) {
      builder = ItemStackHelper.builder(Material.REDSTONE_TORCH);
      builder.name("&3&l" + data.getName());
      builder.addLore("&e[SELECTED]");
    } else {
      builder.name("&3" + data.getName());
      builder.addLore("&7( click to select )");
    }
    return builder.build();
  }

  private Material getRandomDye() {
    return new ArrayList<>(MaterialTags.DYES.getValues())
        .get(new Random().nextInt(MaterialTags.DYES.getValues().size()));
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(World data, MenuData menuData) {
    return (event) -> worldConsumer.accept(data);
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public List<OrderOption<World>> getOrderOptions() {
    return List.of();
  }

  @Override
  public List<EnumFilter<World, ?>> getEnumFilters() {
    return List.of();
  }
}
