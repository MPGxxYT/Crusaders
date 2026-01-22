package me.mortaldev.crusaders.menus.skins;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.modules.skins.Rarity;
import me.mortaldev.crusaders.modules.skins.SkinSet;
import me.mortaldev.crusaders.modules.skins.SkinSetRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class SkinSetsListMenu extends BasicMenu<SkinSet> {
  
  private final SkinSetRegistry skinSetRegistry;

  public SkinSetsListMenu(MenuData menuData) {
    super(menuData, Main.getInstance().getServices().require(SkinSetRegistry.class).getSet());
    this.skinSetRegistry = Main.getInstance().getServices().require(SkinSetRegistry.class);
  }

  @Override
  public BasicMenu<SkinSet> getNewMenuInstance(MenuData menuData, Set<SkinSet> dataSet) {
    return new SkinSetsListMenu(menuData);
  }

  @Override
  public String getInventoryName() {
    return "Skin Sets Management";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      GUIManager.getInstance().openGUI(new SkinsAdminMenu(menuData), player);
    };
  }

  @Override
  public boolean hasCreateButton() {
    return true;
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return () -> {
      Player player = (Player) event.getWhoClicked();
      SkinSet set = SkinSet.create(textEntry, "default_class", Rarity.COMMON);
      skinSetRegistry.add(set);
      skinSetRegistry.update(set);
      GUIManager.getInstance().openGUI(new SkinSetEditMenu(menuData, set), player);
    };
  }

  @Override
  public boolean isDuplicate(String id) {
    return skinSetRegistry.exists(id);
  }

  @Override
  public Predicate<SkinSet> getSearchPredicate(String searchQuery) {
    return set ->
        set.getId().toLowerCase().contains(searchQuery.toLowerCase())
            || set.getDisplayName().toLowerCase().contains(searchQuery.toLowerCase())
            || set.getClassId().toLowerCase().contains(searchQuery.toLowerCase());
  }

  @Override
  public ItemStack getDataButtonDisplayStack(SkinSet set, Player player) {
    Material displayMat = Material.ARMOR_STAND;

    String completionStatus =
        set.isComplete() ? "&a✓ Complete (4/4)" : "&e" + set.getPieceCount() + "/4 pieces";

    return ItemStackHelper.builder(displayMat)
        .name("&3" + set.getDisplayName())
        .addLore("&7ID: &f" + set.getId())
        .addLore("&7Class: &f" + set.getClassId())
        .addLore("&7Rarity: &f" + set.getRarity().name())
        .addLore("&7Status: " + completionStatus)
        .addLore()
        .addLore("&7" + set.getDescription())
        .addLore()
        .addLore("&e&lLEFT CLICK &7to edit")
        .addLore("&c&lSHIFT+RIGHT CLICK &7to delete")
        .build();
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(SkinSet set, MenuData menuData) {
    return event -> {
      Player player = (Player) event.getWhoClicked();

      // Delete on shift+right click
      if (event.isShiftClick() && event.isRightClick()) {
        skinSetRegistry.remove(set);
        player.sendMessage(TextUtil.format("&cDeleted set: &f" + set.getDisplayName()));
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
        GUIManager.getInstance().openGUI(new SkinSetsListMenu(menuData), player);
        return;
      }

      // Edit on left click
      if (event.isLeftClick()) {
        GUIManager.getInstance().openGUI(new SkinSetEditMenu(menuData, set), player);
      }
    };
  }

  @Override
  public List<OrderOption<SkinSet>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "alphabetical",
            "Alphabetical",
            Comparator.comparing(SkinSet::getId, String.CASE_INSENSITIVE_ORDER)),
        new OrderOption<>("rarity", "Rarity", Comparator.comparing(SkinSet::getRarity).reversed()),
        new OrderOption<>("class", "Class", Comparator.comparing(SkinSet::getClassId)),
        new OrderOption<>(
            "completion",
            "Completion",
            Comparator.comparingInt(SkinSet::getPieceCount).reversed()));
  }

  @Override
  public List<EnumFilter<SkinSet, ?>> getEnumFilters() {
    return List.of(new EnumFilter<>("rarity", "Rarity", Rarity.class, SkinSet::getRarity));
  }
}
