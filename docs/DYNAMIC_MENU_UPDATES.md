# Dynamic Menu Updates - Usage Guide

This document explains how to use the new dynamic button update system in BasicMenu.

## Overview

The dynamic update system allows menus to refresh their content in three ways:
1. **Auto-refresh**: Automatic periodic updates
2. **Manual refresh**: On-demand updates when you know data changed
3. **Global refresh**: Update all viewers of a specific menu type

---

## 1. Auto-Refresh (Recommended for LobbiesMenu)

Auto-refresh automatically updates the menu at regular intervals, perfect for showing live status changes.

### Enable Auto-Refresh in MenuConfig

```java
public class LobbiesMenu extends BasicMenu<Lobby> {

  public LobbiesMenu(MenuData menuData) {
    super(
        menuData,
        LobbyManager.getInstance().getLobbies(),
        MenuConfig.defaultConfig()
            .toBuilder()
            .enableAutoRefresh(true)               // Enable auto-refresh
            .autoRefreshIntervalTicks(20L)         // Update every 1 second (20 ticks)
            .build()
    );
  }

  // Rest of your implementation...
}
```

**That's it!** The menu will now automatically refresh every second while open.

### Adjust Refresh Rate

```java
// Fast refresh (every 10 ticks = 0.5 seconds)
.autoRefreshIntervalTicks(10L)

// Normal refresh (every 20 ticks = 1 second)
.autoRefreshIntervalTicks(20L)

// Slow refresh (every 40 ticks = 2 seconds)
.autoRefreshIntervalTicks(40L)
```

---

## 2. Manual Refresh

Use manual refresh when you know exactly when data has changed.

### Example: Refresh when a lobby is created

```java
public class LobbyManager {

  public void createLobby(String id, Gamemode gamemode, Map map) {
    Lobby lobby = new Lobby(id, gamemode, map, world);
    lobbies.add(lobby);

    // Refresh all open LobbiesMenu instances
    BasicMenu.refreshAllMenusOfType(LobbiesMenu.class);
  }

  public void closeLobby(Lobby lobby) {
    lobbies.remove(lobby);

    // Refresh all open LobbiesMenu instances
    BasicMenu.refreshAllMenusOfType(LobbiesMenu.class);
  }
}
```

### Refresh Methods

```java
// Full refresh (handles size changes, reopens menu)
BasicMenu.refreshAllMenusOfType(LobbiesMenu.class);

// Data buttons only (faster, but doesn't handle size changes)
BasicMenu.refreshDataButtonsForType(LobbiesMenu.class);
```

**When to use which:**
- Use `refreshAllMenusOfType()` when lobbies are **added or removed** (size changes)
- Use `refreshDataButtonsForType()` when lobby **status changes** (faster, no size change)

---

## 3. Instance Refresh

Refresh a specific menu instance (less common, but available).

```java
LobbiesMenu menu = new LobbiesMenu(menuData);
GUIManager.getInstance().openGUI(menu, player);

// Later, from within the menu or if you have a reference to it:
menu.refreshMenu();           // Full refresh
menu.refreshDataButtons();    // Data buttons only
```

---

## Complete LobbiesMenu Example

Here's a complete example showing all three approaches:

```java
public class LobbiesMenu extends BasicMenu<Lobby> {

  public LobbiesMenu(MenuData menuData) {
    super(
        menuData,
        LobbyManager.getInstance().getLobbies(),
        MenuConfig.defaultConfig()
            .toBuilder()
            .enableAutoRefresh(true)               // Auto-refresh enabled
            .autoRefreshIntervalTicks(20L)         // Every 1 second
            .build()
    );
  }

  // Rest of your existing implementation stays the same...

  @Override
  public Predicate<Lobby> getSearchPredicate(String searchQuery) {
    return lobby -> lobby.getId().contains(searchQuery);
  }

  @Override
  public ItemStack getDataButtonDisplayStack(Lobby data, Player player) {
    // This will be called automatically during refresh!
    return LobbyManager.getInstance().getLobbyDisplayStack(data);
  }

  // ... other methods
}
```

### In LobbyManager

```java
public class LobbyManager {

  public void createLobby(String id, Gamemode gamemode, Map map) {
    Lobby lobby = new Lobby(id, gamemode, map, world);
    lobbies.add(lobby);

    // Immediately refresh all viewers (lobby count changed)
    BasicMenu.refreshAllMenusOfType(LobbiesMenu.class);
  }

  public void closeLobby(Lobby lobby) {
    lobby.cleanup();
    lobbies.remove(lobby);

    // Immediately refresh all viewers (lobby count changed)
    BasicMenu.refreshAllMenusOfType(LobbiesMenu.class);
  }

  // Note: Status changes will be shown automatically by auto-refresh
  // No manual refresh needed for status updates!
}
```

---

## Best Practices

### 1. Choose the Right Strategy

| Scenario | Recommended Approach |
|----------|---------------------|
| Live status updates | Auto-refresh (20-40 ticks) |
| Items added/removed frequently | Auto-refresh + Manual refresh on changes |
| Rarely changing data | Manual refresh only |
| High-performance needs | Disable auto-refresh, use manual only |

### 2. Performance Tips

- **Auto-refresh interval**: Don't go below 10 ticks (0.5s) unless necessary
- **Use `refreshDataButtonsForType()`** for status changes (faster)
- **Use `refreshAllMenusOfType()`** for size changes (adds/removes)
- Auto-refresh automatically stops when the menu closes

### 3. Combining Approaches

```java
// Best approach for LobbiesMenu:
MenuConfig.defaultConfig()
    .toBuilder()
    .enableAutoRefresh(true)          // Live status updates
    .autoRefreshIntervalTicks(20L)    // Every 1 second
    .build()

// In LobbyManager:
public void createLobby(...) {
  lobbies.add(lobby);
  BasicMenu.refreshAllMenusOfType(LobbiesMenu.class);  // Immediate refresh
}
```

This gives you:
- ✅ Immediate updates when lobbies are created/removed
- ✅ Live status updates every second
- ✅ Best user experience

---

## Migration Guide

### Before (No Dynamic Updates)
```java
public class LobbiesMenu extends BasicMenu<Lobby> {
  public LobbiesMenu(MenuData menuData) {
    super(menuData, LobbyManager.getInstance().getLobbies());
  }
}
```

### After (With Auto-Refresh)
```java
public class LobbiesMenu extends BasicMenu<Lobby> {
  public LobbiesMenu(MenuData menuData) {
    super(
        menuData,
        LobbyManager.getInstance().getLobbies(),
        MenuConfig.defaultConfig()
            .toBuilder()
            .enableAutoRefresh(true)
            .autoRefreshIntervalTicks(20L)
            .build()
    );
  }
}
```

**That's the only change needed!** No other code modifications required.

---

## Advanced: Custom Refresh Logic

If you need custom refresh behavior, override these methods:

```java
@Override
public void onOpen(InventoryOpenEvent event) {
  super.onOpen(event);
  // Custom logic when menu opens
}

@Override
public void onClose(InventoryCloseEvent event) {
  super.onClose(event);
  // Custom cleanup when menu closes
}
```

The auto-refresh task is automatically managed for you.
