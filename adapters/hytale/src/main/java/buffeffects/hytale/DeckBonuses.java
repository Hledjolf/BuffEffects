package buffeffects.hytale;

import buffeffects.core.bonus.BonusRules;
import buffeffects.core.bonus.BonusSink;
import hledjolf.bonus.api.Bonuses;
import hledjolf.bonus.api.Registered;

/**
 * CommandDeck's bonus engine ({@code commanddeck.bonus}, {@code hledjolf.bonus.api}), where the rules of {@code bonus}
 * parts go. It's there from CommandDeck 1.4.1, and BuffEffects takes 1.3.0, so {@link NoBonuses#orDeck} checks for
 * the classes first: without them this class is never loaded.
 */
final class DeckBonuses implements BonusSink {
    private final Bonuses bonuses;

    private DeckBonuses(Bonuses bonuses) {
        this.bonuses = bonuses;
    }

    /** Null when CommandDeck hasn't started the engine, or it speaks another major version. */
    static BonusSink lookup() {
        Bonuses b = Bonuses.lookup();
        return b == null || !b.apiVersion().startsWith("1.") ? null : new DeckBonuses(b);
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public void clear() {
        bonuses.removeAll(BonusRules.OWNER);
    }

    @Override
    public String register(String owner, String name, String ruleJson) {
        Registered r = bonuses.registerRule(owner, name, ruleJson);
        return r.ok() ? null : r.reason();
    }
}
