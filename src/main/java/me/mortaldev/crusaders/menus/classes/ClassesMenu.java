package me.mortaldev.crusaders.menus.classes;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.AdminMenu;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class ClassesMenu extends BasicMenu<Classes> {
  public ClassesMenu(MenuData menuData) {
    super(menuData, ClassesManager.getInstance().getSet());
  }

  @Override
  public BasicMenu<Classes> getNewMenuInstance(MenuData menuData, Set<Classes> dataSet) {
    return new ClassesMenu(menuData);
  }

  @Override
  public String getInventoryName() {
    return "Classes";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      GUIManager.getInstance().openGUI(new AdminMenu(), player);
    };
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
  public boolean isDuplicate(String id) {
    return false;
  }

  @Override
  public Predicate<Classes> getSearchPredicate(String searchQuery) {
    return classes -> classes.getId().contains(searchQuery);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Classes data, Player player) {
    return ClassesManager.getInstance().getItemStack(data);
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Classes data, MenuData menuData) {
    return (event) -> {
      if (!(event.getWhoClicked() instanceof Player player)) {
        Main.warn("INVALID: Event was not triggered by a player! (IMPOSSIBLE)");
        return;
      }
      GUIManager.getInstance().openGUI(new ClassesManageMenu(menuData, data), player);
    };
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public List<OrderOption<Classes>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "alphabetical",
            "Alphabetical",
            Comparator.comparing(Classes::getId, String.CASE_INSENSITIVE_ORDER)));
  }

  @Override
  public List<EnumFilter<Classes, ?>> getEnumFilters() {
    return List.of();
  }
}
