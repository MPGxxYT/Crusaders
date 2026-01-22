package me.mortaldev.crusaders.menus.skins;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.modules.skins.Rarity;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.modules.skins.SkinSet;
import me.mortaldev.crusaders.modules.skins.SkinSetRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class SkinSetPieceSelectionMenu extends BasicMenu<Skin> {
  private final SkinSet skinSet;
  private final GearType gearType;

  public SkinSetPieceSelectionMenu(MenuData menuData, SkinSet skinSet, GearType gearType) {
    super(
        menuData,
        Main.getInstance().getServices().skins().getSet().stream()
            .filter(skin -> skin.getGearType() == gearType)
            .collect(Collectors.toSet()));
    this.skinSet = skinSet;
    this.gearType = gearType;
  }

  @Override
  public BasicMenu<Skin> getNewMenuInstance(MenuData menuData, Set<Skin> dataSet) {
    return new SkinSetPieceSelectionMenu(menuData, skinSet, gearType);
  }

  @Override
  public String getInventoryName() {
    return "Select " + gearType.getDisplayName() + " Skin";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      GUIManager.getInstance().openGUI(new SkinSetEditMenu(menuData, skinSet), player);
    };
  }

  @Override
  public boolean hasCreateButton() {
    return false;
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return () -> {};
  }

  @Override
  public boolean isDuplicate(String id) {
    return false;
  }

  @Override
  public Predicate<Skin> getSearchPredicate(String searchQuery) {
    return skin ->
        skin.getId().toLowerCase().contains(searchQuery.toLowerCase())
            || skin.getDisplayName().toLowerCase().contains(searchQuery.toLowerCase());
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Skin skin, Player player) {
    ItemStack customStack =
        ItemsAdderAPI.getCustomStack(skin.getCustomStackId(), skin.getGearType().getBaseMaterial());

    String classInfo =
        skin.isUniversal() ? "&7Universal (any class)" : "&7Class: &f" + skin.getClassId();

    return ItemStackHelper.builder(customStack)
        .name("&3" + skin.getDisplayName())
        .addLore("&7ID: &f" + skin.getId())
        .addLore("&7Rarity: &f" + skin.getRarity().name())
        .addLore(classInfo)
        .addLore()
        .addLore("&e&lCLICK &7to select")
        .build();
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Skin skin, MenuData menuData) {
    return event -> {
      Player player = (Player) event.getWhoClicked();

      // Update the skin set with this piece
      Map<GearType, String> newPieces = new HashMap<>(skinSet.getPieces());
      newPieces.put(gearType, skin.getId());

      SkinSet updated =
          new SkinSet(
              skinSet.getId(),
              skinSet.getDisplayName(),
              skinSet.getDescription(),
              skinSet.getClassId(),
              skinSet.getRarity(),
              newPieces);
      SkinSetRegistry skinSetRegistry =
          Main.getInstance().getServices().require(SkinSetRegistry.class);
      skinSetRegistry.remove(skinSet);
      skinSetRegistry.add(updated);
      skinSetRegistry.update(updated);

      player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
      GUIManager.getInstance().openGUI(new SkinSetEditMenu(menuData, updated), player);
    };
  }

  @Override
  public List<OrderOption<Skin>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "alphabetical",
            "Alphabetical",
            Comparator.comparing(Skin::getId, String.CASE_INSENSITIVE_ORDER)),
        new OrderOption<>("rarity", "Rarity", Comparator.comparing(Skin::getRarity).reversed()));
  }

  @Override
  public List<EnumFilter<Skin, ?>> getEnumFilters() {
    return List.of(new EnumFilter<>("rarity", "Rarity", Rarity.class, Skin::getRarity));
  }
}
