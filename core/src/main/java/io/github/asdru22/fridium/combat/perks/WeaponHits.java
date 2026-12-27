package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.AttackBoost;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * {@code perk} for the hits its holder deals with its weapon only ({@link Hit#weapon}): those of abilities, artefacts
 * and answers such as thorns neither change through it nor set it off. What it does about hits its holder takes stays.
 * Every enchantment of a weapon, and every perk a weapon has of its own, is held through one.
 */
public record WeaponHits(Perk perk) implements Perk {
    @Override
    public boolean ofWeapon() {
        return true;
    }

    @Override
    public double attackMana(Entity self, double cost) {
        return perk.attackMana(self, cost);
    }

    @Override
    public double onAttack(HitResolver hits, Entity self, double mana) {
        return perk.onAttack(hits, self, mana);
    }

    @Override
    public void onSwing(HitResolver hits, Entity self, int landed) {
        perk.onSwing(hits, self, landed);
    }

    @Override
    public Hit outgoing(Entity self, Entity target, Hit hit) {
        return hit.weapon() ? perk.outgoing(self, target, hit) : hit;
    }

    @Override
    public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
        return perk.incoming(self, attacker, hit, away);
    }

    @Override
    public Hit dealing(Entity self, Entity target, Hit hit) {
        return hit.weapon() ? perk.dealing(self, target, hit) : hit;
    }

    @Override
    public Hit soaking(Entity self, Entity attacker, Hit hit) {
        return perk.soaking(self, attacker, hit);
    }

    @Override
    public boolean survives(Entity self, Entity attacker, Hit fatal) {
        return perk.survives(self, attacker, fatal);
    }

    @Override
    public void onBlock(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
        perk.onBlock(hits, self, attacker, blocked);
    }

    @Override
    public void onDodge(HitResolver hits, Entity self, Entity attacker, Hit dodged) {
        perk.onDodge(hits, self, attacker, dodged);
    }

    @Override
    public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
        if (landed.weapon()) perk.onHit(hits, self, target, landed);
    }

    @Override
    public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
        perk.onHurt(hits, self, attacker, landed);
    }

    @Override
    public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
        if (killing.weapon()) perk.onKill(hits, self, victim, killing, excess);
    }

    @Override
    public AttackBoost attacking(Entity self, AttackBoost boost) {
        return perk.attacking(self, boost);
    }

    @Override
    public void onCast(HitResolver hits, World world, Entity self, double paid) {
        perk.onCast(hits, world, self, paid);
    }

    @Override
    public void tick(Entity self) {
        perk.tick(self);
    }

    @Override
    public void takenOff(Entity self) {
        perk.takenOff(self);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return perk.args(stats);
    }
}
