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
        Map.entry(22002,"Dragonfire ward: charged state and dragonfire effects not scored."),
        Map.entry(22003,"Dragonfire ward: uncharged state; dragonfire effects not scored."),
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
        Map.entry(2550,"Ring of recoil: recoil damage and remaining charges are not scored."),
        Map.entry(12851,"Amulet of the Damned (full): Barrows set interaction and degradation."),
        Map.entry(12853,"Amulet of the Damned: Barrows set interaction; preserve remaining charge state."),
        Map.entry(19550,"Ring of suffering: optional recoil effect; charges not scored."),
        Map.entry(19710,"Ring of suffering (i): optional recoil effect; imbue and charge state not inferred."),
        Map.entry(20655,"Ring of suffering (r): recoil charges not scored."),
        Map.entry(20657,"Ring of suffering (ri): recoil charges and imbue not scored."),
        Map.entry(25246,"Ring of suffering (i): preserve exact imbue state."),
        Map.entry(25248,"Ring of suffering (ri): preserve exact imbue and recoil state."),
        Map.entry(26761,"Ring of suffering (i): preserve exact imbue state."),
        Map.entry(26762,"Ring of suffering (ri): preserve exact imbue and recoil state."),
        Map.entry(13202,"Ring of the gods (i): prayer-restoring potion effect; holy wrench needed to imbue."),
        Map.entry(25252,"Ring of the gods (i): preserve exact imbue state and potion effect."),
        Map.entry(26764,"Ring of the gods (i): preserve exact imbue state and potion effect."),
        Map.entry(22111,"Dragonbone necklace: Prayer restoration from burying bones; 70 Prayer."),
        Map.entry(22986,"Bonecrusher necklace: bone-crushing and prayer restoration."),
        Map.entry(19707,"Amulet of eternal glory: unlimited teleports; utility not priced by raw stats."),
        Map.entry(34407,"Amulet of air: elemental spell effects; 59 Magic."),
        Map.entry(34413,"Amulet of water: elemental spell effects; 59 Magic."),
        Map.entry(34419,"Amulet of earth: elemental spell effects; 59 Magic; creation requires 20 Runecraft."),
        Map.entry(34425,"Amulet of fire: elemental spell effects; 59 Magic; creation requires 21 Runecraft."),
        Map.entry(34428,"Elemental amulet: elemental spell effects; 59 Magic."),
        Map.entry(34762,"Amulet of sight: verify mechanics and requirements before recommendation.")
    );

    static boolean advisory(int id) { return id != 22111 && id != 19550 && id != 19710 && id != 13202 && id != 22003 && NOTES.containsKey(id); }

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
