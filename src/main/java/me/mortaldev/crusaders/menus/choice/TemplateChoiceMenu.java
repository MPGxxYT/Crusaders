package me.mortaldev.crusaders.menus.choice;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.basicmenu.*;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class TemplateChoiceMenu extends BasicMenu<Template> {

  private final Consumer<Template> templateConsumer;
  private final Template currentTemplate;

  public TemplateChoiceMenu(
      Consumer<Template> templateConsumer, Template currentTemplate, MenuData menuData) {
    super(
        menuData,
        Main.getInstance().getServices().require(TemplateManager.class).getSet(),
        MenuConfig.disabledConfig().toBuilder()
            .enableBack(true)
            .enableSearch(true)
            .searchSlot(4)
            .enablePagination(true)
            .build());
    this.templateConsumer = templateConsumer;
    this.currentTemplate = currentTemplate;
  }

  @Override
  public BasicMenu<Template> getNewMenuInstance(MenuData menuData, Set<Template> dataSet) {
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
}
