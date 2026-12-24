package io.github.asdru22.fridium.stats;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class StatNode {

    private final List<Modifier> modifiers = new ArrayList<>();
    private final List<StatNode> children = new ArrayList<>();
    private StatNode parent;
    private boolean dirty = true;
    private Map<Stat, Totals> cached;
    private boolean group;

    private StatNode() {
    }

    public static StatNode flat(Stat stat, double v, Source s) {
        return create(stat, Type.FLAT, v, s);
    }

    /**
     * A modifier of {@code percent} percent: 10 raises the stat by a tenth, -10 lowers it by a tenth.
     */
    public static StatNode percent(Stat stat, double percent, Source s) {
        return create(stat, Type.PERCENT, percent / 100, s);
    }

    public static StatNode multiplier(Stat stat, double v, Source s) {
        return create(stat, Type.MULTIPLIER, v, s);
    }

    private static StatNode create(Stat stat, Type type, double v, Source s) {
        var node = new StatNode();
        node.modifiers.add(new Modifier(stat, type, v, s));
        return node;
    }

    public static StatNode group() {
        var node = new StatNode();
        node.group = true;
        return node;
    }

    public static StatNode empty() {
        return new StatNode();
    }

    /**
     * A node holding {@code children}, such as all the modifiers of one item.
     */
    public static StatNode of(StatNode... children) {
        var node = empty();
        for (var child : children) node.addChild(child);
        return node;
    }

    public void addChild(StatNode child) {
        children.add(child);
        child.parent = this;
        invalidate();
    }

    public boolean removeAllFrom(Source source) {
        var removed = modifiers.removeIf(m -> source.equals(m.source));
        for (var c : children) {
            if (c.removeAllFrom(source)) {
                removed = true;
            }
        }
        children.removeIf(c -> {
            boolean empty = !c.group && c.modifiers.isEmpty() && c.children.isEmpty();
            if (empty) c.parent = null;
            return empty;
        });

        if (removed) {
            invalidate();
        }

        return removed;

    }

    public double damage(double base, double critMultiplierBase, boolean crit) {
        var damage = evaluate(Stat.DAMAGE, base);
        return crit ? damage * evaluate(Stat.CRIT_MULTIPLIER, critMultiplierBase) : damage;
    }

    private void invalidate() {
        dirty = true;
        if (parent != null) parent.invalidate();
    }

    private Map<Stat, Totals> totals() {
        if (!dirty) return cached;

        var result = new EnumMap<Stat, Totals>(Stat.class);
        for (var s : Stat.values()) result.put(s, Totals.IDENTITY);

        for (var m : modifiers) {
            result.merge(m.stat(), Totals.of(m), Totals::combine);
        }
        for (var child : children) {
            child.totals().forEach((s, t) -> result.merge(s, t, Totals::combine));
        }

        cached = result;
        dirty = false;
        return cached;
    }

    public void clearChildren() {
        for (var c : children) c.parent = null;
        children.clear();
        invalidate();
    }

    /**
     * Every modifier in this node and below, depth first, such as the stats an item's tooltip lists.
     */
    public List<Modifier> modifiers() {
        var all = new ArrayList<>(modifiers);
        for (var child : children) all.addAll(child.modifiers());
        return all;
    }

    public double evaluate(Stat stat, double base) {
        return stat.clamp(totals().get(stat).calculate(base));
    }

    /**
     * How a modifier's value joins the stat: each kind builds its node and its share of the totals, so a new kind is
     * one more constant here.
     */
    public enum Type {
        /** {@code value} is added to the base. */
        FLAT {
            @Override
            public StatNode node(Stat stat, double value, Source source) {
                return flat(stat, value, source);
            }

            @Override
            Totals totals(double value) {
                return new Totals(value, 0, 1);
            }
        },
        /** {@code value} is in percent when built (10 = +10%), stored as a fraction (0.1). */
        PERCENT {
            @Override
            public StatNode node(Stat stat, double value, Source source) {
                return percent(stat, value, source);
            }

            @Override
            Totals totals(double value) {
                return new Totals(0, value, 1);
            }

            @Override
            public double given(double stored) {
                return stored * 100;
            }
        },
        /** {@code value} is a factor applied last. */
        MULTIPLIER {
            @Override
            public StatNode node(Stat stat, double value, Source source) {
                return multiplier(stat, value, source);
            }

            @Override
            Totals totals(double value) {
                return new Totals(0, 0, value);
            }

            /** Scales how far the factor is from 1, which changes nothing; never below 0. */
            @Override
            public double scaled(double value, double power) {
                return Math.max(0, 1 + (value - 1) * power);
            }
        };

        /**
         * A node with one modifier of this kind, {@code value} given as {@link StatNode#flat}, {@link StatNode#percent}
         * or {@link StatNode#multiplier} take it.
         */
        public abstract StatNode node(Stat stat, double value, Source source);

        /**
         * This kind's share of the totals for a stored modifier {@code value}.
         */
        abstract Totals totals(double value);

        /**
         * A stored modifier {@code value} as it was given to {@link #node}: the same, but for a percent.
         */
        public double given(double stored) {
            return stored;
        }

        /**
         * {@code value}, given as {@link #node} takes it, made {@code power} times as strong: 1 leaves it as it is.
         */
        public double scaled(double value, double power) {
            return value * power;
        }
    }

    /**
     * {@code value} is added for FLAT, a fraction for PERCENT (0.1 is +10%), and a factor for MULTIPLIER.
     */
    public record Modifier(Stat stat, Type type, double value, Source source) {
    }

    public record Totals(double flat, double percent, double mult) {
        static final Totals IDENTITY = new Totals(0, 0, 1);

        static Totals of(Modifier m) {
            return m.type().totals(m.value());
        }

        Totals combine(Totals o) {
            return new Totals(flat + o.flat, percent + o.percent, mult * o.mult);
        }

        double calculate(double base) {
            return (base + flat) * (1 + percent) * mult;
        }
    }
}
