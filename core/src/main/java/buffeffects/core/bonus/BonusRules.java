package buffeffects.core.bonus;

import buffeffects.api.ActiveApplication;
import buffeffects.api.BuffEffects;
import buffeffects.core.format.EffectDef;
import buffeffects.core.format.EffectLoader.Loaded;
import buffeffects.core.format.EffectLoader.LoadedSet;
import buffeffects.core.format.Issue;
import buffeffects.core.format.Part;
import buffeffects.core.json.Json;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * {@code bonus} parts as CommandDeck bonus rules (effects.md section 6, "Bonuses"). Each rule holds while the bearer
 * has the effect, so nothing is applied or removed: the rules are registered at load, and CommandDeck asks.
 * <p>
 * A plain part is one rule. A {@code per_stack} part is one rule per stack level, each in a group of its own, because
 * rules in one group never add up. Level 1 is shared with the plain parts of the same stacking category.
 */
public final class BonusRules {
    /** The owner of every rule is this, '/' and the mod that defines the effect. */
    public static final String OWNER = "Hledjolf:BuffEffects";

    private BonusRules() {
    }

    /** One rule, ready to register. {@code json} is in CommandDeck's format (bonus.md, "Rules"). */
    public record Rule(String owner, String name, String json) {
    }

    /**
     * Replaces every registered rule with the ones {@code set} needs on {@code game}. Returns what there is to say:
     * {@code bonus_unavailable} for each effect whose bonus does nothing here, {@code bonus_refused} for a rule that
     * wasn't accepted. The effects themselves stay as they are.
     */
    public static List<Issue> sync(LoadedSet set, String game, BonusSink sink) {
        List<Issue> out = new ArrayList<>();
        boolean available = sink.available();
        if (available) sink.clear();
        for (Loaded l : set.effects().values()) {
            if (!l.usable()) continue;
            List<Rule> rules = of(l.def(), game);
            if (rules.isEmpty()) continue;
            if (!available) {
                out.add(Issue.warning("bonus_unavailable", null, l.def().fullId(), "/parts",
                        "its bonus does nothing here: that needs CommandDeck 1.4.1 or later. The rest of the effect works"));
                continue;
            }
            for (Rule r : rules) {
                String why = sink.register(r.owner(), r.name(), r.json());
                if (why == null) continue;
                // One line for the effect: the same trouble would repeat for each of its stack levels.
                out.add(Issue.warning("bonus_refused", null, l.def().fullId(), "/parts", "CommandDeck refused the bonus rule " + r.name() + ": " + why));
                break;
            }
        }
        return out;
    }

    /** The rules of one effect on one game, in the order of its parts. */
    public static List<Rule> of(EffectDef d, String game) {
        List<Rule> out = new ArrayList<>();
        int n = 0;
        for (Part p : d.partsOn(game)) {
            if (!p.type().equals("bonus")) continue;
            n++;
            String name = d.id() + "." + n;
            if (!p.bool("per_stack", false)) {
                out.add(rule(d, p, name, 1, false));
                continue;
            }
            // '/' before the level: an id may have dots and digits of its own.
            for (int level = 1; level <= d.maxStacks(); level++) out.add(rule(d, p, name + "/" + level, level, true));
        }
        return out;
    }

    private static Rule rule(EffectDef d, Part p, String name, int level, boolean perStack) {
        Map<String, Object> when = new LinkedHashMap<>();
        when.put("type", perStack ? "buffeffects.stacks" : "buffeffects.has_effect");
        when.put("effect", "buffeffects:" + d.fullId());
        // Held back by its stacking category, an effect brings no bonus (BFX-D051).
        when.put("active", true);
        if (perStack) {
            when.put("op", "ge");
            when.put("value", (long) level);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("kind", p.str("kind"));
        r.put("value", p.fields().get("value"));
        r.put("group", group(d, level));
        r.put("when", when);
        if (p.fields().get("scope") != null) r.put("scope", p.fields().get("scope"));
        return new Rule(OWNER + "/" + d.mod(), name, Json.write(r, false));
    }

    /**
     * The applications of {@code effect} on {@code target} that count: with {@code activeOnly}, not those held back by
     * their stacking category. What {@code buffeffects.has_effect} and {@code buffeffects.stacks} ask with
     * {@code "active": true}. Waiting for the model slot doesn't hold a bonus back: only the look waits.
     */
    public static int stacks(BuffEffects api, String target, String effect, boolean activeOnly) {
        if (!activeOnly) return api.stacks(target, effect);
        int n = 0;
        for (ActiveApplication a : api.active(target)) {
            if (a.effect().equals(effect) && (a.dormant() == null || !a.dormant().startsWith("category:"))) n++;
        }
        return n;
    }

    /**
     * What doesn't add up with what, at one stack level: {@code buffeffects:<category>/<level>}, or
     * {@code buffeffects:<group>/<name>/<id>/<level>} without a category. CommandDeck's group names are lower case, with
     * no second ':'. A category has no '/', so the two forms never meet.
     */
    static String group(EffectDef d, int level) {
        String what = d.stackingCategory() != null ? d.stackingCategory()
                : d.mod().toLowerCase(Locale.ROOT).replace(':', '/') + "/" + d.id();
        return "buffeffects:" + what + "/" + level;
    }
}
