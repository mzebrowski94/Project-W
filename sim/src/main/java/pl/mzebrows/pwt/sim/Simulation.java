package pl.mzebrows.pwt.sim;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.core.PooledEngine;
import com.badlogic.ashley.utils.ImmutableArray;
import pl.mzebrows.pwt.map.Maps;
import pl.mzebrows.pwt.map.Terrain;
import pl.mzebrows.pwt.map.TileMap;
import pl.mzebrows.pwt.map.TileRect;
import pl.mzebrows.pwt.sim.collision.Solid;
import pl.mzebrows.pwt.sim.component.Commander;
import pl.mzebrows.pwt.sim.component.Dash;
import pl.mzebrows.pwt.sim.component.Door;
import pl.mzebrows.pwt.sim.component.Intent;
import pl.mzebrows.pwt.sim.component.Invulnerable;
import pl.mzebrows.pwt.sim.component.Lair;
import pl.mzebrows.pwt.sim.component.Level;
import pl.mzebrows.pwt.sim.component.Position;
import pl.mzebrows.pwt.sim.component.Presence;
import pl.mzebrows.pwt.sim.component.Returns;
import pl.mzebrows.pwt.sim.component.Tally;
import pl.mzebrows.pwt.sim.component.Thrower;
import pl.mzebrows.pwt.sim.component.Waves;
import pl.mzebrows.pwt.sim.component.Weapon;
import pl.mzebrows.pwt.sim.def.Cycle;
import pl.mzebrows.pwt.sim.def.EmplacementKind;
import pl.mzebrows.pwt.sim.def.Look;
import pl.mzebrows.pwt.sim.def.PickupKind;
import pl.mzebrows.pwt.sim.def.Side;
import pl.mzebrows.pwt.sim.def.SlickDef;
import pl.mzebrows.pwt.sim.def.UnitKind;
import pl.mzebrows.pwt.sim.def.WeaponKind;
import pl.mzebrows.pwt.sim.def.WorkedSiteKind;
import pl.mzebrows.pwt.sim.system.appearance.AppearanceSystem;
import pl.mzebrows.pwt.sim.system.combat.CollisionSystem;
import pl.mzebrows.pwt.sim.system.combat.CooldownSystem;
import pl.mzebrows.pwt.sim.system.combat.DamageSystem;
import pl.mzebrows.pwt.sim.system.combat.GrenadeSystem;
import pl.mzebrows.pwt.sim.system.combat.Guns;
import pl.mzebrows.pwt.sim.system.combat.LimpetSystem;
import pl.mzebrows.pwt.sim.system.combat.OrbSystem;
import pl.mzebrows.pwt.sim.system.combat.PickupSystem;
import pl.mzebrows.pwt.sim.system.combat.ProjectileBoundsSystem;
import pl.mzebrows.pwt.sim.system.combat.ShockSystem;
import pl.mzebrows.pwt.sim.system.combat.Throws;
import pl.mzebrows.pwt.sim.system.commander.ActionSystem;
import pl.mzebrows.pwt.sim.system.commander.AidSystem;
import pl.mzebrows.pwt.sim.system.commander.CommanderControlSystem;
import pl.mzebrows.pwt.sim.system.commander.CrateSystem;
import pl.mzebrows.pwt.sim.system.commander.Dashes;
import pl.mzebrows.pwt.sim.system.commander.DragSystem;
import pl.mzebrows.pwt.sim.system.commander.MeleeSystem;
import pl.mzebrows.pwt.sim.system.commander.SentrySystem;
import pl.mzebrows.pwt.sim.system.commander.StrikeSystem;
import pl.mzebrows.pwt.sim.system.commander.Surges;
import pl.mzebrows.pwt.sim.system.commander.TurretSystem;
import pl.mzebrows.pwt.sim.system.creature.BarrageSystem;
import pl.mzebrows.pwt.sim.system.creature.EnemyLeapSystem;
import pl.mzebrows.pwt.sim.system.creature.EnemyRangedSystem;
import pl.mzebrows.pwt.sim.system.creature.EvolutionSystem;
import pl.mzebrows.pwt.sim.system.creature.GripSystem;
import pl.mzebrows.pwt.sim.system.creature.PerceptionSystem;
import pl.mzebrows.pwt.sim.system.creature.SlingSystem;
import pl.mzebrows.pwt.sim.system.death.BlastSystem;
import pl.mzebrows.pwt.sim.system.death.BloatSystem;
import pl.mzebrows.pwt.sim.system.death.CasualtySystem;
import pl.mzebrows.pwt.sim.system.death.DyingSystem;
import pl.mzebrows.pwt.sim.system.death.GeyserSystem;
import pl.mzebrows.pwt.sim.system.death.MineSystem;
import pl.mzebrows.pwt.sim.system.death.ReaperSystem;
import pl.mzebrows.pwt.sim.system.death.RespawnSystem;
import pl.mzebrows.pwt.sim.system.death.SlickSystem;
import pl.mzebrows.pwt.sim.system.level.ControlPointSystem;
import pl.mzebrows.pwt.sim.system.level.DoorSystem;
import pl.mzebrows.pwt.sim.system.level.EmplacementSystem;
import pl.mzebrows.pwt.sim.system.level.LairSystem;
import pl.mzebrows.pwt.sim.system.level.NestSystem;
import pl.mzebrows.pwt.sim.system.level.ObjectiveSystem;
import pl.mzebrows.pwt.sim.system.level.ReinforcementSystem;
import pl.mzebrows.pwt.sim.system.level.WaveSystem;
import pl.mzebrows.pwt.sim.system.level.WorkedSiteSystem;
import pl.mzebrows.pwt.sim.system.motion.AvoidanceSystem;
import pl.mzebrows.pwt.sim.system.motion.BurrowSystem;
import pl.mzebrows.pwt.sim.system.motion.DodgeSystem;
import pl.mzebrows.pwt.sim.system.motion.DriveSystem;
import pl.mzebrows.pwt.sim.system.motion.FacingSystem;
import pl.mzebrows.pwt.sim.system.motion.HopSystem;
import pl.mzebrows.pwt.sim.system.motion.MovementSystem;
import pl.mzebrows.pwt.sim.system.motion.NavigationSystem;
import pl.mzebrows.pwt.sim.system.motion.PositionHistorySystem;
import pl.mzebrows.pwt.sim.system.motion.SlitherSystem;
import pl.mzebrows.pwt.sim.system.motion.StunSystem;
import pl.mzebrows.pwt.sim.system.motion.TrooperMoveSystem;
import pl.mzebrows.pwt.sim.system.motion.WanderSystem;
import pl.mzebrows.pwt.sim.system.motion.WeaveSystem;
import pl.mzebrows.pwt.sim.system.squad.SquadOrderSystem;
import pl.mzebrows.pwt.sim.system.squad.TrooperCombatSystem;
import pl.mzebrows.pwt.sim.system.squad.TrooperMindSystem;
import pl.mzebrows.pwt.sim.system.upgrade.Modifiers;
import pl.mzebrows.pwt.sim.system.upgrade.Picks;
import pl.mzebrows.pwt.sim.system.upgrade.UpgradeSystem;
import pl.mzebrows.pwt.sim.system.upgrade.UpgradeView;

/**
 * The whole game world and everything that happens in it.
 *
 * <p>Advances only through {@link #step(CommanderInput)}, always by exactly {@link
 * SimConfig#tickSeconds()}. Given the same config and the same sequence of calls it produces
 * byte-identical state on every run, which is what deterministic replay and any future lockstep
 * networking depend on.
 *
 * <p><strong>System order is behaviour.</strong> The order and the constraints that carry meaning are
 * {@code docs/simulation-order.md}; {@code SystemOrderTest} holds both to the constructor below.
 */
public final class Simulation {

    private static final ComponentMapper<Level> LEVEL = ComponentMapper.getFor(Level.class);
    private static final ComponentMapper<Waves> WAVES = ComponentMapper.getFor(Waves.class);
    private static final ComponentMapper<Lair> LAIR = ComponentMapper.getFor(Lair.class);
    private static final ComponentMapper<Intent> INTENT = ComponentMapper.getFor(Intent.class);
    private static final ComponentMapper<Invulnerable> INVULNERABLE = ComponentMapper.getFor(Invulnerable.class);
    private static final ComponentMapper<Thrower> THROWER = ComponentMapper.getFor(Thrower.class);
    private static final ComponentMapper<Dash> DASH = ComponentMapper.getFor(Dash.class);
    private static final ComponentMapper<Position> POSITION = ComponentMapper.getFor(Position.class);
    private static final ComponentMapper<Commander> COMMANDER = ComponentMapper.getFor(Commander.class);
    private static final ComponentMapper<Presence> PRESENCE = ComponentMapper.getFor(Presence.class);
    private static final ComponentMapper<Returns> RETURNS = ComponentMapper.getFor(Returns.class);

    private final SimConfig config;
    private final TileMap map;

    /** Whether a tile is solid now - the map and every shut door (ADR 0022) - derived before every tick. */
    private final Solid solid;

    private final Streams streams;
    private final PooledEngine engine;
    private final Spawner spawner;
    private final ImmutableArray<Entity> commanders;
    private final ImmutableArray<Entity> levels;
    private final ImmutableArray<Entity> doors;

    /** The men the field's most is held against, troopers and commanders (G0055); read only for {@link #menOnField}. */
    private final ImmutableArray<Entity> men;

    private final SpawnOrder spawnOrder;

    /** Where a tick's picks enter the upgrade package. */
    private final Picks picks;

    /** What the interface may read of the upgrades. */
    private final UpgradeView upgradeView;

    /** What the upgrades held have made of the numbers; read here only for {@link #squadMost}. */
    private final Modifiers modifiers;

    /** The one hand every thrower goes through, kept so the interface reads his grenades through it too. */
    private final Throws throwing;

    /** How many dashes a commander holds and gets back (G0107), kept so the interface reads them through it too. */
    private final Dashes dashes;

    /**
     * Reused by {@link #step(CommanderInput)}, so driving one player costs no allocation per tick.
     * Never handed out; the multi-player path takes the caller's own holder instead.
     */
    private final PlayerInputs solo;

    /**
     * A world on plain open ground the size the config asks for. What tests and any caller that does
     * not care about terrain want; a scenario hands in a real map instead.
     */
    public Simulation(SimConfig config) {
        this(config, plainGround(config));
    }

    /**
     * Open ground for a game of this many slots. The capacity is what every per-player table in here is
     * sized from; the tests build one larger than {@link Players#MAX} to prove nothing is sized by a
     * literal (G0038).
     */
    public Simulation(SimConfig config, int capacity) {
        this(config, plainGround(config), capacity);
    }

    /**
     * A world laid out on a given map. The map's extent is the arena, so nothing in here needs to be
     * told separately how big the level is.
     */
    public Simulation(SimConfig config, TileMap map) {
        this(config, map, Players.MAX);
    }

    /** A world on a given map, for a game of this many slots. */
    public Simulation(SimConfig config, TileMap map, int capacity) {
        this.solo = new PlayerInputs(capacity);
        this.config = config;
        this.map = map;
        this.solid = new Solid(map);
        this.streams = new Streams(config.seed());
        this.engine = new PooledEngine();
        this.spawner = new Spawner(engine, config);
        this.modifiers = new Modifiers(engine, config);
        this.picks = new Picks(engine);
        this.upgradeView = new UpgradeView(engine, config);
        this.commanders = engine.getEntitiesFor(
                Family.all(Commander.class, Intent.class, Position.class).get());
        this.levels = engine.getEntitiesFor(Family.all(Level.class).get());
        this.doors = engine.getEntitiesFor(Family.all(Door.class).get());
        this.men = engine.getEntitiesFor(Life.onTheField());

        // How loosely a gun throws, for every shooter; not how badly a creature aims (SPIT).
        Rng scatter = streams.of(RngStream.SCATTER);
        // The one trigger and the one hand: every shooter and every thrower goes through these.
        Guns guns = new Guns(spawner, modifiers, scatter, config.muzzleGap(), config.weapons());
        this.throwing = new Throws(
                spawner, modifiers, solid, config.muzzleGap(), config.sentry().radius());
        this.dashes = new Dashes(modifiers, config.commander().dash(), config.tickSeconds());

        engine.addSystem(new PositionHistorySystem());
        engine.addSystem(new CooldownSystem());
        engine.addSystem(new DragSystem());
        // Launches a dash too (G0107): the one system that owns his velocity, after CooldownSystem has counted the
        // burst down and DragSystem has published the load's bearing.
        engine.addSystem(new CommanderControlSystem(
                config, map, guns, spawner, dashes, new Surges(config, solid, modifiers, spawner), capacity));
        engine.addSystem(new MeleeSystem(spawner, modifiers));
        // After the commander's hands, before anything looks around.
        engine.addSystem(new TurretSystem(solid, guns));
        engine.addSystem(new PerceptionSystem(config, solid, modifiers));
        engine.addSystem(new NavigationSystem(config, solid));
        // After the course it bends, before avoidance.
        engine.addSystem(new WeaveSystem());
        // After every course a creature sets itself (7-9) and before avoidance bends it: a creature with
        // a man in its jaws is carrying him off, not hunting. Before the squad block, which leaves a
        // man in its jaws alone, so this is the only thing that moves him (G0045).
        engine.addSystem(new GripSystem(spawner));
        // One stream for the squad's mind, legs and aim: one concern (G0086).
        Rng squad = streams.of(RngStream.TROOPER);
        // Everything the AI leaves to the dice (AiChance), apart from where the squad roams.
        Odds odds = new Odds(modifiers, config.chances(), streams.of(RngStream.NERVE));
        engine.addSystem(new SquadOrderSystem(config, capacity));
        engine.addSystem(new TrooperMindSystem(config, solid, squad, odds));
        engine.addSystem(new TrooperMoveSystem(config, solid, squad));
        engine.addSystem(new TrooperCombatSystem(config, solid, guns, throwing, odds, squad));
        engine.addSystem(new WanderSystem(streams.of(RngStream.WANDER), map, config.tickSeconds(), modifiers));
        engine.addSystem(new AvoidanceSystem(config, solid));
        engine.addSystem(new EnemyRangedSystem(solid, guns, streams.of(RngStream.SPIT)));
        // After everything that chooses a course; before the dodge, which overwrites it.
        engine.addSystem(new HopSystem());
        engine.addSystem(new DodgeSystem());
        // Last of what steers, so a slithering strain's course is its own whatever else asked (G0095).
        engine.addSystem(new SlitherSystem(streams.of(RngStream.SLITHER), solid, config.tickSeconds()));
        // Beside it, last of what steers too: a burrowing strain's course is its own as well (G0096).
        engine.addSystem(new BurrowSystem(streams.of(RngStream.BURROW), solid, config.tickSeconds()));
        engine.addSystem(new DriveSystem(map, config.ground(), modifiers));
        engine.addSystem(
                new EnemyLeapSystem(streams.of(RngStream.LEAP), config.tickSeconds(), solid, config.door(), modifiers));
        engine.addSystem(new StunSystem());
        engine.addSystem(new MovementSystem());
        engine.addSystem(new StrikeSystem(spawner));
        engine.addSystem(new CollisionSystem(config, solid, spawner, odds));
        engine.addSystem(new GrenadeSystem(solid, spawner, throwing));
        // Straight after the grenade, for the grenade's reason - a limpet's contact is the solver's, answered with
        // nothing moved in between - and inside the death window, so one that dies here goes off this tick (G0100).
        engine.addSystem(new LimpetSystem(solid, spawner));
        // Straight after the limpet: this tick's contacts have spent an orb's power and stopped the orbs that touched
        // something, and one spent here goes off this tick, inside the death window (G0128).
        engine.addSystem(new OrbSystem(config, map, spawner));
        engine.addSystem(new PickupSystem(config, spawner, modifiers));
        engine.addSystem(new EvolutionSystem(config, spawner));
        engine.addSystem(new DamageSystem(config, spawner, modifiers));
        // Straight after the hits it reads: a body a bolt built on this tick does not drain this tick (G0059).
        engine.addSystem(new ShockSystem(config));
        engine.addSystem(new ActionSystem(config, modifiers, map.tileSize(), capacity));
        // Straight after the key that opens a crate, so a crate opened this tick is dealt and shown this
        // tick; after damage, so a man hurt this tick has his crate shut on it (G0056).
        engine.addSystem(new CrateSystem(config, spawner, modifiers, streams.of(RngStream.ARMOURY)));
        engine.addSystem(new AidSystem(config, modifiers));
        // After the hands that work a door this tick and the damage that breaks it, so a door opened or broken
        // this tick is open ground from here on (G0069, ADR 0022).
        engine.addSystem(new DoorSystem(solid, spawner));
        // Straight after the door, worked on its rules (G0111): after the hands put to it this tick and the damage that
        // wounds whoever was at it; before the objectives and the draft, so a site taken this tick counts this tick.
        engine.addSystem(new WorkedSiteSystem(config, map, spawner, streams.of(RngStream.CACHE), capacity));
        engine.addSystem(new CasualtySystem(config, spawner, modifiers));
        engine.addSystem(new DyingSystem(spawner));
        // Where a man from the reserve is put down, whether he is a returning commander or a muster's
        // trooper: one concern (G0055), so one stream for both systems.
        Rng reinforcement = streams.of(RngStream.REINFORCEMENT);
        engine.addSystem(new RespawnSystem(config, map, spawner, reinforcement));
        // Inside the death window (G0129): after the damage that destroys a sentry, before the blast its going off
        // leaves
        // and before the ledger moves, since it fires through Guns.
        engine.addSystem(
                new SentrySystem(config, map, solid, spawner, guns, new Surges(config, solid, modifiers, spawner)));
        // Before the death reactions: a shot that misses ends by dying too (G0018), and must leave
        // its blast or spatter.
        engine.addSystem(new ProjectileBoundsSystem(solid, spawner));
        // Beside the mine, for the same reasons; a full body explodes by dying (G0018).
        engine.addSystem(new BloatSystem(config, spawner));
        // Inside the death window and before the slicks, so an eruption's fire is laid this tick by its carrier dying
        // (G0018, G0089); before the mine, which must stay immediately before the blast.
        engine.addSystem(new GeyserSystem(config, spawner));
        // After the solver settles positions, and immediately before the blast, so a fuse that runs
        // out reaches this tick's death reactions (G0018).
        engine.addSystem(new MineSystem(spawner));
        engine.addSystem(new BlastSystem(solid, spawner));
        // Beside the blast: in the window between marked dead and reaped (G0018).
        engine.addSystem(new SlickSystem(map, spawner, streams.of(RngStream.SLICK), modifiers));
        // Level systems from here, after the solver and the death chain.
        engine.addSystem(new ReinforcementSystem(config, map, spawner, modifiers, reinforcement));
        // Before the objectives.
        engine.addSystem(new WaveSystem(config, map, spawner, streams.of(RngStream.WAVE)));
        // After the death chain, before the reaper and the objectives.
        engine.addSystem(new NestSystem(config, map, spawner, streams.of(RngStream.NEST), modifiers));
        // Beside the waves and the nests, for their reason: what rises this tick counts this tick (G0048).
        engine.addSystem(new LairSystem(config, map, spawner));
        // After everything that could have put a boss down or killed one, reading this tick's perception.
        engine.addSystem(new BarrageSystem(spawner, guns));
        // Beside the barrage, for its reasons; after the death chain and before the reaper and the objectives, for
        // the nests': riders spilled this tick are on the field, and count, this tick (G0074).
        engine.addSystem(new SlingSystem(config, map, spawner, streams.of(RngStream.SLING)));
        // Beside the barrage and the sling, for their reasons (G0113): a cycle on its own clock, no desired velocity
        // owed,
        // a shot fired here first moving on the next tick; woken by where the men ended up once the solver and the
        // death
        // chain have run; before the ledger changes, since its gun reads it.
        engine.addSystem(new EmplacementSystem(config, map, guns));
        engine.addSystem(new ControlPointSystem(config, map, spawner, streams.of(RngStream.CACHE), capacity));
        // After every source of a draft (G0118) - the sites taken at 38 and 55, and where the solver left each
        // commander - so what was earned this tick is dealt this tick; and after every reader of Modifiers, so the
        // ledger changes once, at the end, for every reader alike.
        engine.addSystem(new UpgradeSystem(
                config, streams.of(RngStream.DRAFT), streams.of(RngStream.ADAPTATION), map, capacity));
        engine.addSystem(new ObjectiveSystem());
        engine.addSystem(new FacingSystem());
        engine.addSystem(new AppearanceSystem(config));
        engine.addSystem(new ReaperSystem());
        spawnOrder = new SpawnOrder(engine);

        spawner.spawnLevel();
    }

    private static TileMap plainGround(SimConfig config) {
        SimConfig.MapConfig shape = config.map();
        return Maps.uniform(shape.cols(), shape.rows(), shape.tileSize(), Terrain.PLAIN);
    }

    /** Advances the world by one fixed step with nothing driving the commander. */
    public void step() {
        step(CommanderInput.IDLE);
    }

    /**
     * Advances the world by one fixed step with only the first player driving. Every other slot is
     * idle, which is what a single-player game and almost every test wants.
     */
    public void step(CommanderInput input) {
        step(solo.clear().set(0, input));
    }

    /**
     * Advances the world by exactly one fixed step. Each slot's input is copied into that
     * commander's intent before any system runs, so systems read a component and never the input
     * object itself.
     *
     * <p><strong>This is the one place a relative aim becomes a place on the field.</strong>
     */
    public void step(PlayerInputs inputs) {
        spawnOrder.keep();
        // Joins first, so a player who takes his slot on this tick is driven by this tick's input - and
        // seated at his machine whether or not the slot already has a commander, since a slot re-seated
        // from another machine keeps its man (G0056).
        Presence presence = PRESENCE.get(levels.first());
        for (int slot = 0; slot < inputs.capacity(); slot++) {
            if (!inputs.joins(slot)) {
                continue;
            }
            presence.seat(slot, inputs.machineOf(slot));
            if (Players.inSlot(commanders, slot) == null) {
                joinCommander(slot);
            }
        }
        // Then presence, before anything reads it (G0052), and the tick's picks, applied at its end (G0049).
        for (int slot = 0; slot < inputs.capacity(); slot++) {
            if (inputs.goesAway(slot)) {
                presence.leave(slot);
            }
            if (inputs.comesBack(slot)) {
                presence.comeBack(slot);
            }
        }
        picks.submit(inputs);
        // Every slot's, whether or not he has a man on the field: a return point is chosen down and gone (G0131).
        Returns returns = RETURNS.get(levels.first());
        float lean = config.commander().returnStep();
        for (int slot = 0; slot < inputs.capacity(); slot++) {
            CommanderInput input = inputs.get(slot);
            int side = input.moveX() >= lean ? 1 : input.moveX() <= -lean ? -1 : 0;
            returns.press(slot, side, input.redeploying());
        }
        Level level = level();
        if (inputs.switchesInvulnerability()) {
            level.commandersInvulnerable = inputs.invulnerable();
        }
        for (int i = 0; i < commanders.size(); i++) {
            Entity commander = commanders.get(i);
            CommanderInput input = inputs.get(COMMANDER.get(commander).slot);
            Position at = POSITION.get(commander);
            float aimX = input.aimRelative() ? at.x + input.aimX() : input.aimX();
            float aimY = input.aimRelative() ? at.y + input.aimY() : input.aimY();
            INTENT.get(commander)
                    .set(
                            input.moveX(),
                            input.moveY(),
                            aimX,
                            aimY,
                            input.firing(),
                            input.striking(),
                            input.throwing(),
                            input.acting(),
                            input.dragging(),
                            input.dashing(),
                            inputs.orderOf(COMMANDER.get(commander).slot))
                    .crate(
                            inputs.crateTakeOf(COMMANDER.get(commander).slot),
                            inputs.closesCrate(COMMANDER.get(commander).slot));
            if (INVULNERABLE.has(commander)) {
                INVULNERABLE.get(commander).permanent = level.commandersInvulnerable;
            }
        }
        // Derived, never carried: a world restored from a snapshot answers as the one it was taken from (ADR 0022).
        solid.derive(doors);
        engine.update(config.tickSeconds());
        level.tick++;
    }

    /** Each slot's choice of return point (G0131), for the interface to frame and mark - never to write. */
    public Returns returns() {
        return RETURNS.get(levels.first());
    }

    /** The drafts waiting and what is held, read-only, for the interface (ADR 0017). */
    public UpgradeView upgradeView() {
        return upgradeView;
    }

    /** Spawns the first player's commander, which is the only one a single-player level has. */
    public Entity spawnCommander(float x, float y) {
        return spawnCommander(x, y, 0);
    }

    /**
     * Spawns a commander for one player.
     *
     * <p>Nothing checks whether the slot is taken: that is the client's question.
     */
    public Entity spawnCommander(float x, float y, int slot) {
        return spawner.spawnCommander(x, y, slot);
    }

    /**
     * Puts a player who has just taken a slot onto the field, wherever the fight currently is. Called
     * from {@link #step(PlayerInputs)} on the tick his join event arrives, and from nowhere else.
     *
     * <p><strong>Joining is plugging a pad in</strong>, at any point in a level. He arrives <em>on</em>
     * whoever is still standing, as a respawn does - reachable ground inside the leash - and the solver
     * untangles the overlap. With nobody standing, the middle of the spawn area.
     */
    private Entity joinCommander(int slot) {
        Entity standing = Players.standing(commanders);
        if (standing != null) {
            Position at = POSITION.get(standing);
            return spawnCommander(at.x, at.y, slot);
        }
        TileRect area = config.spawn().on(map);
        return spawnCommander(area.centreX(map), area.centreY(map), slot);
    }

    /**
     * The level entity's state, for a scenario naming what it wants done (G0007).
     *
     * <p>Always exactly one, spawned in the constructor.
     */
    public Level level() {
        return LEVEL.get(levels.first());
    }

    /** The most men the field holds right now, troopers and commanders, upgrades included (G0055) - for the interface. */
    public int squadMost() {
        return ReinforcementSystem.squadMost(config, modifiers);
    }

    /** The men on the field that most is held against, every commander on it included (G0055) - for the interface. */
    public int menOnField() {
        return men.size();
    }

    /** How many wounds this man carries on his feet right now, upgrades included (G0053) - for the interface. */
    public int maxWounds(Entity man) {
        return DamageSystem.carries(modifiers, man);
    }

    /** How many grenades this commander has left (G0077) - for the interface; zero for anything that throws none. */
    public int grenades(Entity man) {
        Thrower thrower = THROWER.get(man);
        return thrower == null ? 0 : throwing.left(man, thrower);
    }

    /** How many grenades this commander carries at most, upgrades included (G0077) - for the interface. */
    public int grenadeMost(Entity man) {
        Thrower thrower = THROWER.get(man);
        return thrower == null ? 0 : throwing.most(man, thrower);
    }

    /** Whether this commander's grenade key sets a sentry down rather than throwing (G0129) - for the interface. */
    public boolean setsSentries(Entity man) {
        return THROWER.has(man) && throwing.setsSentries(man);
    }

    /** How many dashes this commander has left (G0107) - for the interface; zero for anything that does not dash. */
    public int dashes(Entity man) {
        Dash dash = DASH.get(man);
        return dash == null ? 0 : dashes.left(man, dash);
    }

    /** How many dashes this commander holds at most, upgrades included (G0107) - for the interface. */
    public int dashMost(Entity man) {
        return DASH.has(man) ? dashes.most(man) : 0;
    }

    /**
     * What the level still has to throw at you, for a scenario describing its waves (G0007).
     *
     * <p>Always exactly one, as {@link #level()}.
     */
    public Waves waves() {
        return WAVES.get(levels.first());
    }

    /**
     * What the level keeps off the field until every player is standing in one place, for a scenario
     * describing its boss (G0048).
     *
     * <p>Always exactly one, as {@link #level()}.
     */
    public Lair lair() {
        return LAIR.get(levels.first());
    }

    /** Spawns the post: ground the level says you must hold, and the other side comes for. */
    public Entity spawnPost(float x, float y) {
        return spawner.spawnPost(x, y);
    }

    /** Spawns a post that watches only the ground around it. Zero watches the whole level. */
    public Entity spawnPost(float x, float y, float watchRadius) {
        return spawner.spawnPost(x, y, watchRadius);
    }

    /** Spawns a shut door in a doorway of this map (G0069). */
    public Entity spawnDoor(TileRect doorway) {
        return spawner.spawnDoor(doorway, map.tileSize());
    }

    /** Spawns ice across a chokepoint of this map (G0115, ADR 0025): a door nobody opens, chipped by the squad's shots. */
    public Entity spawnIce(TileRect run) {
        return spawner.spawnIce(run, map.tileSize());
    }

    /** Spawns an emplacement of this kind firing this cycle (G0113): a spire. */
    public Entity spawnEmplacement(EmplacementKind kind, float x, float y, Cycle cycle) {
        return spawner.spawnEmplacement(kind, x, y, cycle);
    }

    /** Spawns a site of this kind taken by work held at it (G0111): a mainframe. */
    public Entity spawnWorkedSite(WorkedSiteKind kind, float x, float y) {
        return spawner.spawnWorkedSite(kind, x, y);
    }

    /** Spawns ground a squad takes by standing on it. Spawn these before whatever stands on them. */
    public Entity spawnControlPoint(float x, float y) {
        return spawner.spawnControlPoint(x, y);
    }

    /**
     * Spawns a nest: a hole in the ground that keeps sending more of one strain out of it. Spawn
     * these before whatever stands on them - a nest is ground rather than a thing on the ground.
     */
    public Entity spawnNest(UnitKind kind, float x, float y) {
        return spawner.spawnNest(kind, x, y);
    }

    /** Spawns a sentry (G0129) set down by the commander in this slot: a standing gun nobody crews. */
    public Entity spawnSentry(float x, float y, int slot) {
        return spawner.spawnSentry(x, y, slot);
    }

    /** Spawns a turret: a gun on a mount that the commander or a trooper can get on. */
    public Entity spawnTurret(float x, float y) {
        return spawner.spawnTurret(x, y);
    }

    /** Spawns one member of the squad, on the commander's side. */
    public Entity spawnTrooper(float x, float y) {
        return spawner.spawnTrooper(x, y);
    }

    /** Spawns a chasing unit of the given strain. */
    public Entity spawnUnit(UnitKind kind, float x, float y) {
        return spawner.spawnUnit(kind, x, y);
    }

    /** Spawns a grunt: the basic unit that chases the commander. */
    public Entity spawnEnemy(float x, float y) {
        return spawner.spawnUnit(UnitKind.GRUNT, x, y);
    }

    /** Spawns a brute: heavy, and it survives a hand strike. */
    public Entity spawnBrute(float x, float y) {
        return spawner.spawnUnit(UnitKind.BRUTE, x, y);
    }

    /** Spawns a rabbit: alien food that wanders the field and steps aside from a shot. */
    public Entity spawnRabbit(float x, float y) {
        return spawner.spawnRabbit(x, y);
    }

    /** Spawns an explosive barrel: gunfire or something hungry sets it off. */
    public Entity spawnBarrel(float x, float y) {
        return spawner.spawnBarrel(x, y);
    }

    /** Spawns a mine: it starts ticking when something on the other side walks into it. */
    public Entity spawnMine(float x, float y) {
        return spawner.spawnMine(x, y);
    }

    /** Spawns a geyser this wide: walkable ground that fills and erupts in fire on its own cycle (G0089). */
    public Entity spawnGeyser(float x, float y, float radius) {
        return spawner.spawnGeyser(x, y, radius);
    }

    /** Spawns something lying on the field for the first thing that touches it. */
    public Entity spawnPickup(PickupKind kind, float x, float y) {
        return spawner.spawnPickup(kind, x, y);
    }

    /**
     * Lays one circle of ruined ground as {@code slick} declares it, on {@code side}, for a scenario that wants ground
     * laid by hand rather than spat - a dash yard's glue (G0107).
     */
    public Entity spawnSlick(float x, float y, SlickDef slick, Side side) {
        return spawner.spawnSlick(
                x,
                y,
                slick.radius(),
                slick.seconds(),
                slick.growFraction(),
                slick.fadeFraction(),
                slick.damage(),
                slick.victimInvulnerableSeconds(),
                slick.look(),
                slick.knockbackSpeed(),
                slick.harm(),
                slick.slowFactor(),
                slick.slowSeconds(),
                slick.heeded(),
                0L,
                side);
    }

    /** Spawns a boulder: a static circle that blocks units and projectiles. */
    public Entity spawnObstacle(float x, float y) {
        return spawner.spawnObstacle(x, y);
    }

    /** Spawns a static circle of this radius that blocks units and projectiles, drawn as {@code look} (G0072). */
    public Entity spawnObstacle(float x, float y, float radius, Look look) {
        return spawner.spawnObstacle(x, y, radius, look);
    }

    /** Spawns a grenade travelling along the given unit direction, for the harness and for tests. */
    public Entity spawnGrenade(float x, float y, float directionX, float directionY) {
        return spawner.spawnGrenade(x, y, directionX, directionY);
    }

    /**
     * Spawns a blast: a circle of ground lethal for a moment, on nobody's side.
     *
     * <p>For the harness and tests; in play a blast is a death reaction.
     */
    public Entity spawnBlast(float x, float y, float radius) {
        return spawner.spawnBlast(x, y, radius);
    }

    /** Spawns a projectile on the player's side, travelling along the given unit direction. */
    public Entity spawnProjectile(float x, float y, float directionX, float directionY) {
        return spawnProjectile(x, y, directionX, directionY, Side.PLAYER);
    }

    /** Spawns a projectile on a given side, so a test can fire something that is not the player's. */
    public Entity spawnProjectile(float x, float y, float directionX, float directionY, Side side) {
        return spawnProjectile(x, y, directionX, directionY, WeaponKind.SIDEARM, side);
    }

    /**
     * Spawns a shot from any gun in the table, for a harness or a test that wants one in the world
     * without a shooter behind it.
     */
    public Entity spawnProjectile(float x, float y, float directionX, float directionY, WeaponKind gun, Side side) {
        // Through the one spawn path a shooter's shot takes; the gun is nobody's, so it is a fresh one.
        Weapon weapon = new Weapon().set(gun, config.weapon(gun), config.tickSeconds());
        return spawner.spawnProjectile(x, y, directionX, directionY, weapon, weapon.damage, side, Tally.NOBODY);
    }

    /** Whether god mode is currently on, for the harness overlay. */
    public boolean commanderInvulnerable() {
        return level().commandersInvulnerable;
    }

    /**
     * The assembler, for tests that need to build or rebuild an entity directly. Package-private:
     * systems are handed this in their constructor and nothing outside the simulation needs it.
     */
    Spawner spawner() {
        return spawner;
    }

    /** The entity engine; the client module reads it to draw the world. */
    public PooledEngine engine() {
        return engine;
    }

    /** Number of fixed steps executed so far. */
    public long tick() {
        return level().tick;
    }

    public Rng rng() {
        return streams.root();
    }

    /**
     * The one stream for a concern, for a scenario placing something that concern owns while it
     * populates the world - where a level's crates go is drawn from the same stream as where its
     * reinforcements land, because both are where a reinforcement lands.
     */
    public Rng stream(RngStream concern) {
        return streams.of(concern);
    }

    /** Every stream, for the snapshot to write and restore (ADR 0014). */
    Streams streams() {
        return streams;
    }

    public SimConfig config() {
        return config;
    }

    /** How many slots this world was built for - what a {@link PlayerInputs} handed to it must hold. */
    public int capacity() {
        return solo.capacity();
    }

    /**
     * The ground this world is played on. Read freely - it is world state of the same kind as the
     * config, immutable for the life of the level, and the client reads it to draw the terrain.
     */
    public TileMap map() {
        return map;
    }

    /**
     * Whether a tile is solid now: the map, and the doorway of every shut door (ADR 0022). As of the start of
     * the last tick, and as any door that opened or broke during it has left it.
     */
    public Solid solid() {
        return solid;
    }
}
