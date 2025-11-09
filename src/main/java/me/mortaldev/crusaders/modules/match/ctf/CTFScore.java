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

  /**
   * Returns the next score in sequence, rotating back to ZERO after THREE.
   *
   * @return the next CTFScore value
   */
  public CTFScore nextScore() {
    CTFScore[] values = CTFScore.values();
    int nextIndex = (this.ordinal() + 1) % values.length;
    return values[nextIndex];
  }

  /**
   * Returns the previous score in sequence, rotating back to THREE from ZERO.
   *
   * @return the previous CTFScore value
   */
  public CTFScore previousScore() {
    CTFScore[] values = CTFScore.values();
    int prevIndex = (this.ordinal() - 1 + values.length) % values.length;
    return values[prevIndex];
  }

  public Integer asNumber() {
    return this.ordinal();
  }

  public static CTFScore fromNumber(int score) {
    return CTFScore.values()[score];
  }
}
