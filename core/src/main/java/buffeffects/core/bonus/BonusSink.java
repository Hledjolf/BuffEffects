package buffeffects.core.bonus;

/** Where bonus rules go: CommandDeck's {@code commanddeck.bonus}, which the adapter answers with. */
public interface BonusSink {
    /** False when the game has no bonus engine (CommandDeck older than 1.4.1). */
    boolean available();

    /** Removes every rule of BuffEffects'. */
    void clear();

    /** Registers one rule. Null when it's accepted, else why it isn't. */
    String register(String owner, String name, String ruleJson);
}
