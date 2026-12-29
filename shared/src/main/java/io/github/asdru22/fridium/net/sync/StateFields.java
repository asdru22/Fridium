package io.github.asdru22.fridium.net.sync;

import java.util.List;

/**
 * Every {@link StateField} a snapshot carries, in the order clients read them.
 */
public final class StateFields {
    public static final List<StateField> ALL = List.of(
        new HealthField(),
        new AbsorbField(),
        new ManaField(),
        new LevelField(),
        new ReachField(),
        new AttackField(),
        new ChargeField(),
        new EffectsField(),
        new UnkillableField(),
        new CooldownsField(),
        new DoorField(),
        new HoldField(),
        new CoinAmountField(),
        new MovementField(),
        new TauntField(),
        new HiddenField(),
        new FaceAimField(),
        new GuardField(),
        new LinksField(),
        new HookField(),
        new WireField(),
        new BeamField(),
        new RushField(),
        new SlamField(),
        new BossField(),
        new AreaField(),
        new DomeField(),
        new ShutField());

    private StateFields() {
    }
}
