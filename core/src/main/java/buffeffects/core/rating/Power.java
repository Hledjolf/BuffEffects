package buffeffects.core.rating;

import buffeffects.core.format.EffectDef;
import buffeffects.core.format.Part;
import buffeffects.core.rating.PowerRater.Rating;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Prepares what the rater sees, and answers what BuffEffects decides without it: an effect that's only
 * looks, icons, shapes and messages is cosmetic; a {@code bonus} isn't rated, since its kind's cap holds it, but it isn't cosmetic either; a {@code leech} has no rule yet, so an effect that's only leech is unrated and any other's rating leaves it out, noting why; {@code intangible} (with its can't-attack) is cosmetic and
 * flagged {@code escape} (decided 2026-11-05).
 */
public final class Power {
    /** Points on the power scale in one step (a factor of 1.25): 1000 times the base-10 logarithm of 1.25. */
    public static final double POINTS_PER_STEP = 96.91001300805641;

    private Power() {
    }

    /** What people see of a rating in steps: whole points with their sign ({@code +58 points}). */
    public static String shown(double steps) {
        long p = Math.round(steps * POINTS_PER_STEP);
        return (p > 0 ? "+" : "") + p + (p == 1 || p == -1 ? " point" : " points");
    }

    /** Why a {@code leech} part isn't in a rating: GameTacticsAnalysis has no rule for it yet. */
    public static final String NO_LEECH_RULE = "no rule for leech";

    /** Part types that are never rated (effects.md section 11). */
    static final Set<String> UNRATED = Set.of("message", "intangible", "light", "bonus", "leech");

    /** The parts a rating counts: everything but messages, lights, bonuses, intangible and what intangible added. */
    public static List<Part> ratedParts(List<Part> parts) {
        List<Part> out = new ArrayList<>();
        for (Part p : parts) {
            if (UNRATED.contains(p.type())) continue;
            if ("intangible".equals(p.fields().get("added_by"))) continue;
            out.add(p);
        }
        return out;
    }

    /**
     * Rates an effect at a strength and a duration (seconds, null for the whole fight). Never null: an
     * effect with no rater, or with a part the rater can't rate, is {@link Rating#unrated(String)}.
     */
    public static Rating rate(EffectDef def, String game, List<Part> nativeParts, double strength, Double seconds,
                              PowerRater rater) {
        List<Part> all = new ArrayList<>(def.partsOn(game));
        all.addAll(nativeParts);
        List<Part> rated = new ArrayList<>();
        for (Part p : ratedParts(all)) rated.add(p.scaled(strength));
        Set<String> flags = new HashSet<>();
        if (def.has("intangible")) flags.add("escape");
        boolean leech = all.stream().anyMatch(p -> p.type().equals("leech"));
        if (rated.isEmpty()) {
            if (leech) return Rating.unrated(NO_LEECH_RULE); // effects.md 1.3 section 6: no rule yet; the leech cap bounds it
            if (all.stream().noneMatch(p -> p.type().equals("bonus"))) flags.add("cosmetic");
            return new Rating(0.0, false, flags);
        }
        if (rater == null) return Rating.unrated("no_rater");
        Rating r = rater.rate(new PowerRater.Request(rated, seconds, game, def.harmful()));
        if (r == null) return Rating.unrated("unrated");
        flags.addAll(r.flags());
        if (leech && r.note() == null && r.steps() != null) return new Rating(r.steps(), r.cliff(), flags, NO_LEECH_RULE);
        return new Rating(r.steps(), r.cliff(), flags, r.note());
    }

    /** The duration a load-time rating assumes: the longest a caller may ask for. */
    public static Double ratedSeconds(EffectDef def) {
        if (!def.duration().hasRunTime()) return null;
        if (def.durationBounds() != null) return def.durationBounds().max();
        return def.duration().runMs() / 1000.0;
    }
}
