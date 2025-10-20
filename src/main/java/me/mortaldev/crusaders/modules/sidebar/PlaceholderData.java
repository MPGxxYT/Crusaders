package me.mortaldev.crusaders.modules.sidebar;

import java.util.HashMap;

public class PlaceholderData {

  private final HashMap<Placeholder, String> data = new HashMap<>();
  public static final String PLACEHOLDER_SIGN = "%";

  public void updateData(Placeholder placeholder, String string) {
    data.put(placeholder, string);
  }

  public HashMap<String, String> getReplacementMap() {
    HashMap<String, String> map = new HashMap<>();
    for (Placeholder placeholder : data.keySet()) {
      map.put(
          PLACEHOLDER_SIGN + placeholder.getVariableName() + PLACEHOLDER_SIGN,
          data.get(placeholder));
    }
    return map;
  }

  public String doReplacement(String string) {
    HashMap<String, String> map = getReplacementMap();
    for (String key : map.keySet()) {
      string = string.replace(key, map.get(key));
    }
    return string;
  }

  public String getData(Placeholder placeholder) {
    String string = data.get(placeholder);
    if (string == null) {
      return "N/A";
    }
    return string;
  }

  public PlaceholderData copy(PlaceholderData placeholderData) {
    data.putAll(placeholderData.data);
    return this;
  }
}
