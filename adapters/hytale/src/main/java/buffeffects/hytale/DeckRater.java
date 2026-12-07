package buffeffects.hytale;

import buffeffects.core.format.Part;
import buffeffects.core.rating.PowerRater;
import hledjolf.power.api.EffectDescription;
import hledjolf.power.api.Power;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Rates effects with CommandDeck's {@code commanddeck.power} (power.md, {@code rateEffect}), the ecosystem's one
 * copy of Game Tactics Analysis's method. It's looked up at each rating: CommandDeck installs it when it starts.
 */
final class DeckRater implements PowerRater {
    private final Function<EffectDescription, hledjolf.power.api.Rating> power;

    DeckRater() {
        this(e -> {
            Power p = Power.lookup();
            return p == null ? null : p.rateEffect(e);
        });
    }

    DeckRater(Function<EffectDescription, hledjolf.power.api.Rating> power) {
        this.power = power;
    }

    public Rating rate(Request r) {
        List<EffectDescription.Part> parts = new ArrayList<>();
        for (Part p : r.parts()) parts.add(new EffectDescription.Part(p.type(), p.fields()));
        // The parts come at the strength being rated, so there's nothing left to scale.
        hledjolf.power.api.Rating a = power.apply(new EffectDescription(parts, r.durationSeconds(), 1.0, r.harmful()));
        if (a == null) return Rating.unrated("no_rater");
        // "cliff" and "unrated" are said by the rating itself here.
        Set<String> flags = new HashSet<>(a.flags());
        flags.remove(hledjolf.power.api.Rating.CLIFF);
        flags.remove(hledjolf.power.api.Rating.UNRATED);
        if (a.has(hledjolf.power.api.Rating.CLIFF)) return new Rating(null, true, flags, a.reason());
        if (a.steps() == null) return new Rating(null, false, flags, a.reason() == null ? "unrated" : a.reason());
        // To a millionth of a step, so a rating reads back from the ledger exactly as it was.
        double steps = Math.rint(a.steps() * 1e6) / 1e6;
        return new Rating(steps == 0 ? 0.0 : steps, false, flags);
    }
}
