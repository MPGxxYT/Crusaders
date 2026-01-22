package me.mortaldev.crusaders.menus.skins;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuConfig;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.modules.skins.PlayerSkinData;
import me.mortaldev.crusaders.modules.skins.Skin;
import me.mortaldev.crusaders.modules.skins.SkinRegistry;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class SkinSelectMenu extends BasicMenu<Skin> {

  private final ProfileManager profileManager;
  private final GearType gearType;
  private final Consumer<String> onSelect;

  public SkinSelectMenu(MenuData menuData, Player player, GearType gearType, Consumer<String> onSelect) {
    super(
        menuData,
        getPlayerSkinsForType(player, gearType),
        MenuConfig.disabledConfig().toBuilder()
            .enableSearch(true)
            .enableOrder(true)
            .enableBack(true)
            .build());
    this.gearType = gearType;
    this.onSelect = onSelect;
    this.profileManager = Main.getInstance().getServices().profiles();
  }

  private static Set<Skin> getPlayerSkinsForType(Player player, GearType gearType) {
    Profile profile = Main.getInstance().getServices().profiles().getByIDCreate(player.getUniqueId().toString());
    if (profile == null) {
      return new HashSet<>();
    }
    return new HashSet<>(profile.getSkinData().getOwnedSkinsByType(gearType));
  }

  @Override
  public BasicMenu<Skin> getNewMenuInstance(MenuData menuData, Set<Skin> dataSet) {
    return new SkinSelectMenu(menuData, null, gearType, onSelect);
  }

  @Override
  public String getInventoryName() {
    return "Select " + gearType.getDisplayName() + " Skin";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      GUIManager.getInstance().openGUI(new SkinCollectionMenu(menuData, player), player);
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
  public Predicate<Skin> getSearchPredicate(String searchQuery) {
    String lower = searchQuery.toLowerCase();
    return skin -> skin.getId().toLowerCase().contains(lower)
        || skin.getDisplayName().toLowerCase().contains(lower);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Skin data, Player player) {
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    PlayerSkinData skinData = profile.getSkinData();

    boolean isEquipped = data.getId().equals(skinData.getEquippedSkin(data.getGearType()));

    ItemStackHelper.Builder builder =
        ItemStackHelper.builder(Main.getInstance().getServices().skins().getAsItemStack(data))
            .name("&3&l" + data.getDisplayName())
            .addLore();

    if (isEquipped) {
      builder.addLore("&a✔ Currently Equipped")
          .addLore()
          .addLore("&7( click to select )");
    } else {
      builder.addLore("&7( click to select )");
    }

    ItemStack item = builder.build();

    if (isEquipped) {
      item = ItemStackHelper.builder(item).setGlowing(true).build();
    }

    return item;
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Skin data, MenuData menuData) {
    return event -> {
      Player player = (Player) event.getWhoClicked();
      Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
      PlayerSkinData skinData = profile.getSkinData();

      // Equip the skin
      skinData.equipSkin(data.getGearType(), data.getId());
      profileManager.update(profile);

      player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_GENERIC, 1, 1);

      // Call the callback if provided
      if (onSelect != null) {
        onSelect.accept(data.getId());
      }

      player.closeInventory();
    };
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public List<OrderOption<Skin>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "name",
            "Name",
            Comparator.comparing(Skin::getDisplayName, String.CASE_INSENSITIVE_ORDER)));
  }

  @Override
  public List<EnumFilter<Skin, ?>> getEnumFilters() {
    return List.of();
  }
}
