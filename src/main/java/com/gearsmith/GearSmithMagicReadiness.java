package com.gearsmith;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;

/**
 * Readiness and gross supply estimates, not a DPS or purchase optimizer.
 * Only read loose items from GearSmith's existing ownership snapshot.
 */
final class GearSmithMagicReadiness
{
    private static final int FIRE = 554, EARTH = 557, DEATH = 560, CHAOS = 562,
            BLOOD = 565, SOUL = 566, COINS = 995, SCALES = 12934, TEARS = 31111;
    private static final int BATCH = 100;

    enum Kind
    {
        IBAN("Iban's staff", 50, 0, 120, false),
        WARPED("Warped sceptre", 62, 28583, 20000, false),
        SEAS("Trident of the seas", 75, 11908, 2500, false),
        SWAMP("Trident of the swamp", 78, 12900, 2500, false),
        SANG("Sanguinesti staff", 82, 22481, 20000, false),
        EYE("Eye of Ayak", 83, 31115, 50000, false),
        SHADOW("Tumeken's shadow", 85, 27277, 20000, true);

        final String label;
        final int magic, emptyId, capacity;
        final boolean twoHanded;

        Kind(String label, int magic, int emptyId, int capacity, boolean twoHanded)
        {
            this.label = label;
            this.magic = magic;
            this.emptyId = emptyId;
            this.capacity = capacity;
            this.twoHanded = twoHanded;
        }
    }

    private static final class Supply
    {
        final int id, perCast;
        final String label;
        Supply(int id, int perCast, String label)
        {
            this.id = id;
            this.perCast = perCast;
            this.label = label;
        }
    }

    private final ItemManager items;
    private final GearSmithPlayerProfile profile;
    private final GearSmithOwnership ownership;

    GearSmithMagicReadiness(ItemManager items, GearSmithPlayerProfile profile, GearSmithOwnership ownership)
    {
        this.items = items;
        this.profile = profile;
        this.ownership = ownership;
    }

    private String name(int id)
    {
        if (id <= 0) return "";
        String name = items.getItemComposition(id).getName().toLowerCase(Locale.ROOT);
        return name.endsWith(" (members)") ? name.substring(0, name.length() - 10) : name;
    }

    Kind kind(int id)
    {
        if (id <= 0) return null;
        if (id == 1409 || id == 12658) return Kind.IBAN;
        if (id == 22290) return Kind.SEAS;
        if (id == 22294) return Kind.SWAMP;
        for (Kind k : Kind.values())
            if (id == k.emptyId) return k;
        switch (name(id))
        {
            case "iban's staff":
            case "iban's staff (u)":
            case "iban's staff (broken)":
            case "iban's staff (u) (broken)":
            case "ibans staff":
            case "ibans staff (u)": return Kind.IBAN;
            case "warped sceptre":
            case "warped sceptre (uncharged)": return Kind.WARPED;
            case "trident of the seas":
            case "trident of the seas (full)":
            case "trident of the seas (e)":
            case "trident of the seas (e) (full)":
            case "uncharged trident":
            case "uncharged trident (e)": return Kind.SEAS;
            case "trident of the swamp":
            case "trident of the swamp (e)":
            case "uncharged toxic trident":
            case "uncharged toxic trident (e)": return Kind.SWAMP;
            case "sanguinesti staff":
            case "sanguinesti staff (uncharged)":
            case "holy sanguinesti staff":
            case "holy sanguinesti staff (uncharged)": return Kind.SANG;
            case "eye of ayak":
            case "eye of ayak (uncharged)": return Kind.EYE;
            case "tumeken's shadow":
            case "tumeken's shadow (uncharged)": return Kind.SHADOW;
            default: return null;
        }
    }

    private boolean inactive(int id, Kind k)
    {
        String name = name(id);
        return (k.emptyId > 0 && id == k.emptyId) || id == 22290 || id == 22294
                || name.startsWith("uncharged ") || name.contains("(uncharged)") || name.contains("(broken)");
    }

    private int capacity(int id, Kind k)
    {
        if (k == Kind.IBAN && (id == 12658 || name(id).contains("(u)"))) return 2500;
        if ((k == Kind.SEAS || k == Kind.SWAMP)
                && (id == 22290 || id == 22294 || name(id).contains("(e)"))) return 20000;
        return k.capacity;
    }

    private List<String> missing(Kind k)
    {
        List<String> list = new ArrayList<>();
        if (!profile.isMembersWorld()) list.add("members world");
        if (profile.getLevel(Skill.MAGIC) < k.magic) list.add(k.magic + " Magic");
        if (k == Kind.IBAN)
        {
            if (profile.getLevel(Skill.ATTACK) < 50) list.add("50 Attack");
            if (!profile.isQuestComplete(Quest.UNDERGROUND_PASS)) list.add("Underground Pass");
        }
        return list;
    }

    String requirements(Kind k)
    {
        List<String> list = missing(k);
        return list.isEmpty() ? "Tracked equip requirements met" : "Requires: " + String.join(", ", list);
    }

    boolean offhandSafe(int id)
    {
        Kind k = kind(id);
        // A known one-handed, eligible staff keeps its shield slot, even
        // when a refill is needed. Readiness never claims it has charges.
        return k != null && !k.twoHanded && missing(k).isEmpty();
    }

    private static Supply[] recipe(Kind k)
    {
        Supply death = new Supply(DEATH, 1, "Death rune");
        Supply chaos = new Supply(CHAOS, 1, "Chaos rune");
        Supply fire = new Supply(FIRE, 5, "Fire rune");
        switch (k)
        {
            case IBAN: return new Supply[]{ death, fire };
            case WARPED: return new Supply[]{ new Supply(EARTH, 5, "Earth rune"), new Supply(CHAOS, 2, "Chaos rune") };
            case SEAS: return new Supply[]{ death, chaos, fire, new Supply(COINS, 10, "Coin") };
            case SWAMP: return new Supply[]{ death, chaos, fire, new Supply(SCALES, 1, "Zulrah's scale") };
            // July 2026 balance update: two blood runes, formerly three.
            case SANG: return new Supply[]{ new Supply(BLOOD, 2, "Blood rune") };
            case EYE: return new Supply[]{ new Supply(DEATH, 2, "Death rune"), chaos };
            case SHADOW: return new Supply[]{ new Supply(SOUL, 2, "Soul rune"), new Supply(CHAOS, 5, "Chaos rune") };
            default: throw new IllegalArgumentException("Unknown recipe");
        }
    }

    private long unitPrice(int id)
    {
        if (id == COINS) return 1;
        long price = items.getItemPrice(id);
        return price > 0 ? price : -1;
    }

    private long cost(Supply[] recipe, int casts)
    {
        long total = 0;
        for (Supply s : recipe)
        {
            long unit = unitPrice(s.id);
            if (unit < 0) return -1;
            total += unit * s.perCast * casts;
        }
        return total;
    }

    private static String gp(long gp)
    {
        return gp < 0 ? "price unavailable" : String.format(Locale.US, "%,d GP", gp);
    }

    private static String number(int n)
    {
        return String.format(Locale.US, "%,d", n);
    }

    private static Supply[] tears()
    {
        return new Supply[]{new Supply(TEARS, 1, "Demon tear")};
    }

    private void appendCosts(StringBuilder out, Supply[] recipe, int capacity, boolean external)
    {
        out.append("Per cast: ").append(gp(cost(recipe, 1))).append("\n")
           .append(BATCH).append(external ? " casts (runes only): " : " charges: ")
           .append(gp(cost(recipe, BATCH))).append("\n");
        for (Supply s : recipe)
        {
            int count = s.perCast * BATCH;
            long unit = unitPrice(s.id);
            String source = ownership.source(s.id, count);
            out.append("  ").append(number(count)).append(" ").append(s.label).append(count == 1 ? "" : "s")
               .append(": ").append(gp(unit < 0 ? -1 : unit * count));
            if (source != null) out.append(" (verified: ").append(source).append(")");
            out.append("\n");
        }
        if (!external)
            out.append("Empty to full (").append(number(capacity)).append("): ")
               .append(gp(cost(recipe, capacity))).append("\n");
    }

    String readiness(int id)
    {
        Kind current = kind(id);
        StringBuilder out = new StringBuilder();
        if (current != null)
        {
            out.append("Equipped: ").append(items.getItemComposition(id).getName()).append("\n")
               .append(requirements(current)).append("\n");
            if (inactive(id, current))
                out.append("Uncharged or broken: charge or repair before using its special spell.\n");
            else
                out.append("Remaining charges not verified; use Check in game.\n");
            out.append(current.twoHanded ? "Two-handed: shield unavailable.\n" : "One-handed: supports compatible offhands.\n");
            int cap = capacity(id, current);
            out.append("Capacity: ").append(number(cap)).append(" charges\n\n");
            if (current == Kind.IBAN)
            {
                out.append("Iban Blast: standard spellbook, external runes; one staff charge per PvM cast.\n");
                appendCosts(out, recipe(current), cap, true);
                out.append("Recharge: free at the Underground Pass well, or ")
                   .append(gp(cap == 2500 ? 250000 : 100000)).append(" at the Dark Mage.\n");
                if (cap != 2500)
                    out.append("Upgrade: 200,000 GP for 2,500-charge capacity (intact staff).\n");
                out.append("Recharge fee is separate from rune cost; repair not priced.\n");
            }
            else
            {
                out.append(current == Kind.EYE ? "Rune charging option\n" : "Charge materials\n");
                appendCosts(out, recipe(current), cap, false);
                if (current == Kind.EYE)
                {
                    out.append("\nDemon tear charging option\n");
                    appendCosts(out, tears(), cap, false);
                    out.append("Charge with one type at a time; uncharge before changing types.\n");
                }
                if (current == Kind.SHADOW)
                    out.append("Magic gear multiplier and target-dependent DPS are not scored.\n");
                if (current == Kind.SANG)
                    out.append("Life leech effect not scored.\n");
            }
        }

        out.append(current == null ? "" : "\n").append("Specialist magic paths (not ranked)\n");
        for (Kind k : Kind.values())
        {
            if (k == current) continue;
            out.append("\n").append(k.label).append("\n").append(requirements(k)).append("\n");
            if (k == Kind.IBAN)
                out.append("Underground Pass reward; 200,000 GP capacity upgrade.\n");
            else
                out.append("Uncharged weapon GE: ").append(gp(unitPrice(k.emptyId))).append("\n");
            out.append("100 ").append(k == Kind.IBAN ? "casts (runes only): " : "charges: ")
               .append(gp(cost(recipe(k), BATCH))).append("\n");
            if (k == Kind.EYE)
                out.append("Or 100 demon tears: ").append(gp(cost(tears(), BATCH))).append("\n");
        }
        out.append("\nGross GE estimates; not net of verified ownership or added to the equipment budget. ")
           .append("Rune pouch contents, alternative rune substitutions, spellbook state, attack speed, ")
           .append("target defence, special effects and Ironman acquisition routes are not calculated.");
        return out.toString();
    }
}
