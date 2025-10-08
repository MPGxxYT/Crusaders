package me.mortaldev.crusaders.menus;

import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class TemplatesMenu extends BasicMenu<Template> implements BasicMenu.Identifiable {

  public TemplatesMenu(MenuData menuData) {
    super(menuData, TemplateManager.getInstance().getSet());
  }

  @Override
  public BasicMenu<Template> getNewInstance(MenuData menuData, Set<Template> dataSet) {
    return new TemplatesMenu(menuData);
  }

  @Override
  public String getInventoryName() {
    return "Templates";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event ->
        GUIManager.getInstance().openGUI(new AdminMenu(), (Player) event.getWhoClicked());
  }

  @Override
  public boolean hasCreateButton() {
    return true;
  }

  @Override
  public Runnable createNewData(String textEntry, InventoryClickEvent event, MenuData menuData) {
    return null;
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Template data, Player player) {
    return null;
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Template data, MenuData menuData) {
    return null;
  }

  @Override
  public Sound getDenySound() {
    return Sound.BLOCK_NOTE_BLOCK_BASS;
  }

  @Override
  public List<OrderOption<Template>> getOrderOptions() {
    return List.of();
  }

  @Override
  public List<EnumFilter<Template, ?>> getEnumFilters() {
    return List.of();
  }

  @Override
  public String getId() {
    return "templates_menu";
  }
}
