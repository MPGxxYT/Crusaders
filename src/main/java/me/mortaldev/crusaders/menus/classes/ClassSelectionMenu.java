package me.mortaldev.crusaders.menus.classes;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.classes.Classes;
import me.mortaldev.crusaders.modules.classes.ClassesManager;
import me.mortaldev.crusaders.modules.profile.Profile;
import me.mortaldev.crusaders.modules.profile.ProfileManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.menuapi.GUIManager;
import me.mortaldev.menuapi.InventoryButton;
import me.mortaldev.menuapi.InventoryGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

public class ClassSelectionMenu extends InventoryGUI {

  private final Set<Classes> classes =
      ClassesManager.getInstance()
          .getSet(); // TODO: change to only pick completely working classes.

  @Override
  protected Inventory createInventory() {
    return Bukkit.createInventory(null, 3 * 9, TextUtil.format("Classes"));
  }

  public LinkedHashSet<Classes> getSortedClasses() {
    return classes.stream()
        .sorted(Comparator.comparing(Classes::getId, String.CASE_INSENSITIVE_ORDER))
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  @Override
  public void decorate(Player player) {
    int slot = 10;
    int maxInRow = 7;
    int rows = 1;

    for (Classes aClass : getSortedClasses()) {
      addButton(slot, SelectClassesButton(aClass));
      slot++;
      if (slot >= maxInRow + (rows * 9)) {
        rows++;
        slot += 9;
      }
    }
    super.decorate(player);
  }

  private InventoryButton SelectClassesButton(Classes data) {
    ItemStack itemStack = ClassesManager.getInstance().getItemStack(data);
    AtomicBoolean isAlreadySelected = new AtomicBoolean(false);
    return new InventoryButton()
        .creator(
            player -> {
              Profile profile =
                  ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString());
              isAlreadySelected.set(profile.getClassesID().equals(data.getId()));
              return ItemStackHelper.builder(itemStack)
                  .removeLastLore(1)
                  .addItemFlags(ItemFlag.values())
                  .setGlowing(isAlreadySelected.get() ? true : null)
                  .addLore(isAlreadySelected.get() ? "&3&l [ SELECTED ]" : "&7 ( click to select )")
                  .build();
            })
        .consumer(
            event -> {
              Player player = (Player) event.getWhoClicked();
              if (isAlreadySelected.get()) {
                Main.playDenySound(player);
                return;
              }
              Profile profile =
                  ProfileManager.getInstance().getByIDCreate(player.getUniqueId().toString());
              profile.setClassesID(data.getId());
              ProfileManager.getInstance().update(profile);
              player.sendMessage(
                  TextUtil.format(
                      "&fYou have selected the &3&l" + data.getName() + " &fclass!"));
              GUIManager.getInstance().openGUI(new ClassSelectionMenu(), player);
            });
  }
}
