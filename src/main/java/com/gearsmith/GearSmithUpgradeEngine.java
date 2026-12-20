package com.gearsmith;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.QuestState;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;

public class GearSmithUpgradeEngine
{
    private static final int AFFORDABLE = 0;
    private static final int OVER_BUDGET = 1;
    private static final int UNKNOWN_PRICE = 2;
    private static final int LOCKED = 3;

    private static final Comparator<Upgrade> VALUE_ORDER =
            Comparator.comparingInt(Upgrade::category)
                    .thenComparingDouble(Upgrade::valueScore)
                    .thenComparingLong(u -> u.price)
                    .thenComparingInt(u -> u.entry.itemId);

    private static final Comparator<Upgrade> TIER_ORDER =
            Comparator.comparingInt((Upgrade u) -> u.entry.tier)
                    .thenComparing(VALUE_ORDER);

    private final GearSmithPlayerProfile profile;
    private final ItemManager itemManager;

    public GearSmithUpgradeEngine(
            GearSmithPlayerProfile profile, ItemManager itemManager)
    {
        this.profile = profile;
        this.itemManager = itemManager;
    }

    public String recommendEquipment(ItemContainer equipment, long budget)
    {
        StringBuilder result = new StringBuilder();
        result.append("YOUR NEXT UPGRADE\n\n");
        result.append("Player: ").append(profile.getUsername()).append("\n");
        result.append("Style: Melee / Slash\n");
        result.append("Budget: ").append(
                budget == Long.MAX_VALUE ? "Unlimited" : gp(budget))
                .append("\n\n");

        if (profile.getAccountType().toUpperCase(Locale.ROOT).contains("IRON"))
        {
            result.append("GE values are estimates only. ")
                    .append("Ironman acquisition routes are not tracked yet.\n\n");
        }

        Item weapon = equipment.getItem(
                EquipmentInventorySlot.WEAPON.getSlotIdx());
        boolean hasWeapon = weapon != null && weapon.getId() > 0;
        boolean hasScimitar = hasWeapon &&
                name(weapon.getId()).toLowerCase(Locale.ROOT).contains("scimitar");

        Map<EquipmentInventorySlot, List<Upgrade>> paths =
                new EnumMap<>(EquipmentInventorySlot.class);

        for (GearSmithEquipmentCatalog.Entry entry : GearSmithEquipmentCatalog.ITEMS)
        {
            // The current catalog is melee-focused and only supports scimitars.
            if (hasWeapon && !hasScimitar &&
                    (entry.slot == EquipmentInventorySlot.WEAPON ||
                     entry.slot == EquipmentInventorySlot.SHIELD))
            {
                continue;
            }

            Item equipped = equipment.getItem(entry.slot.getSlotIdx());
            Upgrade upgrade = evaluate(entry, equipped, budget);

            if (upgrade != null)
            {
                paths.computeIfAbsent(entry.slot, slot -> new ArrayList<>())
                        .add(upgrade);
            }
        }

        // Find only the closest improving tier in each slot.
        // Higher tiers cannot displace the next step just because of price.
        List<Upgrade> nextSteps = new ArrayList<>();
        for (List<Upgrade> candidates : paths.values())
        {
            candidates.sort(TIER_ORDER);
            nextSteps.add(candidates.get(0));
        }
        nextSteps.sort(VALUE_ORDER);

        if (nextSteps.isEmpty())
        {
            result.append("No improving next-tier item found in the current catalog.\n")
                    .append("More progression paths will be added.");
            return result.toString();
        }

        Upgrade primary = nextSteps.get(0);
        if (primary.category() == LOCKED)
        {
            result.append("NEXT UNLOCK\n");
            appendUpgrade(result, primary);
            result.append("\nNo eligible next-tier upgrade was found.");
            return result.toString();
        }

        if (primary.category() == AFFORDABLE)
        {
            result.append("RECOMMENDED UPGRADE\n");
        }
        else
        {
            result.append("NEXT UPGRADE (NOT CONFIRMED AFFORDABLE)\n");
        }

        appendUpgrade(result, primary);

        // Show only the following tier in the SAME equipment slot.
        // Compare its actual stat gains to the recommended item.
        List<Upgrade> path = paths.get(primary.entry.slot);
        Upgrade milestone = null;

        for (Upgrade candidate : path)
        {
            if (candidate.entry.tier <= primary.entry.tier)
            {
                continue;
            }

            if (primary.entry.slot == EquipmentInventorySlot.WEAPON &&
                    candidate.bonuses.getAspeed() != primary.bonuses.getAspeed())
            {
                continue;
            }

            if (improvement(primary.bonuses, candidate.bonuses) <= 0)
            {
                continue;
            }

            milestone = candidate;
            break;
        }

        if (milestone != null)
        {
            result.append("\nFOLLOWING MILESTONE\n")
                    .append(milestone.itemName).append("\n")
                    .append("Tier ").append(milestone.entry.tier).append("\n");

            if (milestone.missing.isEmpty())
            {
                result.append("Requirements met\n");
            }
            else
            {
                result.append("Requires: ")
                        .append(String.join(", ", milestone.missing))
                        .append("\n");
            }
        }

        result.append("\nBased on known melee progression tiers and ")
                .append("estimated GP per stat improvement.");
        return result.toString();
    }

    private Upgrade evaluate(GearSmithEquipmentCatalog.Entry entry,
                             Item equipped, long budget)
    {
        boolean empty = equipped == null || equipped.getId() <= 0;
        int currentTier = 0;
        String currentName = "Empty";
        ItemEquipmentStats current = ItemEquipmentStats.builder().build();

        if (!empty)
        {
            if (equipped.getId() == entry.itemId)
            {
                return null;
            }

            currentName = name(equipped.getId());
            current = stats(equipped.getId());
            if (current == null)
            {
                return null;
            }

            // Unknown equipped items are compared on stats; do not invent
            // their tier or infer an equipment requirement.
            currentTier = -1;
            for (GearSmithEquipmentCatalog.Entry known :
                    GearSmithEquipmentCatalog.ITEMS)
            {
                if (known.itemId == equipped.getId() && known.slot == entry.slot)
                {
                    currentTier = known.tier;
                    break;
                }
            }

            if (currentTier >= 0 && entry.tier <= currentTier)
            {
                return null;
            }
        }

        ItemEquipmentStats candidate = stats(entry.itemId);
        if (candidate == null)
        {
            return null;
        }

        if (!empty && entry.slot == EquipmentInventorySlot.WEAPON &&
                candidate.getAspeed() != current.getAspeed())
        {
            return null;
        }

        double gain = improvement(current, candidate);
        if (gain <= 0)
        {
            return null;
        }

        List<String> missing = new ArrayList<>();

        if (entry.requiredSkill != null)
        {
            int level = profile.getLevel(entry.requiredSkill);
            if (level < 0)
            {
                missing.add(entry.requiredSkill.name() + " level not checked");
            }
            else if (level < entry.requiredLevel)
            {
                missing.add(entry.requiredLevel + " " + entry.requiredSkill.name()
                        + " (current: " + level + ")");
            }
        }

        if (entry.members && !profile.isMembersWorld())
        {
            missing.add("Members world");
        }

        if (entry.requiredQuest != null)
        {
            QuestState state = profile.getQuestState(entry.requiredQuest);
            if (state == null)
            {
                missing.add(entry.requiredQuest.getName() + " (not checked)");
            }
            else if (state != QuestState.FINISHED)
            {
                missing.add(entry.requiredQuest.getName());
            }
        }

        return new Upgrade(entry, currentName, currentTier, current,
                name(entry.itemId), candidate, itemManager.getItemPrice(entry.itemId),
                budget, gain, missing);
    }

    private static double improvement(ItemEquipmentStats from, ItemEquipmentStats to)
    {
        int slash = to.getAslash() - from.getAslash();
        int strength = to.getStr() - from.getStr();
        int stabDef = to.getDstab() - from.getDstab();
        int slashDef = to.getDslash() - from.getDslash();
        int crushDef = to.getDcrush() - from.getDcrush();

        // Conservative melee comparisons, not a DPS simulation.
        if (slash < 0 || strength < 0 || stabDef < 0 || slashDef < 0 || crushDef < 0)
        {
            return -1;
        }

        return slash + strength + (stabDef + slashDef + crushDef) / 3.0;
    }

    private String name(int itemId)
    {
        return itemManager.getItemComposition(itemId).getName();
    }

    private ItemEquipmentStats stats(int itemId)
    {
        ItemStats itemStats = itemManager.getItemStats(itemId);
        return itemStats == null ? null : itemStats.getEquipment();
    }

    private static String gp(long amount)
    {
        return String.format(Locale.US, "%,d GP", amount);
    }

    private static void appendUpgrade(StringBuilder result, Upgrade upgrade)
    {
        result.append(upgrade.entry.slot.name()).append("\n\n")
                .append("Currently equipped:\n")
                .append(upgrade.currentName).append("\n");

        if (upgrade.currentTier > 0)
        {
            result.append("Tier ").append(upgrade.currentTier).append("\n");
        }
        else if (upgrade.currentTier < 0)
        {
            result.append("Tier not catalogued\n");
        }

        result.append("\nNext tier:\n")
                .append(upgrade.itemName).append("\n")
                .append("Tier ").append(upgrade.entry.tier).append("\n\n")
                .append("Slash attack: ").append(upgrade.current.getAslash())
                .append(" -> ").append(upgrade.bonuses.getAslash()).append("\n")
                .append("Melee strength: ").append(upgrade.current.getStr())
                .append(" -> ").append(upgrade.bonuses.getStr()).append("\n")
                .append("Melee defence (stab/slash/crush):\n")
                .append(upgrade.current.getDstab()).append("/")
                .append(upgrade.current.getDslash()).append("/")
                .append(upgrade.current.getDcrush()).append(" -> ")
                .append(upgrade.bonuses.getDstab()).append("/")
                .append(upgrade.bonuses.getDslash()).append("/")
                .append(upgrade.bonuses.getDcrush()).append("\n\n")
                .append("Estimated price: ")
                .append(upgrade.price > 0 ? gp(upgrade.price) : "Unavailable")
                .append("\n");

        if (upgrade.price <= 0)
        {
            result.append("Budget: Price unavailable\n");
        }
        else if (upgrade.price > upgrade.budget)
        {
            result.append("Budget: Over by ")
                    .append(gp(upgrade.price - upgrade.budget)).append("\n");
        }
        else
        {
            result.append("Budget: Within budget\n");
        }

        if (upgrade.missing.isEmpty())
        {
            result.append("Status: All tracked requirements met\n");
        }
        else
        {
            result.append("Status: Requires ")
                    .append(String.join(", ", upgrade.missing)).append("\n");
        }

        if (upgrade.price > 0)
        {
            result.append(String.format(Locale.US,
                    "Value: %,.1f GP per improvement point\n", upgrade.valueScore()));
        }
    }

    private static final class Upgrade
    {
        final GearSmithEquipmentCatalog.Entry entry;
        final String currentName;
        final int currentTier;
        final ItemEquipmentStats current;
        final String itemName;
        final ItemEquipmentStats bonuses;
        final long price;
        final long budget;
        final double gain;
        final List<String> missing;

        Upgrade(GearSmithEquipmentCatalog.Entry entry,
                String currentName, int currentTier, ItemEquipmentStats current,
                String itemName, ItemEquipmentStats bonuses,
                long price, long budget, double gain, List<String> missing)
        {
            this.entry = entry;
            this.currentName = currentName;
            this.currentTier = currentTier;
            this.current = current;
            this.itemName = itemName;
            this.bonuses = bonuses;
            this.price = price;
            this.budget = budget;
            this.gain = gain;
            this.missing = List.copyOf(missing);
        }

        int category()
        {
            if (!missing.isEmpty())
            {
                return LOCKED;
            }
            if (price <= 0)
            {
                return UNKNOWN_PRICE;
            }
            return price <= budget ? AFFORDABLE : OVER_BUDGET;
        }

        double valueScore()
        {
            return price > 0 ? price / gain : Double.POSITIVE_INFINITY;
        }
    }
}
