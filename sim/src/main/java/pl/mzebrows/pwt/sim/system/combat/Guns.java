package pl.mzebrows.pwt.sim.system.combat;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import pl.mzebrows.pwt.sim.Life;
import pl.mzebrows.pwt.sim.Rng;
import pl.mzebrows.pwt.sim.Spawner;
import pl.mzebrows.pwt.sim.component.Body;
import pl.mzebrows.pwt.sim.component.Collider;
import pl.mzebrows.pwt.sim.component.Faction;
import pl.mzebrows.pwt.sim.component.Handle;
import pl.mzebrows.pwt.sim.component.Heat;
import pl.mzebrows.pwt.sim.component.Position;
import pl.mzebrows.pwt.sim.component.Shake;
import pl.mzebrows.pwt.sim.component.Slowed;
import pl.mzebrows.pwt.sim.component.Stunned;
import pl.mzebrows.pwt.sim.component.Tally;
import pl.mzebrows.pwt.sim.component.Velocity;
import pl.mzebrows.pwt.sim.component.Vitality;
import pl.mzebrows.pwt.sim.component.Weapon;
import pl.mzebrows.pwt.sim.def.Defs;
import pl.mzebrows.pwt.sim.def.WeaponDef;
import pl.mzebrows.pwt.sim.def.WeaponKind;
import pl.mzebrows.pwt.sim.system.upgrade.Modifiers;

/**
 * What it costs to pull a trigger and what comes out of it, in one place, for everything that pulls
 * one - a commander, a trooper, a shooting alien, a turret and the boss's barrage.
 *
 * <p>Every shooter asks the same questions - may I, what goes in the air, what did it cost - and the
 * answers must not depend on whose hands the gun is in. So the gun, where it stands, how big it is and
 * whose side it is on are all read off the firer here rather than handed in; what a caller still says
 * is only what the firer cannot: which way, whose tally a kill counts for (a turret's is its crew's,
 * G0044), and - for a creature that fires faster up close - the cooldown. Something with no
 * {@link Heat} never runs hot.
 *
 * <p>A pull may start a <strong>burst</strong>: shots that leave one after another, a gun's gap apart, each along
 * the aim as it leaves. The pull fires the first and pays the pull's costs; {@link #follow} fires the rest, one a
 * gap, paying only their heat - so every shooter that pulls a trigger also calls it once a tick, and a shooter whose
 * aim moves steers what is still to leave ({@link #steer}). A started burst always finishes, through its own kick, and
 * the next pull waits for it ({@link #ready}); only a man off his feet fires no more of it.
 *
 * <p>One per simulation, built with the shared scatter stream, so every pellet any shooter throws is
 * drawn from the one place.
 */
public final class Guns {

    private static final ComponentMapper<Weapon> WEAPON = ComponentMapper.getFor(Weapon.class);
    private static final ComponentMapper<Position> POSITION = ComponentMapper.getFor(Position.class);
    private static final ComponentMapper<Body> BODY = ComponentMapper.getFor(Body.class);
    private static final ComponentMapper<Faction> FACTION = ComponentMapper.getFor(Faction.class);
    private static final ComponentMapper<Heat> HEAT = ComponentMapper.getFor(Heat.class);
    private static final ComponentMapper<Slowed> SLOWED = ComponentMapper.getFor(Slowed.class);
    private static final ComponentMapper<Vitality> VITALITY = ComponentMapper.getFor(Vitality.class);
    private static final ComponentMapper<Velocity> VELOCITY = ComponentMapper.getFor(Velocity.class);
    private static final ComponentMapper<Stunned> STUNNED = ComponentMapper.getFor(Stunned.class);
    private static final ComponentMapper<Collider> COLLIDER = ComponentMapper.getFor(Collider.class);
    private static final ComponentMapper<Shake> SHAKE = ComponentMapper.getFor(Shake.class);
    private static final ComponentMapper<Handle> HANDLE = ComponentMapper.getFor(Handle.class);

    /** How long a spool's slow lasts from the tick it was spooled on: this tick and the next (G0133). */
    private static final int HELD_TICKS = 2;

    private final Spawner spawner;
    private final Modifiers modifiers;
    private final Rng scatter;
    private final float muzzleGap;
    private final Defs<WeaponKind, WeaponDef> weapons;
    private final float[] muzzle = new float[2];

    /**
     * @param scatter how loosely a gun throws, for every shooter; not how badly a creature aims
     * @param muzzleGap how far clear of the firer's body a shot leaves, for every gun there is
     * @param weapons every gun, for what an orb's beam shot takes before the gun's damage is folded in (G0128)
     */
    public Guns(
            Spawner spawner, Modifiers modifiers, Rng scatter, float muzzleGap, Defs<WeaponKind, WeaponDef> weapons) {
        this.spawner = spawner;
        this.modifiers = modifiers;
        this.scatter = scatter;
        this.muzzleGap = muzzleGap;
        this.weapons = weapons;
    }

    /**
     * How far from the middle of whoever holds it the gun in its hands reaches: past its body and the gap a shot
     * leaves by, to the far edge of a shot at the end of its flight. What a slam's circle is drawn to (G0071).
     */
    public float reach(Entity holder) {
        Weapon weapon = WEAPON.get(holder);
        return BODY.get(holder).radius
                + muzzleGap
                + weapon.muzzleClearance
                + weapon.projectileRadius * 2f
                + weapon.projectileRange;
    }

    /**
     * Whether this thing may fire at all this tick: the gun is off cooldown, its last burst has finished and it has not
     * stopped itself.
     */
    public boolean ready(Entity firer) {
        Weapon weapon = WEAPON.get(firer);
        if (!weapon.ready() || weapon.bursting()) {
            return false;
        }
        return !HEAT.has(firer) || !HEAT.get(firer).locked;
    }

    /** One pull of the firer's gun along this aim, charged at the gun's own cooldown. */
    public void pull(Entity firer, float aimX, float aimY, int credit) {
        pull(firer, aimX, aimY, credit, WEAPON.get(firer).cooldownTicks);
    }

    /**
     * One pull of the firer's gun along this aim, and what it costs: {@link #volley}, then {@link
     * #spend}. Assumes {@link #ready} was asked first.
     *
     * @param cooldownTicks the wait this pull charges before upgrades and wounds are folded in - the
     *     gun's own for everything but a creature that fires faster up close
     */
    public void pull(Entity firer, float aimX, float aimY, int credit, int cooldownTicks) {
        volley(firer, aimX, aimY, credit);
        spend(firer, aimX, aimY, cooldownTicks);
        Weapon weapon = WEAPON.get(firer);
        weapon.burstLeft = modifiers.burstShots(firer, weapon.kind, weapon.burstShots) - 1;
        weapon.burstWaitTicks = weapon.burstGapTicks;
        weapon.burstAimX = aimX;
        weapon.burstAimY = aimY;
        weapon.burstCredit = credit;
    }

    /**
     * The next shot of the firer's burst, once its gap has run: along the burst's aim as it stands, charged its heat
     * and nothing else - no cooldown, no kick. Called once a tick by every shooter that pulls, before it asks {@link
     * #ready}; does nothing with no burst under way. A man off his feet fires no more of his.
     */
    public void follow(Entity firer) {
        Weapon weapon = WEAPON.get(firer);
        if (!weapon.bursting()) {
            return;
        }
        if (Life.down(firer)) {
            weapon.burstLeft = 0;
            return;
        }
        if (weapon.burstWaitTicks > 0) {
            return;
        }
        volley(firer, weapon.burstAimX, weapon.burstAimY, weapon.burstCredit);
        heat(firer, weapon);
        weapon.burstLeft--;
        weapon.burstWaitTicks = weapon.burstGapTicks;
    }

    /** Points what is left of the firer's burst along this aim, a unit vector: each shot leaves along his aim as it is fired. */
    public void steer(Entity firer, float aimX, float aimY) {
        Weapon weapon = WEAPON.get(firer);
        if (weapon.bursting()) {
            weapon.burstAimX = aimX;
            weapon.burstAimY = aimY;
        }
    }

    /**
     * Everything one pull of the firer's gun puts in the air, along the direction it was aimed, charged
     * to nothing. A barrage calls this straight: its pattern, not the gun, keeps the time.
     *
     * <p>The aim must be a unit vector already carrying the shooter's cone; the gun's scatter is
     * applied here per pellet, by rotation. {@code credit} is the slot of the player whose tally a kill
     * by these shots counts for, or {@link Tally#NOBODY} (G0044). What each shot does is read once, for
     * the whole pull - the blast a shot or a limpet leaves included: part of what the gun does, so the one read of
     * {@code gun_damage} moves it with the shot (G0127).
     */
    public void volley(Entity firer, float aimX, float aimY, int credit) {
        volley(firer, aimX, aimY, credit, 0f);
    }

    /**
     * The same, every shot stopping {@code stopAt} from the firer's middle - never further than the gun reaches - or
     * at the gun's own reach for zero. How a stepped pattern lays its shots along the way to its aim (G0073); the
     * muzzle's distance is this class's to know.
     */
    public void volley(Entity firer, float aimX, float aimY, int credit, float stopAt) {
        Weapon weapon = WEAPON.get(firer);
        Position at = POSITION.get(firer);
        float bodyRadius = BODY.get(firer).radius;
        float range = weapon.projectileRange;
        if (stopAt > 0f) {
            // Never down to zero, which would be "until it hits something": a shot stopping at the muzzle stops there.
            float flight = Math.max(stopAt - bodyRadius - muzzleGap - weapon.muzzleClearance, Float.MIN_VALUE);
            range = range > 0f ? Math.min(range, flight) : flight;
        }
        int pellets = weapon.pellets < 1 ? 1 : weapon.pellets;
        int damage = scaled(firer, weapon, weapon.damage);
        int blast = scaled(firer, weapon, weapon.blastDamage);
        int beam = weapon.beam.enabled()
                ? scaled(firer, weapon, weapons.of(weapon.beam.gun()).damage())
                : 0;
        float speed = modifiers.shotSpeed(firer, weapon.kind, weapon.projectileSpeed);
        for (int pellet = 0; pellet < pellets; pellet++) {
            float directionX = aimX;
            float directionY = aimY;
            if (weapon.halfSpreadRadians > 0f) {
                float turn = (scatter.nextFloat() * 2f - 1f) * weapon.halfSpreadRadians;
                float cos = (float) StrictMath.cos(turn);
                float sin = (float) StrictMath.sin(turn);
                directionX = aimX * cos - aimY * sin;
                directionY = aimX * sin + aimY * cos;
            }
            Muzzle.next(at.x, at.y, bodyRadius, weapon, muzzleGap, directionX, directionY, muzzle);
            if (weapon.limpet.enabled()) {
                // A gun that throws a limpet throws it from the same muzzle a shot leaves by (G0100).
                spawner.spawnLimpet(
                        muzzle[0],
                        muzzle[1],
                        directionX,
                        directionY,
                        weapon,
                        speed,
                        blast,
                        HANDLE.has(firer) ? HANDLE.get(firer).id : Handle.NOBODY,
                        FACTION.get(firer).side,
                        credit);
                continue;
            }
            spawner.spawnProjectile(
                    muzzle[0],
                    muzzle[1],
                    directionX,
                    directionY,
                    weapon,
                    speed,
                    damage,
                    blast,
                    beam,
                    FACTION.get(firer).side,
                    credit,
                    range);
        }
    }

    /**
     * What holding a gun that spools costs its holder this tick (G0133): he keeps {@code keep} of his pace - a slow from
     * the gun he holds, as the beam's is, never a stun - for this tick and the next, so it lets go almost as soon as he
     * does. The other writer of a holder's own slow, beside {@link #spend}. A slow already on him at least as bad is
     * left to run its own clock, so the spool never cuts glue or a hit down to its two ticks.
     */
    public void hold(Entity firer, float keep) {
        if (!SLOWED.has(firer)) {
            return;
        }
        Slowed slowed = SLOWED.get(firer);
        if (slowed.factor() <= keep && slowed.remainingTicks >= HELD_TICKS) {
            return;
        }
        slowed.apply(keep, HELD_TICKS);
    }

    /** A lance let go (G0133): it runs the whole heat bar to the stop, a reload drawn as the arc (G0058). */
    public void spendLance(Entity firer) {
        if (HEAT.has(firer)) {
            HEAT.get(firer).spend(1f);
        }
    }

    /**
     * Shot {@code shot} of the {@code shots} the firer's gun's lance fires, along this way, flying {@code range}: the
     * shot after a muzzle like every other, landing its share of the lance's damage - the gun's damage scale folded
     * into the whole first, then split exactly, so the shots add up to it with nothing rounded (G0054, G0127).
     *
     * @return the shot, so the lance can follow its first
     */
    public Entity lanceShot(Entity firer, float aimX, float aimY, int credit, int shot, int shots, float range) {
        Weapon weapon = WEAPON.get(firer);
        long total = scaled(firer, weapon, weapon.lance.damage());
        int share = (int) (total * (shot + 1) / shots - total * shot / shots);
        Position at = POSITION.get(firer);
        Muzzle.next(at.x, at.y, BODY.get(firer).radius, weapon, muzzleGap, aimX, aimY, muzzle);
        return spawner.spawnLanceShot(
                muzzle[0], muzzle[1], aimX, aimY, weapon.lance.gun(), share, FACTION.get(firer).side, credit, range);
    }

    /**
     * A number of what this gun does - its shot's damage, the blast its shot or limpet leaves, an orb's beam - with the gun's damage
     * scale folded in: the one place {@code GUN_DAMAGE} is read, so a shot and its blast cannot drift apart (G0127).
     */
    private int scaled(Entity firer, Weapon weapon, int base) {
        return modifiers.gunDamage(firer, weapon.kind, base);
    }

    /**
     * Charges a shot to the cooldown, to the heat, to the shooter's own pace, to his footing and to the
     * ground he stands on - whichever of the five this gun actually asks for.
     *
     * <p>A shooter with no {@code Slowed} - a turret - is unaffected by a self-slow, and one that cannot
     * be moved by a kick; one with no {@code Shake} - anything but a man - shakes nothing. The cooldown is the one place {@code FIRE_COOLDOWN} is read, for every shooter
     * there is.
     */
    private void spend(Entity firer, float aimX, float aimY, int cooldownTicks) {
        Weapon weapon = WEAPON.get(firer);
        // A wounded man is slower on the trigger; his hand strike and his throw are not (G0053).
        int base = VITALITY.has(firer)
                ? Math.round(cooldownTicks * VITALITY.get(firer).cooldownFactor())
                : cooldownTicks;
        weapon.remainingTicks = modifiers.fireCooldownTicks(firer, weapon.kind, base);
        heat(firer, weapon);
        if (SLOWED.has(firer)) {
            SLOWED.get(firer).apply(weapon.selfSlowFactor, weapon.selfSlowTicks);
        }
        kick(firer, weapon, aimX, aimY);
        if (weapon.shakeStrength > 0f && SHAKE.has(firer)) {
            // The ground moves where it was fired; what the view does about it is the client's.
            SHAKE.get(firer).set(weapon.shakeStrength, weapon.shakeRadius, weapon.shakeTicks);
        }
    }

    /**
     * What one shot - a pull's, or a later one of its burst - adds to its holder's heat: the one place {@code
     * HEAT_PER_SHOT} is read. Something with no {@link Heat} never runs hot.
     */
    private void heat(Entity firer, Weapon weapon) {
        if (HEAT.has(firer)) {
            HEAT.get(firer).spend(modifiers.heatPerShot(firer, weapon.kind, weapon.heatPerShot));
        }
    }

    /**
     * Throws the shooter back along his aim, as a blow throws what it lands on - his velocity for now,
     * his control for as long as it lasts, bleeding off as it goes - but it is not a blow: nothing lands,
     * so no shield breaks and nothing is provoked. Something that is not moved by a throw - a mount, the
     * boss - is not moved by this one. Once a pull, so a burst kicks at its first shot alone; the one place {@code
     * KICK} is read.
     */
    private void kick(Entity firer, Weapon weapon, float aimX, float aimY) {
        if (weapon.recoilTicks <= 0 || !VELOCITY.has(firer) || !STUNNED.has(firer)) {
            return;
        }
        if (COLLIDER.has(firer) && !COLLIDER.get(firer).movable) {
            return;
        }
        float speed = modifiers.kickSpeed(firer, weapon.kind, weapon.recoilSpeed);
        if (speed <= 0f) {
            return;
        }
        VELOCITY.get(firer).set(-aimX * speed, -aimY * speed);
        STUNNED.get(firer).apply(weapon.recoilTicks, speed / weapon.recoilSeconds);
    }
}
