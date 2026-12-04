package buffeffects.hytale;

import buffeffects.core.engine.Engine;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathSystems;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/** The game events the engine needs: a hit (for {@code breaks_on_hit}) and a death (for {@code on_death}). */
final class Systems {
    private Systems() {
    }

    static String uuidOf(Store<EntityStore> store, Ref<EntityStore> ref) {
        UUIDComponent u = store.getComponent(ref, UUIDComponent.getComponentType());
        return u == null ? null : u.getUuid().toString();
    }

    /** After the damage filters (inspect group): damage that got through, with an amount, breaks regeneration. */
    static final class OnDamage extends DamageEventSystem {
        private final Engine engine;
        private final HytalePort port;

        OnDamage(Engine engine, HytalePort port) {
            this.engine = engine;
            this.port = port;
        }

        @Override
        public SystemGroup<EntityStore> getGroup() {
            return DamageModule.get().getInspectDamageGroup();
        }

        @Override
        public Query<EntityStore> getQuery() {
            return UUIDComponent.getComponentType();
        }

        @Override
        public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store, CommandBuffer<EntityStore> buffer, Damage damage) {
            if (damage.isCancelled() || damage.getAmount() <= 0) return;
            UUIDComponent u = chunk.getComponent(index, UUIDComponent.getComponentType());
            if (u == null) return;
            String id = u.getUuid().toString();
            if (port.targets.containsKey(id)) engine.onDamaged(id);
        }
    }

    /**
     * Whether an interaction chain the bearer starts is an attack, for {@code "ends_on": ["attack"]}
     * (effects.md 1.1 section 8). The game raises InteractionChainStartEvent on the attacker before the
     * chain's first tick, for a player's client and for an NPC alike, and before anything is hit, so misses
     * count (probe 2026-11-29, BFX-030). Breaking a block doesn't count where it can be told apart; where it
     * can't, it counts.
     *
     * @param type       the chain's interaction type (Primary, Secondary, ...)
     * @param attackTags the root interaction's {@code Attack} tags: Melee, Ranged, or Block (a guard)
     * @param weapon     the held item is a weapon
     * @param atBlock    the chain starts aimed at a block
     * @param atEntity   the chain starts aimed at an entity
     */
    static boolean isAttack(String type, java.util.Collection<String> attackTags, boolean weapon, boolean atBlock, boolean atEntity) {
        boolean primary = "Primary".equals(type);
        if (!primary && !"Secondary".equals(type) && !isAbility(type)) return false;
        if (attackTags.contains("Block")) return false; // a shield or a guard
        if (attackTags.contains("Melee") || attackTags.contains("Ranged") || weapon) return true;
        if (!primary) return false; // using, eating, placing, tilling; an ability that isn't a weapon's
        return !atBlock || atEntity; // a punch or a tool's swing; mining a block isn't one
    }

    /**
     * The slots that hold abilities, such as a weapon's signature move (BFX-D047: they count when they can deal
     * damage). Ability4 isn't one of them: the game's crossbows reload there.
     */
    static boolean isAbility(String type) {
        return "Ability1".equals(type) || "Ability2".equals(type) || "Ability3".equals(type);
    }

    /**
     * Whether the bearer can pay for the ability this chain starts. The start event comes before the game checks
     * the cost, so without this, pressing the key with too little signature energy would count as an attack.
     * Every signature move checks its cost first, directly or through a variable of the held item (the daggers').
     * A chain without a cost can always be paid for.
     */
    static boolean canPay(com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction root,
                          java.util.Map<String, String> vars, EntityStatMap stats, int depth) {
        if (root == null || depth > 4) return true;
        for (int i = 0; i < root.getOperationMax(); i++) {
            var op = root.getOperation(i);
            if (op == null) continue;
            if (!(op.getInnerOperation() instanceof com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction in)) continue;
            switch (in.toPacket()) {
                case com.hypixel.hytale.protocol.StatsConditionInteraction c -> {
                    return canPay(c, stats);
                }
                case com.hypixel.hytale.protocol.ReplaceInteraction r -> {
                    String id = vars == null ? null : vars.get(r.variable);
                    var roots = com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction.getAssetMap();
                    return canPay(id != null ? roots.getAsset(id) : roots.getAsset(r.defaultValue), vars, stats, depth + 1);
                }
                default -> { }
            }
        }
        return true;
    }

    /** The game's own test (StatsConditionInteraction.canAfford, which isn't public). */
    private static boolean canPay(com.hypixel.hytale.protocol.StatsConditionInteraction c, EntityStatMap stats) {
        if (c.costs == null) return true;
        if (stats == null) return false;
        for (var cost : c.costs.entrySet()) {
            var stat = stats.get(cost.getKey().intValue());
            if (stat == null) return false;
            float have = c.valueType == com.hypixel.hytale.protocol.ValueType.Absolute ? stat.get() : stat.asPercentage() * 100f;
            if (c.lessThan) {
                if (have >= cost.getValue()) return false;
            } else if (have < cost.getValue() && !(c.lenient && have > 0 && stat.getMin() < 0)) {
                return false;
            }
        }
        return true;
    }

    /** The bearer starts an interaction chain: an attack ends effects with {@code "ends_on": ["attack"]}. */
    static final class OnChainStart extends com.hypixel.hytale.component.system.EntityEventSystem<EntityStore,
            com.hypixel.hytale.server.core.modules.interaction.event.InteractionChainStartEvent> {
        private final Engine engine;
        private final HytalePort port;

        OnChainStart(Engine engine, HytalePort port) {
            super(com.hypixel.hytale.server.core.modules.interaction.event.InteractionChainStartEvent.class);
            this.engine = engine;
            this.port = port;
        }

        @Override
        public Query<EntityStore> getQuery() {
            return UUIDComponent.getComponentType();
        }

        @Override
        public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store, CommandBuffer<EntityStore> buffer,
                           com.hypixel.hytale.server.core.modules.interaction.event.InteractionChainStartEvent e) {
            if (e.isCancelled()) return;
            UUIDComponent u = chunk.getComponent(index, UUIDComponent.getComponentType());
            if (u == null) return;
            String id = u.getUuid().toString();
            if (!port.targets.containsKey(id) || !engine.endsOn(id, "attack")) return;
            java.util.List<String> tags = new java.util.ArrayList<>();
            var chain = e.getChain();
            var root = chain == null ? null : chain.getInitialRootInteraction();
            if (root != null && root.getData() != null && root.getData().getRawTags() != null) {
                String[] t = root.getData().getRawTags().get("Attack");
                if (t != null) tags.addAll(java.util.List.of(t));
            }
            var ctx = e.getContext();
            var held = ctx == null ? null : ctx.getHeldItem();
            var item = held == null ? null : held.getItem();
            var data = chain == null ? null : chain.getChainData();
            boolean atBlock = data != null && data.blockPosition != null;
            boolean atEntity = data != null && data.entityId >= 0 || ctx != null && ctx.getTargetEntity() != null;
            String type = String.valueOf(e.getType());
            if (isAttack(type, tags, item != null && item.getWeapon() != null, atBlock, atEntity)
                    && (!isAbility(type) || canPay(root, ctx == null ? null : ctx.getInteractionVars(),
                            chunk.getComponent(index, EntityStatMap.getComponentType()), 0))) {
                engine.onBearerEvent(id, "attack");
            }
        }
    }

    /** A DeathComponent was added: the target died. */
    static final class OnDeath extends DeathSystems.OnDeathSystem {
        private final Engine engine;
        private final HytalePort port;

        OnDeath(Engine engine, HytalePort port) {
            this.engine = engine;
            this.port = port;
        }

        @Override
        public Query<EntityStore> getQuery() {
            return UUIDComponent.getComponentType();
        }

        @Override
        public void onComponentAdded(Ref<EntityStore> ref, DeathComponent death, Store<EntityStore> store, CommandBuffer<EntityStore> buffer) {
            String id = uuidOf(store, ref);
            if (id == null || !port.targets.containsKey(id)) return;
            HytalePort.Tracked t = port.targets.get(id);
            t.alive = false;
            engine.onDeath(id);
        }
    }
}
