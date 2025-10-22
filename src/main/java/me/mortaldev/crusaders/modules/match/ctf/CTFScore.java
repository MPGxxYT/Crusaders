package me.mortaldev.crusaders.modules.match.ctf;

public enum CTFScore {
  ZERO("&7① ② ③"),
  ONE("&6① &7② ③"),
  TWO("&6① ② &7③"),
  THREE("&6① ② ③");

  private final String text;

  CTFScore(String text) {
    this.text = text;
  }

  public String getText() {
    return text;
  }
}
