package com.gearsmith;

import java.util.Locale;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.Quest;
import net.runelite.client.game.ItemManager;

/** Context-dependent gear, intentionally excluded from raw-stat scoring. */
final class GearSmithSlayerRewards
{
    private GearSmithSlayerRewards() {}

    static boolean isTaskHead(String name)
    {
        if (name == null) return false;
        String n = name.toLowerCase(Locale.ROOT).trim();
        return n.matches("(?:[a-z]+ )*slayer helmet(?: \\(.*\\))?")
                || n.matches("black mask(?: ?\\([^)]*\\))*");
    }

    static String describe(GearSmithPlayerProfile profile, GearSmithOwnership ownership,
                           ItemContainer equipment, ItemManager manager, GearSmithCombatStyle style)
    {
        if (!profile.isMembersWorld()) return "";
        Item head = equipment.getItem(EquipmentInventorySlot.HEAD.getSlotIdx());
        String name = head != null && head.getId() > 0
                ? manager.getItemComposition(head.getId()).getName() : "";
        boolean worn = isTaskHead(name);
        boolean imbued = worn && name.toLowerCase(Locale.ROOT).contains("(i)");
        String helm = ownership.source(11865,1);
        String basic = ownership.source(11864,1);
        String imbuedMask = ownership.source(11784,1);
        String mask = null;
        for (int id = 8901; id <= 8921; id += 2)
        {
            if (ownership.source(id,1) != null) { mask = ownership.source(id,1); break; }
        }
        StringBuilder out = new StringBuilder("SLAYER TASK EQUIPMENT\n");
        if (worn)
            out.append("Equipped: ").append(name).append(". Task not verified.\n");
        else if (helm != null)
            out.append("Slayer helmet (i) verified in ").append(helm).append(".\n");
        else if (basic != null)
            out.append("Slayer helmet verified in ").append(basic).append(".\n");
        else if (imbuedMask != null)
            out.append("Black mask (i) verified in ").append(imbuedMask).append(".\n");
        else if (mask != null)
            out.append("Black mask verified in ").append(mask).append(".\n");
        else
            out.append("Mask/helmet ownership not verified (other variants or storage may exist).\n");

        if (profile.getLevel(Skill.DEFENCE) < 10)
            out.append("Slayer helmet needs 10 Defence to equip.\n");
        if (helm == null && basic == null && !(worn && name.toLowerCase(Locale.ROOT).contains("slayer helmet")))
        {
            out.append("Helmet creation: 55 Crafting (boostable), 400 Slayer points to unlock Malevolent masquerade, black mask and other Slayer headgear components.\n");
            if (profile.getLevel(Skill.CRAFTING) < 55)
                out.append("Current Crafting: ").append(profile.getLevel(Skill.CRAFTING)).append(" (boosts not checked).\n");
        }
        if (helm == null && !imbued && imbuedMask == null && mask == null && basic == null && !worn)
        {
            out.append("Black mask drop route: cave horrors, 58 Slayer and Cabin Fever. ");
            if (profile.getLevel(Skill.SLAYER) < 58)
                out.append("Current Slayer: ").append(profile.getLevel(Skill.SLAYER)).append(". ");
            if (!profile.isQuestComplete(Quest.CABIN_FEVER))
                out.append("Cabin Fever not verified. ");
            out.append("Main accounts may buy a mask instead; equip requires 20 Strength, 10 Defence and 40 combat.\n");
        }
        if (!style.isMelee() && !imbued && helm == null && imbuedMask == null)
            out.append("Imbue for Ranged/Magic task bonuses through Nightmare Zone, Soul Wars or an imbue scroll.\n");
        out.append("Slayer points, task target, cosmetic ownership and task bonuses are not scored.\n\n");
        return out.toString();
    }
}
