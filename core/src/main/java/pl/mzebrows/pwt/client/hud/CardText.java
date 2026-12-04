package pl.mzebrows.pwt.client.hud;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import pl.mzebrows.pwt.sim.system.upgrade.Effect;
import pl.mzebrows.pwt.sim.system.upgrade.Target;
import pl.mzebrows.pwt.sim.system.upgrade.UpgradeKind;
import pl.mzebrows.pwt.sim.system.upgrade.UpgradeView;
import pl.mzebrows.pwt.ui.hud.RankText;

/**
 * An upgrade's words: its name ({@code ui.upgrade.<KIND>}), and each effect's line generated from its
 * definition ({@code ui.effect.<form>.<stat>}, {@code ui.effect.chance.<chance>}, {@code
 * ui.effect.deal.<cache>}), so tuning a number
 * cannot leave a card lying (pillar 5). Built when a draft changes, never per frame.
 *
 * <p>Every effect template may use {@code {0}} its signed number, {@code {1}} who it reaches ({@code
 * ui.target.<TARGET>}, a prefix, empty for everyone) and {@code {2}} a gun's name, or for an
 * adaptation narrowed to one strain the strain's ({@code ui.strain.<KIND>}).
 *
 * <p>A run of gun effects alike but for the gun - one stat, one reach, one number - is one line naming every gun
 * ({@code ui.effect.guns.<stat>}, the names joined by {@code /}): Firepower's three heavy guns (G0127) on one
 * line of the two a card shows. A run of gun effects on one gun, alike in reach, names the gun once and then each
 * effect's short form ({@code ui.effect.short.<stat>}), packed into lines the card's width: Burst Fire's five numbers
 * on the sidearm on the two lines a card shows.
 */
final class CardText {

    /** Effect lines a card shows at most. */
    static final int EFFECT_LINES = 2;

    private final UiStrings strings;
    private final Map<UpgradeKind, String> names = new EnumMap<>(UpgradeKind.class);
    private final Map<Target, String> targets = new EnumMap<>(Target.class);

    CardText(UiStrings strings) {
        this.strings = strings;
        for (UpgradeKind kind : UpgradeKind.values()) {
            names.put(kind, strings.get("ui.upgrade." + kind.name()));
        }
        for (Target target : Target.values()) {
            targets.put(target, strings.get("ui.target." + target.name()).replace('_', ' '));
        }
    }

    /** Its name alone. */
    String name(UpgradeKind kind) {
        return names.getOrDefault(kind, kind.name());
    }

    /** Its name with a rank: {@code LARGER ARMY II}. */
    String title(UpgradeKind kind, int rank) {
        return name(kind) + " " + RankText.roman(rank);
    }

    /** The line for this kind's effects at this place, on a card {@code columns} wide, or empty past its last. */
    String effect(UpgradeView view, UpgradeKind kind, int index, int columns) {
        List<String> lines = lines(view.effects(kind), columns);
        return index < lines.size() ? lines.get(index) : "";
    }

    /** The same, on a card as wide as it needs. */
    List<String> lines(List<Effect> effects) {
        return lines(effects, Integer.MAX_VALUE);
    }

    /**
     * Every line these effects make on a card {@code columns} wide: one an effect, a run of gun effects alike but for
     * the gun one line, and a run on one gun as few lines as its short forms pack into.
     */
    List<String> lines(List<Effect> effects, int columns) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < effects.size(); i++) {
            if (!(effects.get(i) instanceof Effect.Gun first)) {
                lines.add(effect(effects.get(i)));
                continue;
            }
            StringBuilder guns =
                    new StringBuilder(strings.get("ui.weapon." + first.gun().name()));
            int last = i;
            while (last + 1 < effects.size()
                    && effects.get(last + 1) instanceof Effect.Gun next
                    && next.stat() == first.stat()
                    && next.target() == first.target()
                    && next.amount() == first.amount()) {
                last++;
                guns.append('/').append(strings.get("ui.weapon." + next.gun().name()));
            }
            if (last > i) {
                lines.add(strings.format(
                        "ui.effect.guns." + first.stat().name(),
                        signed(first.amount()),
                        who(first.target()),
                        guns.toString()));
                i = last;
                continue;
            }
            int end = i;
            while (end + 1 < effects.size()
                    && effects.get(end + 1) instanceof Effect.Gun next
                    && next.gun() == first.gun()
                    && next.target() == first.target()) {
                end++;
            }
            if (end == i) {
                lines.add(effect(first));
                continue;
            }
            pack(lines, effects, i, end, columns);
            i = end;
        }
        return lines;
    }

    /** A run of gun effects on one gun: the gun named once, then each effect's short form, a new line where one is full. */
    private void pack(List<String> lines, List<Effect> effects, int from, int to, int columns) {
        Effect.Gun first = (Effect.Gun) effects.get(from);
        StringBuilder line = new StringBuilder(who(first.target()))
                .append(strings.get("ui.weapon." + first.gun().name()));
        for (int i = from; i <= to; i++) {
            Effect.Gun gun = (Effect.Gun) effects.get(i);
            String part = strings.format("ui.effect.short." + gun.stat().name(), signed(gun.amount()), "", "");
            if (line.length() + 1 + part.length() > columns) {
                lines.add(line.toString());
                line = new StringBuilder(part);
            } else {
                line.append(' ').append(part);
            }
        }
        lines.add(line.toString());
    }

    String effect(Effect effect) {
        return switch (effect) {
            case Effect.Scale scale ->
                strings.format(
                        "ui.effect.scale." + scale.stat().name(), signed(scale.percent()), who(scale.target()), "");
            case Effect.Count count ->
                strings.format(
                        "ui.effect.count." + count.stat().name(), signed(count.amount()), who(count.target()), "");
            case Effect.Chance chance ->
                strings.format(
                        "ui.effect.chance." + chance.kind().name(),
                        signed(chance.perSecond()),
                        who(chance.target()),
                        "");
            case Effect.Gun gun ->
                strings.format(
                        "ui.effect.gun." + gun.stat().name(),
                        signed(gun.amount()),
                        who(gun.target()),
                        strings.get("ui.weapon." + gun.gun().name()));
            case Effect.Deal deal ->
                strings.format("ui.effect.deal." + deal.card().name(), signed(deal.amount()), "", "");
            case Effect.Stock stock ->
                strings.format("ui.effect.stock." + stock.card().name(), signed(stock.amount()), "", "");
            case Effect.Breed breed ->
                strings.format(
                        "ui.effect.breed." + breed.stat().name(),
                        signed(breed.percent()),
                        "",
                        strings.get("ui.strain." + breed.strain().name()));
        };
    }

    private String who(Target target) {
        String word = targets.getOrDefault(target, "");
        return word.isBlank() ? "" : word.strip() + " ";
    }

    static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }

    /** A chance a second, to two places at most: {@code +0.2}, {@code +0.35}. */
    static String signed(float value) {
        String text = String.format(Locale.ROOT, "%.2f", Math.abs(value));
        text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
        return (value < 0f ? "-" : "+") + text;
    }
}
