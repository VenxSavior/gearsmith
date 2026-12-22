package com.gearsmith;

/** Explicit support for standard wooden and composite bows, standard crossbows and the bone crossbow. */
final class GearSmithAmmoCompatibility
{
    static final int PURCHASE_QUANTITY = 100;
    private GearSmithAmmoCompatibility() {}

    static int maxArrowTier(int bowId)
    {
        switch (bowId)
        {
            case 841: case 839: return 2;
            case 843: case 845: return 3;
            case 849: case 847: case 10280: return 4;
            case 853: case 851: return 5;
            case 857: case 855: case 10282: return 6;
            case 861: case 859: case 10284: case 6724: case 12788: return 7;
            case 12424: return 8;
            default: return 0;
        }
    }

    static int arrowTier(int id)
    {
        switch (id)
        {
            case 882: return 1;
            case 884: return 2;
            case 886: return 3;
            case 888: return 4;
            case 890: return 5;
            case 892: return 6;
            case 21326: return 7;
            case 11212: return 8;
            default: return 0;
        }
    }

    static int maxBoltTier(int id)
    {
        switch (id)
        {
            case 837: case 9174: return 1;
            case 9177: case 8880: case 10156: case 28869: return 2;
            case 9179: return 3;
            case 9181: return 4;
            case 9183: return 5;
            case 9185: return 6;
            case 21902: case 21012: case 11785: case 26374: return 7;
            default: return 0;
        }
    }

    static int boltTier(int id)
    {
        switch (id)
        {
            case 877: case 9236: case 10158: case 28872: return 1; // bronze, opal
            case 10159: case 28878: case 9140: case 8882: case 9145: case 9237: case 9238: return 2; // iron, bone, silver, jade, pearl
            case 9141: case 9239: return 3;
            case 9142: case 9240: case 9241: return 4;
            case 9143: case 9242: case 9243: return 5;
            case 9144: case 11875: case 21316: case 9244: case 9245: return 6;
            case 21905:
            case 21932: case 21934: case 21936: case 21938: case 21940:
            case 21942: case 21944: case 21946: case 21948: case 21950: return 7;
            default: return 0;
        }
    }

    static boolean isBlessing(int id)
    {
        return id == 20220 || id == 20223 || id == 20226 || id == 20229 || id == 20232 || id == 20235
                || id == 22941 || id == 22943 || id == 22945 || id == 22947;
    }

    static boolean isJavelin(int id)
    {
        return id >= 825 && id <= 836 || id >= 5642 && id <= 5653
                || id == 19484 || id == 19486 || id == 19488 || id == 19490
                || id == 21318 || id == 21320 || id == 21322 || id == 21324;
    }

    // Advanced weapon compatibility is for readiness only; they do not enter
    // the ordinary ranged optimizer until speed/multi-hit mechanics are supported.
    static boolean advancedWeapon(int id)
    {
        return id == 11235 || id == 4734 || id == 19478 || id == 19481;
    }

    static boolean isCrossbow(int id) { return maxBoltTier(id) > 0; }
    static int maxAmmoTier(int id) { return Math.max(maxArrowTier(id), maxBoltTier(id)); }
    static boolean knownAmmo(int id) { return arrowTier(id) > 0 || boltTier(id) > 0; }

    // Effects are not modelled. Preserve enchanted and special-purpose silver bolts.
    static boolean preserveAmmo(int id)
    {
        return (id >= 9236 && id <= 9245) ||
                (id >= 21932 && id <= 21950 && id % 2 == 0) || id == 9145;
    }

    static boolean canFire(int weaponId, int ammoId)
    {
        if (weaponId == 11235) return arrowTier(ammoId) > 0;
        if (weaponId == 4734) return ammoId == 4740;
        if (weaponId == 19478 || weaponId == 19481) return isJavelin(ammoId);
        if (isBlessing(ammoId) || isJavelin(ammoId) || ammoId == 4740) return false;
        if (weaponId == 10156) return ammoId == 10158 || ammoId == 10159;
        if (weaponId == 28869) return ammoId == 28872 || ammoId == 28878;
        if (ammoId == 10158 || ammoId == 10159 || ammoId == 28872 || ammoId == 28878) return false;
        int arrow = arrowTier(ammoId);
        if (arrow > 0)
        {
            return arrow <= maxArrowTier(weaponId);
        }
        int bolt = boltTier(ammoId);
        if (bolt <= 0 || bolt > maxBoltTier(weaponId)) return false;
        if (ammoId == 8882) return weaponId == 8880;
        if (weaponId == 8880 && ammoId == 9145) return false;
        // The free-to-play wooden crossbow uses plain bronze bolts.
        if (weaponId == 837) return ammoId == 877;
        return true;
    }

    static boolean canEquipAmmo(int id, GearSmithPlayerProfile profile)
    {
        if (id == 10158 || id == 10159 || id == 28872 || id == 28878)
            return profile.isMembersWorld() && profile.getLevel(net.runelite.api.Skill.RANGED) >=
                (id == 10158 || id == 10159 ? 50 : 66);
        if (!knownAmmo(id)) return false;
        int arrow = arrowTier(id);
        if (arrow > 0)
        {
            return (arrow < 6 || profile.isMembersWorld()) &&
                    (id != 11212 || profile.getLevel(net.runelite.api.Skill.RANGED) >= 60);
        }
        if (id == 877) return true;
        if (!profile.isMembersWorld()) return false;
        int required;
        switch (boltTier(id))
        {
            case 1: required = 1; break;
            case 2: required = id == 8882 ? 28 : (id == 9237 ? 16 : 26); break;
            case 3: required = 31; break;
            case 4: required = 36; break;
            case 5: required = 46; break;
            case 6: required = 61; break;
            case 7: required = 64; break;
            default: return false;
        }
        if (profile.getLevel(net.runelite.api.Skill.RANGED) < required) return false;
        if (id == 11875 || id == 21316)
        {
            return profile.getLevel(net.runelite.api.Skill.SLAYER) >= (id == 11875 ? 55 : 65);
        }
        return true;
    }

    static String ammoNoun(int itemId) { return boltTier(itemId) > 0 ? "bolt" : "arrow"; }
}
