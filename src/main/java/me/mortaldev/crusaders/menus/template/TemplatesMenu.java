package me.mortaldev.crusaders.menus.template;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.menus.AdminMenu;
import me.mortaldev.crusaders.menus.basicmenu.BasicMenu;
import me.mortaldev.crusaders.menus.basicmenu.EnumFilter;
import me.mortaldev.crusaders.menus.basicmenu.MenuData;
import me.mortaldev.crusaders.menus.basicmenu.OrderOption;
import me.mortaldev.crusaders.menus.choice.TemplatePreloadMenu;
import me.mortaldev.crusaders.menus.factories.ConfirmMenu;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplateManager;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.menuapi.GUIManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class TemplatesMenu extends BasicMenu<Template> {

  private final TemplateManager templateManager;

  public TemplatesMenu(MenuData menuData) {
    super(
        menuData,
        Main.getInstance().getServices().require(TemplateManager.class).getSet().stream()
            .filter(template -> !template.getPremade())
            .collect(Collectors.toSet()));
    this.templateManager = Main.getInstance().getServices().require(TemplateManager.class);
  }

  @Override
  public BasicMenu<Template> getNewMenuInstance(MenuData menuData, Set<Template> dataSet) {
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
    return () -> {
      Template template = Template.create(textEntry);
      TemplatePreloadMenu templatePreloadMenu =
          new TemplatePreloadMenu(
              template,
              (template1) -> {
                template.copyPoints(template1);
                templateManager.update(template);
                menuData.reset();
                GUIManager.getInstance()
                    .openGUI(
                        new TemplateManageMenu(menuData, template), (Player) event.getWhoClicked());
              });
      templateManager.add(template);
      menuData.reset();
      GUIManager.getInstance().openGUI(templatePreloadMenu, (Player) event.getWhoClicked());
    };
  }

  @Override
  public boolean isDuplicate(String id) {
    return templateManager.getSet().stream()
        .anyMatch(template -> template.getId().equalsIgnoreCase(id));
  }

  @Override
  public Predicate<Template> getSearchPredicate(String searchQuery) {
    return template -> template.getId().contains(searchQuery);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Template data, Player player) {
    return templateManager.getTemplateItemStack(data);
  }

  @Override
  public Consumer<InventoryClickEvent> dataButtonClickConsumer(Template data, MenuData menuData) {
    return event -> {
      if (event.getClick().isLeftClick()) {
        GUIManager.getInstance()
            .openGUI(new TemplateManageMenu(menuData, data), (Player) event.getWhoClicked());
      } else if (event.isRightClick()) {
        ItemStack centerItem =
            ItemStackHelper.builder(templateManager.getTemplateItemStack(data))
                .removeLastLore(2)
                .build();
        ConfirmMenu confirmMenu =
            ConfirmMenu.builder()
                .prompt("Delete Template: " + data.getId())
                .centerItem(centerItem)
                .confirm(
                    (player) -> {
                      templateManager.remove(data);
                      menuData.reset();
                      GUIManager.getInstance().openGUI(new TemplatesMenu(menuData), player);
                    })
                .cancel(
                    (player) ->
                        GUIManager.getInstance().openGUI(new TemplatesMenu(menuData), player))
                .build();
        GUIManager.getInstance().openGUI(confirmMenu, (Player) event.getWhoClicked());
      }
    };
  }

  @Override
  public List<OrderOption<Template>> getOrderOptions() {
    return List.of(
        new OrderOption<>(
            "alphabetical",
            "Alphabetical",
            Comparator.comparing(Template::getId, String.CASE_INSENSITIVE_ORDER)),
        new OrderOption<>(
            "points",
            "Points",
            Comparator.comparingInt((Template template) -> template.getPoints().size())
                .reversed()));
  }
}
