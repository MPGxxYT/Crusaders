package me.mortaldev.crusaders.menus.choice;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class TemplateChoiceMenu extends BasicMenu<Template> {

  private final Consumer<Template> templateConsumer;
  private final Template currentTemplate;

  public TemplateChoiceMenu(
      Consumer<Template> templateConsumer, Template currentTemplate, MenuData menuData) {
    super(menuData, TemplateManager.getInstance().getSet());
    this.templateConsumer = templateConsumer;
    this.currentTemplate = currentTemplate;
  }

  @Override
  public BasicMenu<Template> getNewInstance(MenuData menuData, Set<Template> dataSet) {
    return new TemplateChoiceMenu(templateConsumer, currentTemplate, menuData);
  }

  @Override
  public String getInventoryName() {
    return "Choose Template";
  }

  @Override
  public Consumer<InventoryClickEvent> backButton() {
    return event -> templateConsumer.accept(null);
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
  public Predicate<Template> getSearchPredicate(String searchQuery) {
    return template -> template.getId().contains(searchQuery);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Template data, Player player) {
    return ItemStackHelper.builder(Material.ITEM_FRAME)
        .name(currentTemplate == data ? "&3&l" + data.getId() : "&7" + data.getId())
        .addLore("&fPoints: " + data.getPoints().size())
        .addLore("")
        .addLore(currentTemplate == data ? "&e[ SELECTED ]" : "&7( click to select )")
        .build();
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Template data, MenuData menuData) {
    return (event) -> templateConsumer.accept(data);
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
}
