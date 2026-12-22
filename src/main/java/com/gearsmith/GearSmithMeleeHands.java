package com.gearsmith;

import java.util.Locale;
import java.util.Set;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;

/** Curated two-handed IDs plus RuneLite item metadata. */
final class GearSmithMeleeHands
{
    private GearSmithMeleeHands() {}
    private static final Set<Integer> TWO_HANDED = Set.of(
            1307,1309,1311,1313,1315,1317,1319,7158,
            11802,11804,11806,11808,26233,13263,29796,11838,
            21003,13652,3204,4718,4726,4747,4755,27021,22325,22486,
            1237,1239,1241,4580,1243,1245,1247,1249,11824,4158,
            3095,3096,3097,3098,3099,3100,3101,29577,6587,20756,4153,6528,21015,20997,22547,22550,27652,27655,3190,3192,3194,3196,3198,3200,3202,6599,6609,10887,23987,12809,28338,28988,29000,28997);

    static boolean isTwoHanded(int id, ItemEquipmentStats s)
    {
        return TWO_HANDED.contains(id) || GearSmithAmmoCompatibility.maxArrowTier(id) > 0
                || GearSmithAmmoCompatibility.advancedWeapon(id) || (s != null && s.isTwoHanded());
    }

    static ItemEquipmentStats combine(ItemEquipmentStats weapon, ItemEquipmentStats offhand)
    {
        return ItemEquipmentStats.builder()
                .astab(weapon.getAstab() + offhand.getAstab())
                .aslash(weapon.getAslash() + offhand.getAslash())
                .acrush(weapon.getAcrush() + offhand.getAcrush())
                .arange(weapon.getArange() + offhand.getArange())
                .amagic(weapon.getAmagic() + offhand.getAmagic())
                .dstab(weapon.getDstab() + offhand.getDstab())
                .dslash(weapon.getDslash() + offhand.getDslash())
                .dcrush(weapon.getDcrush() + offhand.getDcrush())
                .drange(weapon.getDrange() + offhand.getDrange())
                .dmagic(weapon.getDmagic() + offhand.getDmagic())
                .prayer(weapon.getPrayer() + offhand.getPrayer())
                .str(weapon.getStr() + offhand.getStr())
                .rstr(weapon.getRstr() + offhand.getRstr())
                .mdmg((float)(weapon.getMdmg() + offhand.getMdmg()))
                .aspeed(weapon.getAspeed()).build();
    }

    static String readiness(int id, String name, ItemManager manager, GearSmithPlayerProfile profile)
    {
        if (!(id == 22325 || id == 22486 ||
                (name != null && name.toLowerCase(Locale.ROOT).contains("scythe of vitur"))))
            return "";
        StringBuilder s = new StringBuilder("Scythe of Vitur (two-handed)\n");
        s.append("Equip: 80 Attack and 90 Strength. Current: ")
                .append(profile.getLevel(Skill.ATTACK)).append(" Attack / ")
                .append(profile.getLevel(Skill.STRENGTH)).append(" Strength.\n");
        if (id == 22486 || (name != null && name.toLowerCase(Locale.ROOT).contains("uncharged")))
            s.append("Uncharged variant: charge before combat.\n");
        else s.append("Remaining charges not checked.\n");
        s.append("100 charges require 200 blood runes and 1 vial of blood.\n");
        long runes = manager.getItemPrice(565);
        long vial = manager.getItemPrice(22446);
        if (runes > 0 && vial > 0)
            s.append(String.format(Locale.US, "Estimated cost per 100 charges: %,d GP\n", runes*200L+vial));
        else s.append("Charge price unavailable.\n");
        s.append("Multi-target and multi-hit effects, charges, and Scythe purchases are not scored.");
        return s.toString();
    }
}
