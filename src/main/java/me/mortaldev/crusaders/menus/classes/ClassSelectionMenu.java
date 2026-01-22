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
  

  private final ClassesManager classesManager;
  private final ProfileManager profileManager;
  private final Set<Classes> classes;

  public ClassSelectionMenu() {
    this.classesManager = Main.getInstance().getServices().require(ClassesManager.class);
    this.profileManager = Main.getInstance().getServices().require(ProfileManager.class);
    this.classes = classesManager.getValidClasses();
  }

  @Override
  protected Inventory createInventory() {
    int classCount = classes.size();
    int itemsPerRow = 7;
    int requiredRows = (int) Math.ceil((double) classCount / itemsPerRow);
    int totalRows = requiredRows + 2; // +2 for top and bottom border rows
    int inventorySize = Math.min(totalRows, 6) * 9; // Max 6 rows (54 slots)
    return Bukkit.createInventory(null, inventorySize, TextUtil.format("Classes"));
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
      if (slot > maxInRow + (rows * 9)) {
        rows++;
        slot += 2; // Skip 2 slots to account for right border of current row and left border of next row
      }
    }
    super.decorate(player);
  }

  private InventoryButton SelectClassesButton(Classes data) {
    ItemStack itemStack = classesManager.getItemStack(data);
    AtomicBoolean isAlreadySelected = new AtomicBoolean(false);
    return new InventoryButton()
        .creator(
            player -> {
              Profile profile =
                  profileManager.getByIDCreate(player.getUniqueId().toString());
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
                  profileManager.getByIDCreate(player.getUniqueId().toString());
              profile.setClassesID(data.getId());
              profileManager.update(profile);
              player.sendMessage(
                  TextUtil.format("&fYou have selected the &3&l" + data.getName() + " &fclass!"));
              GUIManager.getInstance().openGUI(new ClassSelectionMenu(), player);
            });
  }
}
