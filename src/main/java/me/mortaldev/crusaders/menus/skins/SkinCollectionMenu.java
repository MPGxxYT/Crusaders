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
import me.mortaldev.crusaders.modules.gear.GearBuilder;
import me.mortaldev.crusaders.modules.gear.GearType;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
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

public class SkinCollectionMenu extends BasicMenu<Skin> {

  private final Player player;
  private final ProfileManager profileManager;

  public SkinCollectionMenu(MenuData menuData, Player player) {
    super(
        menuData,
        getPlayerSkins(player),
        MenuConfig.disabledConfig().toBuilder().enableSearch(true).enableOrder(true).build());
    this.player = player;
    this.profileManager = Main.getInstance().getServices().profiles();
  }

  private static Set<Skin> getPlayerSkins(Player player) {
    if (player == null) {
      return new HashSet<>();
    }
    Profile profile = Main.getInstance().getServices().profiles().getByIDCreate(player.getUniqueId().toString());
    if (profile == null) {
      return new HashSet<>();
    }
    return new HashSet<>(profile.getSkinData().getOwnedSkins());
  }

  @Override
  public BasicMenu<Skin> getNewMenuInstance(MenuData menuData, Set<Skin> dataSet) {
    return new SkinCollectionMenu(menuData, player);
  }

  @Override
  public String getInventoryName() {
    return "Your Skins";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> event.getWhoClicked().closeInventory();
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
    return skin ->
        skin.getId().toLowerCase().contains(lower)
            || skin.getDisplayName().toLowerCase().contains(lower);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Skin data, Player player) {
    Profile profile = profileManager.getByIDCreate(player.getUniqueId().toString());
    PlayerSkinData skinData = profile.getSkinData();

    boolean isEquipped = data.getId().equals(skinData.getEquippedSkin(data.getGearType()));

    ItemStackHelper.Builder builder =
        ItemStackHelper.builder(Main.getInstance().getServices().require(SkinRegistry.class).getAsItemStack(data))
            .name("&3&l" + data.getDisplayName())
            .addLore("&7Type: &f" + data.getGearType().getDisplayName())
            .addLore();

    if (isEquipped) {
      builder.addLore("&a✔ Currently Equipped").addLore().addLore("&7( click to unequip )");
    } else {
      builder.addLore("&7( click to equip )");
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

      boolean isEquipped = data.getId().equals(skinData.getEquippedSkin(data.getGearType()));

      if (isEquipped) {
        // Unequip
        skinData.unequipSkin(data.getGearType());
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_GENERIC, 1, 0.5f);
      } else {
        // Equip
        skinData.equipSkin(data.getGearType(), data.getId());
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_GENERIC, 1, 1);
      }

      profileManager.update(profile);

      // Refresh the menu
      GUIManager.getInstance().openGUI(new SkinCollectionMenu(menuData, player), player);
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
            Comparator.comparing(Skin::getDisplayName, String.CASE_INSENSITIVE_ORDER)),
        new OrderOption<>("type", "Type", Comparator.comparing(skin -> skin.getGearType().name())));
  }

  @Override
  public List<EnumFilter<Skin, ?>> getEnumFilters() {
    return List.of(new EnumFilter<>("gearType", "Gear Type", GearType.class, Skin::getGearType));
  }
}
