package buffeffects.hytale;

import buffeffects.core.bonus.BonusSink;

/** No bonus engine: CommandDeck is older than 1.4.1, or hasn't started it. */
final class NoBonuses implements BonusSink {
    /** CommandDeck's bonus engine when it's there. Looked up at each load: CommandDeck installs it when it starts. */
    static BonusSink orDeck() {
        try {
            Class.forName("hledjolf.bonus.api.Bonuses", false, NoBonuses.class.getClassLoader());
            BonusSink deck = DeckBonuses.lookup();
            return deck == null ? new NoBonuses() : deck;
        } catch (ClassNotFoundException | LinkageError e) {
            return new NoBonuses();
        }
    }

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public void clear() {
        // nothing was registered
    }

    @Override
    public String register(String owner, String name, String ruleJson) {
        return "no bonus engine";
    }
}
