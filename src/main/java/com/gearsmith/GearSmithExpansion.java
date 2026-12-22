package com.gearsmith;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Audit-only catalog rows with mechanics that cannot safely enter the raw-stat optimizer. */
final class GearSmithExpansion
{
    private GearSmithExpansion() {}
    private static final Map<Integer,String> WEAPONS=Map.ofEntries(
        Map.entry(9176,"Blurite crossbow: 16 Ranged; bronze or blurite bolts. Craft after The Knight's Sword; manual acquisition and ammo comparison."),
        Map.entry(2415,"Saradomin staff: god spell and special requirements; compare manually."),
        Map.entry(2416,"Guthix staff: god spell and special requirements; compare manually."),
        Map.entry(2417,"Zamorak staff: god spell and special requirements; compare manually."),
        Map.entry(31115,"Eye of Ayak: powered staff; consult charge readiness."),
        Map.entry(30759,"Soulflame horn: group special attack support; not scored."),
        Map.entry(30957,"Earthbound tecpatl: independent multi-hit stab weapon."),
        Map.entry(31577,"Camphor blowpipe: requires 45 Ranged; up to adamant darts."),
        Map.entry(31581,"Ironwood blowpipe: requires 55 Ranged; up to adamant darts."),
        Map.entry(31585,"Rosewood blowpipe: requires 65 Ranged; up to rune darts."),
        Map.entry(33631,"Crimson kisten: crush special attack; 60 Attack and 85 Strength."),
        Map.entry(33718,"Hallowed flail: The Blood Moon Rises quest weapon; vampyre effects."),
        Map.entry(33722,"Sunspear: The Blood Moon Rises quest reward; vampyre effects."),
        Map.entry(34027,"Hallowfell: 75 Attack; area-of-effect sword from the Mad Angel."),
        Map.entry(34727,"Zorya's tome: 85 Magic; Fractured Archive charge mechanics not scored."),
        Map.entry(34717,"Obligator: 85 Attack; Fractured Archive charge and multi-target mechanics."),
        Map.entry(34681,"Ascension crossbows: 80 Ranged; exclusive ascension bolts."),
        Map.entry(28988,"Blue Moon spear: two-handed; 70 Attack and 75 Magic; hybrid melee/magic and Moon set effect."),
        Map.entry(28997,"Dual macuahuitl: 70 Attack and 75 Strength; two linked hits and Moon set effect."),
        Map.entry(29000,"Eclipse atlatl: 75 Ranged, 50 Attack and 50 Strength; uses atlatl darts and melee Strength."),
        Map.entry(29889,"Glacial temotli: 55 Attack; independent multi-hit crush weapon."),
        Map.entry(29084,"Sulphur blades: 55 Attack; independent multi-hit slash weapon."),
        Map.entry(29589,"Emberlight: 77 Attack; While Guthix Sleeps / Arclight upgrade; demonbane effects."),
        Map.entry(29591,"Scorching bow: 77 Ranged; While Guthix Sleeps / tormented synapse; demonbane effects."),
        Map.entry(29594,"Purging staff: 77 Magic / 50 Attack; While Guthix Sleeps / tormented synapse; demonbane effects."),
        Map.entry(28919,"Tonalztics of Ralos: 75 Ranged; Sunfire splinters and defence reduction."),
        Map.entry(10033,"Chinchompa: 45 Ranged; stackable area damage weapon."),
        Map.entry(10034,"Red chinchompa: 55 Ranged; stackable area damage weapon."),
        Map.entry(11959,"Black chinchompa: 65 Ranged; stackable area damage weapon."),
        Map.entry(11235,"Dark bow: 60 Ranged; arrows up to dragon; two-hit attack and special attack not scored."),
        Map.entry(4734,"Karil's crossbow: 70 Ranged; bolt racks only; two-handed; repair and set effects not scored."),
        Map.entry(19478,"Light ballista: 65 Ranged; javelins only; slow two-handed weapon."),
        Map.entry(19481,"Heavy ballista: 75 Ranged; Monkey Madness II and both training rewards; javelins only."),
        Map.entry(27610,"Venator bow: charged multi-target weapon; manual charge and target comparison."),
        Map.entry(22325,"Scythe of Vitur: charged multi-hit two-handed weapon; see combat readiness.")
    );
    private static final Set<Integer> DARTS=Set.of(806,807,808,809,810,811,25849,11230,800,801,802,803,804,805,20849,864,863,865,869,866,867,868,22804);
    private static final Set<Integer> EXTRA_AMMO=Set.of(9139,9286,9293,9300,28991,34684,34690,34696,34702,34708,
            33553,33559,33565,33571,33577,33583,33589,33595);
    static boolean advisory(int id)
    {
        return WEAPONS.containsKey(id)||DARTS.contains(id)||EXTRA_AMMO.contains(id)||GearSmithAmmoCompatibility.isJavelin(id)||id==4740||id==33601;
    }
    static String weaponNote(int id,String name)
    {
        if (WEAPONS.containsKey(id)) return WEAPONS.get(id);
        if (DARTS.contains(id)) return "Thrown weapons: consumable weapon stacks; per-use pricing not scored.";
        String n=name==null?"":name.toLowerCase(Locale.ROOT);
        // Names accept only these known charge/poison variants; never map their ownership or price.
        for (String root:ListRoots.ROOTS)
            if (n.equals(root)||n.startsWith(root+" (")||n.matches(java.util.regex.Pattern.quote(root)+" [0-9]+"))
                return "Specialist "+name+": charge, ammunition or passive effects require manual comparison.";
        return "";
    }
    private static final class ListRoots
    {
        static final String[] ROOTS={"eye of ayak","camphor blowpipe","ironwood blowpipe","rosewood blowpipe",
                "zorya's tome","obligator","tonalztics of ralos","blue moon spear","dual macuahuitl","eclipse atlatl",
                "bronze dart","iron dart","steel dart","mithril dart","adamant dart","rune dart","amethyst dart","dragon dart","bronze knife","iron knife","steel knife","black knife","mithril knife","adamant knife","rune knife","dragon knife","bronze thrownaxe","iron thrownaxe","steel thrownaxe","mithril thrownaxe","adamant thrownaxe","rune thrownaxe","dragon thrownaxe","dark bow","karil's crossbow","light ballista","heavy ballista","venator bow","scythe of vitur"};
    }
    static boolean specialAmmo(int id) { return EXTRA_AMMO.contains(id)||GearSmithAmmoCompatibility.isJavelin(id)||id==4740||id==33601; }
    static String ownedNotes(GearSmithOwnership own,int worn)
    {
        StringBuilder out=new StringBuilder();
        for (Map.Entry<Integer,String> e:WEAPONS.entrySet())
            if(e.getKey()!=worn&&own.exactQuantity(e.getKey())>0)
                out.append("Owned specialist (manual comparison): ").append(e.getValue()).append("\n");
        return out.toString();
    }
}
