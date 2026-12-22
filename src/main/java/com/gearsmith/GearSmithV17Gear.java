package com.gearsmith;

import java.util.Map;
import java.util.TreeMap;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;

/** Explicitly recognized contextual equipment. No automatic acquisition from its passive effects. */
final class GearSmithV17Gear
{
    private GearSmithV17Gear() {}
    private static final Map<Integer,String> NOTES = Map.ofEntries(
        Map.entry(4081,"Salve amulet: undead combat effects; Haunted Mine reward; target not tracked."),
        Map.entry(12017,"Salve amulet (i): undead combat effects and imbue; target not tracked."),
        Map.entry(25278,"Salve amulet (ei): alternate imbue; preserve exact state."),
        Map.entry(26782,"Salve amulet (ei): alternate imbue; preserve exact state."),
        Map.entry(777,"Chaos gauntlets: bolt-spell damage bonus; Family Crest reward."),
        Map.entry(21633,"Ancient wyvern shield: alternate charge state; compare manually."),
        Map.entry(1540,"Anti-dragon shield: protection depends on the encounter."),
        Map.entry(10588,"Salve amulet (e): undead damage/accuracy; target not tracked."),
        Map.entry(12018,"Salve amulet(ei): undead damage/accuracy; target not tracked."),
        Map.entry(11128,"Berserker necklace: Obsidian weapon interaction."),
        Map.entry(11133,"Regen bracelet: healing effect not scored."),
        Map.entry(11284,"Dragonfire shield: charge state and dragonfire mechanics."),
        Map.entry(21634,"Ancient wyvern shield: charge state and target effects."),
        Map.entry(23971,"Crystal helm: crystal weapon synergy and charges."),
        Map.entry(23975,"Crystal body: crystal weapon synergy and charges."),
        Map.entry(23979,"Crystal legs: crystal weapon synergy and charges."),
        Map.entry(24780,"Amulet of blood fury: charges and healing."),
        Map.entry(25434,"Zealot's robe top: bone-saving effect; Shades of Mort'ton."),
        Map.entry(25436,"Zealot's robe bottom: bone-saving effect; Shades of Mort'ton."),
        Map.entry(25438,"Zealot's helm: bone-saving effect; Shades of Mort'ton."),
        Map.entry(25440,"Zealot's boots: bone-saving effect; Shades of Mort'ton."),
        Map.entry(28327,"Ring of shadows: verify exact state; teleport/reclaim requirements."),
        Map.entry(28329,"Ring of shadows: Desert Treasure II reward; teleport charges."),
        Map.entry(28945,"Echo boots: 75 Defence; guardian boots and echo crystal; recoil charges."),
        Map.entry(22986,"Bonecrusher necklace: bone-crushing and prayer restoration."),
        Map.entry(19707,"Amulet of eternal glory: unlimited teleports; utility not priced by raw stats."),
        Map.entry(34407,"Amulet of air: elemental spell effects; 59 Magic."),
        Map.entry(34413,"Amulet of water: elemental spell effects; 59 Magic."),
        Map.entry(34419,"Amulet of earth: elemental spell effects; verify exact requirements."),
        Map.entry(34425,"Amulet of fire: elemental spell effects; verify exact requirements."),
        Map.entry(34428,"Elemental amulet: elemental spell effects; 59 Magic."),
        Map.entry(34762,"Amulet of sight: verify mechanics and requirements before recommendation.")
    );

    static boolean advisory(int id) { return NOTES.containsKey(id); }

    static boolean protects(Item item)
    {
        return item != null && NOTES.containsKey(item.getId());
    }

    static String describe(ItemContainer equipment, GearSmithOwnership ownership)
    {
        StringBuilder result = new StringBuilder();
        for (EquipmentInventorySlot slot : EquipmentInventorySlot.values())
        {
            Item item = equipment.getItem(slot.getSlotIdx());
            if (protects(item))
                result.append("Equipped specialist: ").append(NOTES.get(item.getId())).append("\n");
        }
        for (Map.Entry<Integer,String> entry : new TreeMap<>(NOTES).entrySet())
        {
            if (ownership.exactQuantity(entry.getKey()) > 0)
            {
                boolean worn = false;
                for (EquipmentInventorySlot slot : EquipmentInventorySlot.values())
                {
                    Item item = equipment.getItem(slot.getSlotIdx());
                    if (item != null && item.getId() == entry.getKey()) { worn = true; break; }
                }
                if (!worn) result.append("Owned specialist: ").append(entry.getValue()).append("\n");
            }
        }
        if (result.length() > 0) result.append("Specialist passive effects and acquisition not scored. Preserve set bonuses protects worn listed accessories.\n\n");
        return result.toString();
    }
}
