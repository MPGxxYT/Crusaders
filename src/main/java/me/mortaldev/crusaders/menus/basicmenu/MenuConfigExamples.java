package me.mortaldev.crusaders.menus.basicmenu;

/**
 * Example configurations for common use cases.
 *
 * <p>This class demonstrates various MenuConfig patterns you can use.
 */
public class MenuConfigExamples {

  /**
   * Full-featured menu with all bells and whistles.
   * Search, Order, Direction, Filters, Create, Pagination all enabled.
   */
  public static MenuConfig fullFeatured() {
    return MenuConfig.defaultConfig();
  }

  /**
   * Read-only list menu - no creation, just viewing and navigation.
   * Has Search, Order, Direction, and Pagination only.
   */
  public static MenuConfig readOnly() {
    return MenuConfig.builder()
        .enableCreate(false)
        .enableFilters(false)
        .build();
  }

  /**
   * Simple paginated list - only back/next buttons, no fancy features.
   * Perfect for simple item display menus.
   */
  public static MenuConfig simplePaginated() {
    return MenuConfig.builder()
        .enableSearch(false)
        .enableOrder(false)
        .enableDirection(false)
        .enableFilters(false)
        .enableCreate(false)
        .build();
  }

  /**
   * Sortable list - has ordering and direction but no search or filters.
   * Good for smaller datasets where you just want sorting.
   */
  public static MenuConfig sortableOnly() {
    return MenuConfig.builder()
        .enableSearch(false)
        .enableFilters(false)
        .enableCreate(false)
        .build();
  }

  /**
   * Manager menu - has creation and search, but no complex ordering/filtering.
   * Good for CRUD management menus.
   */
  public static MenuConfig managerMenu() {
    return MenuConfig.builder()
        .enableOrder(false)
        .enableDirection(false)
        .enableFilters(false)
        .build();
  }

  /**
   * Custom slot layout example.
   * Shows how to rearrange buttons to different positions.
   */
  public static MenuConfig customLayout() {
    return MenuConfig.builder()
        .backSlot(0)        // Left edge
        .createSlot(1)      // Next to back
        .searchSlot(4)      // Center
        .orderSlot(7)       // Right side
        .nextSlot(8)        // Right edge
        .enableDirection(false)  // Don't show direction
        .enableFilters(false)    // Don't show filters
        .build();
  }

  /**
   * Compact menu for ClassesManageMenu use case.
   * Only shows order button and back/next, no search/filters/create/direction.
   */
  public static MenuConfig classesManage() {
    return MenuConfig.builder()
        .enableSearch(false)
        .enableDirection(false)
        .enableFilters(false)
        .enableCreate(false)
        .orderSlot(4)  // Put order in center
        .build();
  }

  /**
   * Example using toBuilder() to create variations.
   * Start from disabled config, enable only what you need.
   */
  public static MenuConfig searchAndPaginationOnly() {
    return MenuConfig.disabledConfig()
        .toBuilder()
        .enableSearch(true)
        .enablePagination(true)
        .searchSlot(4)  // Center the search
        .build();
  }

  /**
   * Another toBuilder() example - take default config and disable some features.
   */
  public static MenuConfig defaultWithoutFilters() {
    return MenuConfig.defaultConfig()
        .toBuilder()
        .enableFilters(false)
        .enableDirection(false)
        .build();
  }
}
