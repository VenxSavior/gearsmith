package com.gearsmith;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;

/** Separate readiness estimates, never a purchase or DPS recommendation. */
final class GearSmithChargedWeapons
{
    enum Kind { NONE, BLOWPIPE, CRYSTAL_BOW, BOWFA }
    private final ItemManager items;
    private final GearSmithPlayerProfile profile;
    private final GearSmithOwnership owned;

    GearSmithChargedWeapons(ItemManager items, GearSmithPlayerProfile profile, GearSmithOwnership owned)
    {
        this.items = items;
        this.profile = profile;
        this.owned = owned;
    }

    Kind kind(int id)
    {
        if (id <= 0) return Kind.NONE;
        if (id == 12924 || id == 12926) return Kind.BLOWPIPE;
        if (id == 23983) return Kind.CRYSTAL_BOW;
        if (id == 25862) return Kind.BOWFA;
        // Exact game-provided names also recognize cosmetic variants.
        String name = name(id);
        if (name.equals("toxic blowpipe") || name.equals("toxic blowpipe (empty)"))
            return Kind.BLOWPIPE;
        if (name.equals("crystal bow") || name.equals("crystal bow (inactive)"))
            return Kind.CRYSTAL_BOW;
        if (name.equals("bow of faerdhinen") || name.equals("bow of faerdhinen (inactive)")
                || name.equals("bow of faerdhinen (c)"))
            return Kind.BOWFA;
        return Kind.NONE;
    }

    private String name(int id)
    {
        return items.getItemComposition(id).getName().toLowerCase(Locale.ROOT);
    }

    String requirements(Kind kind)
    {
        List<String> missing = new ArrayList<>();
        if (!profile.isMembersWorld()) missing.add("members world");
        int ranged = kind == Kind.BOWFA ? 80 : kind == Kind.CRYSTAL_BOW ? 70 : 75;
        if (profile.getLevel(Skill.RANGED) < ranged) missing.add(ranged + " Ranged");
        if (kind != Kind.BLOWPIPE)
        {
            int agility = kind == Kind.BOWFA ? 70 : 50;
            if (profile.getLevel(Skill.AGILITY) < agility) missing.add(agility + " Agility");
            Quest quest = kind == Kind.BOWFA ? Quest.SONG_OF_THE_ELVES : Quest.ROVING_ELVES;
            if (!profile.isQuestComplete(quest))
                missing.add(kind == Kind.BOWFA ? "Song of the Elves" : "Roving Elves");
        }
        return missing.isEmpty() ? "Tracked equip requirements met"
                : "Requires: " + String.join(", ", missing);
    }

    private long price(int id, int amount)
    {
        long each = items.getItemPrice(id);
        return each > 0 ? each * amount : -1;
    }

    private static String gp(long price)
    {
        return price < 0 ? "price unavailable" : String.format(Locale.US, "%,d GP", price);
    }

    private String supply(int id, int count)
    {
        String source = owned.source(id, count);
        return gp(price(id, count)) + (source == null ? "" : " (" + count + " verified: " + source + ")");
    }

    String readiness(int equippedId)
    {
        Kind current = kind(equippedId);
        StringBuilder out = new StringBuilder();
        if (current != Kind.NONE)
        {
            String n = name(equippedId);
            out.append("Equipped: ").append(items.getItemComposition(equippedId).getName()).append("\n")
                    .append(requirements(current)).append("\n");
            boolean inactive = equippedId == 12924 || equippedId == 25862 ||
                    n.endsWith("(empty)") || n.endsWith("(inactive)");
            boolean corrupted = current == Kind.BOWFA && n.equals("bow of faerdhinen (c)");
            if (inactive) out.append("Inactive: charge before combat.\n");
            else if (corrupted) out.append("Corrupted: no weapon charges consumed.\n");
            else out.append("Check weapon for remaining charges");
            if (!inactive && !corrupted)
                out.append(current == Kind.BLOWPIPE ? " and loaded darts.\n" : ".\n");
            out.append("Uses internal ammunition; shield slot unavailable.\n\n");
            if (current == Kind.BLOWPIPE)
            {
                out.append("Example refill: 100 scales + 100 darts\n")
                        .append("100 Zulrah's scales: ").append(supply(12934, 100)).append("\n");
                int[] ids = { 806, 807, 808, 809, 810, 811, 25849, 11230 };
                String[] names = {"Bronze", "Iron", "Steel", "Mithril", "Adamant", "Rune", "Amethyst", "Dragon"};
                for (int i = 0; i < ids.length; i++)
                {
                    long scales = price(12934, 100), darts = price(ids[i], 100);
                    out.append(names[i]).append(" darts: ").append(supply(ids[i], 100))
                        .append("\n  Combined: ").append(gp(scales < 0 || darts < 0 ? -1 : scales + darts)).append("\n");
                }
                out.append("Refill examples, not shots remaining. Scale consumption averages 2 per 3 shots. ")
                        .append("Dart recovery and currently loaded dart type are not estimated.\n");
            }
            else
            {
                if (!corrupted)
                {
                    if (profile.isMembersWorld() && profile.isQuestComplete(Quest.SONG_OF_THE_ELVES))
                        out.append("10 crystal shards = 1,000 charges. Shards are not directly GE tradeable.\n")
                           .append("10 loose shards: ").append(owned.source(23962, 10) == null
                                   ? "not verified" : "verified in " + owned.source(23962, 10)).append("\n")
                           .append("Example shard exchange: 1 crystal weapon seed for 10 shards at Amrod. Seed GE: ")
                           .append(gp(price(4207, 1))).append("\n");
                    else if (current == Kind.BOWFA)
                        out.append("Crystal shard recharge requires access to the elven progression.\n");
                    if (current == Kind.CRYSTAL_BOW)
                        out.append("Ilfeen: revert to seed, then enchant for 180,000–900,000 GP depending on prior enchantments.\n");
                    else
                        out.append("Corruption: up to 2,000 shards for permanent weapon charges; existing charges reduce cost.\n");
                }
                out.append("Crystal armour bonuses and armour charge costs are not scored.\n");
            }
        }
        out.append(current == Kind.NONE ? "" : "\n").append("Specialist ranged paths (not ranked)\n");
        if (current != Kind.BLOWPIPE)
            out.append("\nToxic blowpipe\n").append(requirements(Kind.BLOWPIPE))
                    .append("\nEmpty weapon GE: ").append(gp(price(12924, 1)))
                    .append("\nAdd scales and unpoisoned darts.\n");
        if (current != Kind.CRYSTAL_BOW && current != Kind.BOWFA)
            out.append("\nCrystal bow\n").append(requirements(Kind.CRYSTAL_BOW))
                    .append("\nQuest reward choice or enchant a crystal weapon seed; Ilfeen fee 180,000–900,000 GP.\nSeed GE: ")
                    .append(gp(price(4207, 1))).append("\n");
        if (current != Kind.BOWFA)
            out.append("\nBow of Faerdhinen\n").append(requirements(Kind.BOWFA))
                    .append("\nInactive weapon GE: ").append(gp(price(25862, 1)))
                    .append("\nOr obtain enhanced crystal weapon seed and sing with 100 shards (82 Crafting and Smithing; NPC service costs 150 shards total). Charge inactive bows before use.\n");
        out.append("\nGE estimates are not verified purchases or Ironman acquisition routes. These are separate estimates, not included in the upgrade plan total. ")
                .append("Attack speed, target defence and special effects prevent a universal best weapon ranking.");
        return out.toString();
    }
}
