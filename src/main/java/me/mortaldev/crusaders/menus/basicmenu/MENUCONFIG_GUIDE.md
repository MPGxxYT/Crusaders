# BasicMenu Configuration Guide

## Overview
The `MenuConfig` system allows you to selectively enable/disable BasicMenu features and customize button placement.

## Quick Start

### Default Configuration (Everything Enabled)
```java
public class MyMenu extends BasicMenu<MyData> {
    public MyMenu(MenuData menuData) {
        super(menuData, getDataSet());  // Uses MenuConfig.defaultConfig()
    }
}
```

### Custom Configuration from Scratch
```java
public class MyMenu extends BasicMenu<MyData> {
    public MyMenu(MenuData menuData) {
        MenuConfig config = MenuConfig.builder()
            .enableSearch(true)
            .enableOrder(true)
            .enableDirection(false)  // Disable direction button
            .enableFilters(false)     // Disable filters button
            .enableCreate(false)      // Disable create button
            .searchSlot(4)            // Put search in center
            .orderSlot(3)             // Put order left of center
            .build();

        super(menuData, getDataSet(), config);
    }
}
```

### Using toBuilder() - The Power Pattern ⚡
Start from an existing config and modify only what you need:

```java
// Start from blank slate, enable only what you need
MenuConfig config = MenuConfig.disabledConfig()
    .toBuilder()
    .enableSearch(true)
    .enablePagination(true)
    .searchSlot(4)
    .build();

// Or take default and remove features
MenuConfig config = MenuConfig.defaultConfig()
    .toBuilder()
    .enableFilters(false)
    .enableDirection(false)
    .build();

// Or modify a pre-made config
MenuConfig config = MenuConfigExamples.readOnly()
    .toBuilder()
    .enableCreate(true)  // Actually, let's allow creation
    .createSlot(1)       // Put it next to back button
    .build();
```

## Available Features

### Feature Toggles
| Feature | Method | Description | Default |
|---------|--------|-------------|---------|
| Search | `enableSearch(boolean)` | Search bar with Anvil GUI | true |
| Order | `enableOrder(boolean)` | Sorting dropdown menu | true |
| Direction | `enableDirection(boolean)` | Ascending/Descending toggle | true |
| Filters | `enableFilters(boolean)` | Enum-based filter manager | true |
| Create | `enableCreate(boolean)` | Create new item button | true |
| Pagination | `enablePagination(boolean)` | Back/Next page buttons | true |

### Button Slots (0-8)
| Button | Method | Default Slot | Position |
|--------|--------|--------------|----------|
| Back | `backSlot(int)` | 0 | Far left |
| Filters | `filtersSlot(int)` | 2 | Left-center |
| Order | `orderSlot(int)` | 3 | Center-left |
| Direction | `directionSlot(int)` | 4 | Center |
| Search | `searchSlot(int)` | 5 | Center-right |
| Create | `createSlot(int)` | 6 | Right-center |
| Next | `nextSlot(int)` | 8 | Far right |

```
[Back][  ][Fltr][Ordr][Dir][Srch][Crt][  ][Next]
  0    1    2     3     4    5     6   7    8
```

## Common Use Cases

### 0. Using disabledConfig() + toBuilder() (Recommended!)
Start with everything off, enable only what you need:

```java
MenuConfig config = MenuConfig.disabledConfig()
    .toBuilder()
    .enableSearch(true)      // I want search
    .enablePagination(true)  // I want pagination
    .searchSlot(4)           // Center it
    .build();
```

This is cleaner than manually disabling 5 features!

### 1. Read-Only List (No Creation)
```java
MenuConfig config = MenuConfig.builder()
    .enableCreate(false)
    .enableFilters(false)
    .build();
```

### 2. Simple Paginated List
```java
MenuConfig config = MenuConfig.builder()
    .enableSearch(false)
    .enableOrder(false)
    .enableDirection(false)
    .enableFilters(false)
    .enableCreate(false)
    .build();
```
Only shows back/next pagination buttons.

### 3. Manager Menu (CRUD Focus)
```java
MenuConfig config = MenuConfig.builder()
    .enableOrder(false)
    .enableDirection(false)
    .enableFilters(false)
    .build();
```
Has Search and Create for managing items, but no complex sorting.

### 4. Sortable Only
```java
MenuConfig config = MenuConfig.builder()
    .enableSearch(false)
    .enableFilters(false)
    .enableCreate(false)
    .build();
```
Just Order and Direction buttons for sorting a small dataset.

### 5. Custom Button Layout
```java
MenuConfig config = MenuConfig.builder()
    .backSlot(0)
    .createSlot(1)      // Move create next to back
    .searchSlot(4)      // Center search
    .orderSlot(7)       // Move order to right
    .nextSlot(8)
    .enableDirection(false)
    .enableFilters(false)
    .build();
```

## ClassesManageMenu Example

For your ClassesManageMenu that only needs ordering:

```java
public class ClassesManageMenu extends BasicMenu<LoadoutItem> {

    private final Classes classes;
    private final MenuData menuData;

    public ClassesManageMenu(Classes classes, MenuData menuData) {
        super(menuData,
              classes.getLoadoutItems(),  // your dataset
              createConfig());             // custom config
        this.classes = classes;
        this.menuData = menuData;
    }

    private static MenuConfig createConfig() {
        return MenuConfig.builder()
            .enableSearch(false)      // Don't need search
            .enableDirection(false)   // Don't need direction
            .enableFilters(false)     // Don't need filters
            .enableCreate(false)      // Don't need create
            .orderSlot(4)            // Put order button in center
            .build();
    }

    @Override
    public BasicMenu<LoadoutItem> getNewMenuInstance(MenuData menuData, Set<LoadoutItem> dataSet) {
        return new ClassesManageMenu(classes, menuData);
    }

    // ... rest of your implementation
}
```

## Pre-made Configurations

Use the `MenuConfigExamples` class for common patterns:

```java
// Base configs
MenuConfig.defaultConfig()              // All features enabled
MenuConfig.disabledConfig()             // All features disabled (use with toBuilder()!)
MenuConfig.minimalConfig()              // Only pagination

// Pre-made examples
MenuConfigExamples.fullFeatured()       // Same as default
MenuConfigExamples.readOnly()           // No create/filters
MenuConfigExamples.simplePaginated()    // Only back/next
MenuConfigExamples.sortableOnly()       // Order & direction only
MenuConfigExamples.managerMenu()        // Search & create only
MenuConfigExamples.classesManage()      // Order only (your use case!)

// toBuilder() examples
MenuConfigExamples.searchAndPaginationOnly()    // Uses disabledConfig().toBuilder()
MenuConfigExamples.defaultWithoutFilters()      // Uses defaultConfig().toBuilder()
```

**Pro Tip:** All of these can be further customized with `.toBuilder()`!

## Important Notes

1. **Abstract Methods Still Required**: Even if you disable a feature, you still need to implement all abstract methods. Just return empty collections or simple defaults:

```java
@Override
public boolean hasCreateButton() {
    return false;  // Will be ignored if create is disabled
}

@Override
public Runnable createNewData(...) {
    return () -> {};  // Won't be called if create is disabled
}

@Override
public List<EnumFilter<T, ?>> getEnumFilters() {
    return List.of();  // Empty list works fine
}
```

2. **Slot Conflicts**: Make sure you don't assign multiple features to the same slot! The builder validates slots are 0-8 but doesn't check for duplicates.

3. **Backward Compatible**: Old code continues to work! The default constructor uses `MenuConfig.defaultConfig()` so existing menus work without changes.

## Migration Guide

### Before:
```java
public class MyMenu extends BasicMenu<MyData> {
    public MyMenu(MenuData menuData) {
        super(menuData, getData());
    }

    @Override
    public boolean hasCreateButton() {
        return false;  // Hacky way to disable create
    }
}
```

### After:
```java
public class MyMenu extends BasicMenu<MyData> {
    public MyMenu(MenuData menuData) {
        MenuConfig config = MenuConfig.builder()
            .enableCreate(false)  // Clean and explicit
            .build();
        super(menuData, getData(), config);
    }

    @Override
    public boolean hasCreateButton() {
        return false;  // Still needed but cleaner intent
    }
}
```
