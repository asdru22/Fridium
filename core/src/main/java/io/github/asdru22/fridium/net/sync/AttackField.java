package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.net.AttackAnswerComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Which click started a hero's latest attack and how long the next one waits, so the own hero's attack bar follows what
 * only the server knows: whether the click counted, and what the attack hit.
 */
final class AttackField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        if (!e.hasComponent(PlayerComponent.class)) return;
        Combat.clock(e).ifPresent(clock -> {
            s.attackInput = clock.started;
            s.attackWait = clock.wait;
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        // On a client only the own hero has it, and it is given the newest state.
        if (!e.hasComponent(PlayerComponent.class)) return;
        var answer = e.getOrAdd(AttackAnswerComponent.class, AttackAnswerComponent::new);
        answer.applied = b.inputSeq;
        answer.started = b.attackInput;
        answer.wait = b.attackWait;
    }
}
