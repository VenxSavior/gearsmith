package com.gearsmith;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.client.game.ItemManager;

/** Detect recognized worn loadout combinations; never estimates their effects. */
final class GearSmithSetProtection
{
    private final Map<EquipmentInventorySlot, String> protectedSlots =
            new EnumMap<>(EquipmentInventorySlot.class);
    private final Set<String> detected = new LinkedHashSet<>();
    private final Map<EquipmentInventorySlot, String> worn =
            new EnumMap<>(EquipmentInventorySlot.class);

    private GearSmithSetProtection(ItemContainer equipment, ItemManager manager)
    {
        for (EquipmentInventorySlot slot : new EquipmentInventorySlot[] {
                EquipmentInventorySlot.HEAD, EquipmentInventorySlot.BODY,
                EquipmentInventorySlot.LEGS, EquipmentInventorySlot.WEAPON,
                EquipmentInventorySlot.AMULET, EquipmentInventorySlot.GLOVES, EquipmentInventorySlot.BOOTS })
        {
            Item item = equipment.getItem(slot.getSlotIdx());
            if (item != null && item.getId() > 0)
            {
                worn.put(slot, normalize(manager.getItemComposition(item.getId()).getName()));
            }
        }
        if (is(EquipmentInventorySlot.HEAD, "void melee helm", "void ranger helm", "void mage helm")
                && is(EquipmentInventorySlot.BODY, "void knight top", "elite void top")
                && is(EquipmentInventorySlot.LEGS, "void knight robe", "elite void robe")
                && is(EquipmentInventorySlot.GLOVES, "void knight gloves"))
        {
            protect("Void Knight", EquipmentInventorySlot.HEAD, EquipmentInventorySlot.BODY,
                    EquipmentInventorySlot.LEGS, EquipmentInventorySlot.GLOVES);
        }
        String head = worn.getOrDefault(EquipmentInventorySlot.HEAD, "");
        if (GearSmithSlayerRewards.isTaskHead(head))
        {
            protect("Slayer task headgear (task not checked)", EquipmentInventorySlot.HEAD);
        }
        if (is(EquipmentInventorySlot.BOOTS, "boots of stone", "boots of brimstone"))
        {
            protect("Karuulm heat-protection boots (location not checked)", EquipmentInventorySlot.BOOTS);
        }
        full("Ahrim's", "ahrim's hood", "ahrim's robetop", "ahrim's robeskirt", "ahrim's staff");
        full("Dharok's", "dharok's helm", "dharok's platebody", "dharok's platelegs", "dharok's greataxe");
        full("Guthan's", "guthan's helm", "guthan's platebody", "guthan's chainskirt", "guthan's warspear");
        full("Karil's", "karil's coif", "karil's leathertop", "karil's leatherskirt", "karil's crossbow");
        full("Torag's", "torag's helm", "torag's platebody", "torag's platelegs", "torag's hammers");
        full("Verac's", "verac's helm", "verac's brassard", "verac's plateskirt", "verac's flail");
        full("Blood Moon", "blood moon helm", "blood moon chestplate", "blood moon tassets", "dual macuahuitl");
        full("Blue Moon", "blue moon helm", "blue moon chestplate", "blue moon tassets", "blue moon spear");
        full("Eclipse Moon", "eclipse moon helm", "eclipse moon chestplate", "eclipse moon tassets", "eclipse atlatl");
        if (armour("justiciar faceguard", "justiciar chestguard", "justiciar legguards"))
        {
            protect("Justiciar", EquipmentInventorySlot.HEAD, EquipmentInventorySlot.BODY, EquipmentInventorySlot.LEGS);
        }
        if (is(EquipmentInventorySlot.WEAPON, "toktz-xil-ak", "toktz-xil-ek", "tzhaar-ket-em", "tzhaar-ket-om"))
        {
            if (armour("obsidian helmet", "obsidian platebody", "obsidian platelegs"))
            {
                protect("Obsidian armour + weapon", EquipmentInventorySlot.HEAD, EquipmentInventorySlot.BODY,
                        EquipmentInventorySlot.LEGS, EquipmentInventorySlot.WEAPON);
            }
            if (is(EquipmentInventorySlot.AMULET, "berserker necklace"))
            {
                protect("Berserker necklace + obsidian weapon", EquipmentInventorySlot.AMULET, EquipmentInventorySlot.WEAPON);
            }
        }
        String weapon = worn.getOrDefault(EquipmentInventorySlot.WEAPON, "");
        if (variant(weapon, "crystal bow") || variant(weapon, "bow of faerdhinen"))
        {
            protectCrystalPiece(EquipmentInventorySlot.HEAD, "crystal helm");
            protectCrystalPiece(EquipmentInventorySlot.BODY, "crystal body");
            protectCrystalPiece(EquipmentInventorySlot.LEGS, "crystal legs");
        }
    }

    static GearSmithSetProtection detect(ItemContainer equipment, ItemManager manager)
    {
        return new GearSmithSetProtection(equipment, manager);
    }

    private static String normalize(String name)
    {
        if (name == null) return "";
        return name.toLowerCase(Locale.ROOT).replace('\u2019', '\'').trim()
                .replaceFirst(" \\((or|t|used)\\)$", "")
                .replaceFirst(" (100|75|50|25)$", "");
    }

    private static boolean variant(String name, String base)
    {
        // Crystal colours and bow corruption can append a parenthesized
        // suffix. Inactive/uncharged pieces do not trigger this safeguard.
        return (name.equals(base) || name.startsWith(base + " ("))
                && !name.contains("inactive") && !name.contains("uncharged")
                && !name.contains("broken");
    }

    private boolean is(EquipmentInventorySlot slot, String... names)
    {
        String name = worn.getOrDefault(slot, "");
        for (String wanted : names) if (wanted.equals(name)) return true;
        return false;
    }

    private boolean armour(String head, String body, String legs)
    {
        return is(EquipmentInventorySlot.HEAD, head) && is(EquipmentInventorySlot.BODY, body)
                && is(EquipmentInventorySlot.LEGS, legs);
    }

    private void full(String label, String head, String body, String legs, String weapon)
    {
        if (armour(head, body, legs) && is(EquipmentInventorySlot.WEAPON, weapon))
        {
            protect(label, EquipmentInventorySlot.HEAD, EquipmentInventorySlot.BODY,
                    EquipmentInventorySlot.LEGS, EquipmentInventorySlot.WEAPON);
        }
    }

    private void protectCrystalPiece(EquipmentInventorySlot slot, String base)
    {
        if (variant(worn.getOrDefault(slot, ""), base))
        {
            protect("Crystal armour + bow", slot, EquipmentInventorySlot.WEAPON);
        }
    }

    private void protect(String reason, EquipmentInventorySlot... slots)
    {
        detected.add(reason);
        for (EquipmentInventorySlot slot : slots)
        {
            protectedSlots.merge(slot, reason, (old, next) ->
                    old.equals(next) || old.contains(next) ? old : old + "; " + next);
        }
    }

    boolean protects(EquipmentInventorySlot slot) { return protectedSlots.containsKey(slot); }
    String reason(EquipmentInventorySlot slot) { return protectedSlots.get(slot); }

    String summary(boolean enabled)
    {
        if (detected.isEmpty()) return "";
        return (enabled ? "Preserving: " : "Protection disabled: ") + String.join(", ", detected)
                + ". Set effects are not scored.";
    }
}
