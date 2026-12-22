package com.gearsmith;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;

/** Immutable, local snapshot. No bank data is retained after closing the bank. */
final class GearSmithOwnership
{
    private final Map<Integer, Long> inventory;
    private final Map<Integer, Long> bank;
    private final Map<Integer, Long> worn;
    private final boolean inventoryChecked;
    private final boolean bankChecked;
    private final Map<Integer, Long> equivalentInventory, equivalentBank, equivalentWorn;

    GearSmithOwnership(ItemContainer inventory, ItemContainer bank, ItemContainer worn)
    {
        this.inventory = quantities(inventory);
        this.bank = quantities(bank);
        this.worn = quantities(worn);
        inventoryChecked = inventory != null;
        bankChecked = bank != null;
        equivalentInventory = Map.of();
        equivalentBank = Map.of();
        equivalentWorn = Map.of();
    }

    private GearSmithOwnership(GearSmithOwnership original, GearSmithVariants variants)
    {
        inventory = original.inventory;
        bank = original.bank;
        worn = original.worn;
        inventoryChecked = original.inventoryChecked;
        bankChecked = original.bankChecked;
        equivalentInventory = equivalents(inventory, variants);
        equivalentBank = equivalents(bank, variants);
        equivalentWorn = equivalents(worn, variants);
    }

    GearSmithOwnership withVariants(GearSmithVariants variants)
    {
        return new GearSmithOwnership(this, variants);
    }

    private static Map<Integer,Long> equivalents(Map<Integer,Long> items,
            GearSmithVariants variants)
    {
        Map<Integer,Long> out = new HashMap<>();
        // Stable source labels when more than one variant exists.
        items.keySet().stream().sorted().forEach(id -> {
            int base = variants.base(id);
            if (id != base)
            {
                out.merge(base, items.get(id), Long::sum);
            }
        });
        return Map.copyOf(out);
    }

    private static Map<Integer, Long> quantities(ItemContainer container)
    {
        Map<Integer, Long> result = new HashMap<>();
        if (container != null)
        {
            for (Item item : container.getItems())
            {
                if (item != null && item.getId() > 0 && item.getQuantity() > 0)
                {
                    result.merge(item.getId(), (long) item.getQuantity(), Long::sum);
                }
            }
        }
        return Map.copyOf(result);
    }

    long exactQuantity(int id)
    {
        return inventory.getOrDefault(id,0L)+bank.getOrDefault(id,0L)+worn.getOrDefault(id,0L);
    }

    long availableQuantity(int id)
    {
        return exactQuantity(id) + equivalentInventory.getOrDefault(id,0L)
                + equivalentBank.getOrDefault(id,0L) + equivalentWorn.getOrDefault(id,0L);
    }

    boolean sameContents(GearSmithOwnership other)
    {
        return other != null && inventoryChecked == other.inventoryChecked &&
                bankChecked == other.bankChecked && inventory.equals(other.inventory) &&
                bank.equals(other.bank) && worn.equals(other.worn);
    }

    String source(int id, int amount)
    {
        long i = inventory.getOrDefault(id, 0L);
        long b = bank.getOrDefault(id, 0L);
        long w = worn.getOrDefault(id, 0L);
        if (i >= amount) return "Inventory";
        if (b >= amount) return "Open bank";
        if (w >= amount) return "Equipped";
        if (i + b + w >= amount) return "Checked item containers combined";
        long vi=equivalentInventory.getOrDefault(id,0L), vb=equivalentBank.getOrDefault(id,0L),
                vw=equivalentWorn.getOrDefault(id,0L);
        String label = " (verified equivalent variant)";
        if (i + vi >= amount) return "Inventory" + label;
        if (b + vb >= amount) return "Open bank" + label;
        if (w + vw >= amount) return "Equipped" + label;
        if (i + b + w + vi + vb + vw >= amount) return "Checked item containers combined" + label;
        return null;
    }

    String summary()
    {
        return "Ownership: " + (inventoryChecked ? "Inventory checked" : "Inventory unavailable")
                + "; " + (bankChecked ? "open bank checked" : "bank not checked (open it and Analyze)")
                + ". Exact IDs and verified same-stat variants only. Items not seen may still be owned elsewhere.";
    }
}
