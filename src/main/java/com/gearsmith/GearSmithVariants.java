package com.gearsmith;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemStats;

/** Conservative per-analysis resolver. Never group charge modes, imbues, broken items or different bonuses. */
final class GearSmithVariants
{
    private static final Map<Integer,GearSmithEquipmentCatalog.Entry> ENTRIES = new HashMap<>();
    private static final Map<Integer,List<Integer>> GROUPS = new HashMap<>();
    private static final Set<Integer> BARROWS = Set.of(4708,4710,4712,4714,4716,4718,4720,4722,
            4724,4726,4728,4730,4732,4734,4736,4738,4745,4747,4749,4751,4753,4755,4757,4759);
    static
    {
        for (GearSmithEquipmentCatalog.Entry e : GearSmithEquipmentCatalog.ITEMS)
        {
            ENTRIES.put(e.itemId,e);
            GROUPS.computeIfAbsent(ItemVariationMapping.map(e.itemId), k -> new ArrayList<>()).add(e.itemId);
        }
    }

    private final ItemManager manager;
    private final boolean membersWorld;
    private final Map<Integer,Integer> cache = new HashMap<>();
    private final Map<Integer,ItemEquipmentStats> stats = new HashMap<>();
    private final Map<Integer,String> names = new HashMap<>();
    private final Map<Integer,Long> prices = new HashMap<>();
    private final Map<Integer,Boolean> geTradeable = new HashMap<>();
    GearSmithVariants(ItemManager manager,boolean membersWorld) { this.manager = manager; this.membersWorld = membersWorld; }

    String name(int id)
    {
        return names.computeIfAbsent(id,k -> {
            String n = manager.getItemComposition(k).getName();
            return n == null ? "Unknown" : n;
        });
    }

    ItemEquipmentStats stats(int id)
    {
        if (!stats.containsKey(id))
        {
            ItemStats v = manager.getItemStats(id);
            stats.put(id,v == null ? null : v.getEquipment());
        }
        return stats.get(id);
    }

    long price(int id) { return prices.computeIfAbsent(id,k -> (long)manager.getItemPrice(k)); }

    boolean geTradeable(int id)
    {
        return geTradeable.computeIfAbsent(id, k -> manager.getItemComposition(k).isGeTradeable());
    }

    String catalogConflict(GearSmithEquipmentCatalog.Entry entry, ItemEquipmentStats equipment)
    {
        if (GearSmithRestrictedGear.excludedByPolicy(entry.itemId,name(entry.itemId))) return "excluded by Third Age policy";
        if (GearSmithRestrictedGear.blocked(entry.itemId, name(entry.itemId))) return "restricted or quarantined equipment";
        if (equipment == null) return "stats unavailable";
        if (manager.canonicalize(entry.itemId) != entry.itemId) return "noted or placeholder ID";
        if (equipment.getSlot() != entry.slot.getSlotIdx()) return "equipment slot mismatch";
        if (!membersWorld && !entry.members && manager.getItemComposition(entry.itemId).isMembers())
            return "members-only item in F2P catalog";
        return null;
    }

    int base(int id)
    {
        if (id <= 0 || ENTRIES.containsKey(id)) return id;
        return cache.computeIfAbsent(id,this::resolve);
    }

    GearSmithEquipmentCatalog.Entry entry(int id) { return id > 0 && !GearSmithRestrictedGear.blocked(id,name(id)) ? ENTRIES.get(base(id)) : null; }

    private int resolve(int id)
    {
        if (GearSmithRestrictedGear.blocked(id,name(id))) return id;
        // Known dragonstone rune-stat forms. Do not alias dragonstone jewellery,
        // boots or gauntlets. The exact ID and complete live stats must agree.
        int dragonstone = id == 24034 ? 1163 : id == 24037 ? 1127 : id == 24040 ? 1079 : -1;
        List<Integer> options = dragonstone > 0 ? List.of(dragonstone) : GROUPS.get(ItemVariationMapping.map(id));
        if (options == null) return id;
        // Never treat notes or bank placeholders as immediately equippable.
        if (manager.canonicalize(id) != id || (!membersWorld && manager.getItemComposition(id).isMembers())) return id;
        String actual = normalize(name(id));
        ItemEquipmentStats equipped = stats(id);
        if (equipped == null) return id;
        for (int candidate : options)
        {
            String expected = normalize(name(candidate));
            if ("unknown".equals(expected)) continue;
            boolean permitted = actual.matches(java.util.regex.Pattern.quote(expected)
                    + " ?\\((?:p\\+?\\+?|kp|or|g|t|h[1-5])\\)");
            if (!permitted && dragonstone == candidate)
                permitted = expected.startsWith("rune ") && actual.equals("dragonstone " + expected.substring("rune ".length()));
            if (!permitted && expected.startsWith("rune "))
                permitted = actual.equals("gilded " + expected.substring(5));
            // Degraded Barrows 100/75/50/25 retain stats; broken 0 never maps.
            if (!permitted && BARROWS.contains(candidate))
                permitted = actual.matches(java.util.regex.Pattern.quote(expected) + " (?:100|75|50|25)");
            // Whip cosmetic recolours are a narrow, known exception.
            if (!permitted && candidate == 4151)
                permitted = actual.equals("frozen abyssal whip") || actual.equals("volcanic abyssal whip")
                    || actual.equals("abyssal whip (frozen)") || actual.equals("abyssal whip (volcanic)");
            if (permitted && !GearSmithRestrictedGear.blocked(candidate,name(candidate)) && sameStats(equipped,stats(candidate))) return candidate;
        }
        return id;
    }

    private static String normalize(String name) { return name.toLowerCase(Locale.ROOT).trim(); }

    static boolean sameStats(ItemEquipmentStats a, ItemEquipmentStats b)
    {
        return a != null && b != null && a.getSlot()==b.getSlot() && a.getAstab()==b.getAstab() && a.getAslash()==b.getAslash()
            && a.getAcrush()==b.getAcrush() && a.getArange()==b.getArange() && a.getAmagic()==b.getAmagic()
            && a.getDstab()==b.getDstab() && a.getDslash()==b.getDslash() && a.getDcrush()==b.getDcrush()
            && a.getDrange()==b.getDrange() && a.getDmagic()==b.getDmagic()
            && a.getStr()==b.getStr() && a.getRstr()==b.getRstr()
            && Double.compare(a.getMdmg(),b.getMdmg())==0 && a.getPrayer()==b.getPrayer()
            && a.getAspeed()==b.getAspeed() && a.isTwoHanded()==b.isTwoHanded();
    }
}
