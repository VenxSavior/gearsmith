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
                    .thenComparing(Comparator.comparingDouble((Upgrade u) -> u.gain).reversed())
                    .thenComparingLong(u -> u.price)
                    .thenComparingInt(u -> u.entry.itemId);

    // Strength of the upgrade comes first; price breaks equal-gain ties.
    // Only candidates with verified eligibility and affordable costs enter
    // this selection. Value ordering is used separately across slots.
    private static final Comparator<Upgrade> BEST_ORDER =
            Comparator.comparingDouble((Upgrade u) -> u.gain).reversed()
                    .thenComparingLong(u -> u.price)
                    .thenComparingInt(u -> u.entry.itemId);

    private final GearSmithPlayerProfile profile;
    private final ItemManager itemManager;
    private final GearSmithOwnership originalOwnership;
    private GearSmithOwnership ownership;
    private GearSmithVariants variants;
    private int missingStats, conflictingEntries;
    private boolean atlatl;
    private final List<String> catalogConflicts = new ArrayList<>();

    boolean hasUnavailableCatalogData() { return missingStats > 0; }

    public GearSmithUpgradeEngine(
            GearSmithPlayerProfile profile, ItemManager itemManager)
    {
        this(profile, itemManager, new GearSmithOwnership(null, null, null));
    }

    GearSmithUpgradeEngine(GearSmithPlayerProfile profile, ItemManager itemManager,
                           GearSmithOwnership ownership)
    {
        this.profile = profile;
        this.itemManager = itemManager;
        this.originalOwnership = ownership;
    }

    public String recommendEquipment(ItemContainer equipment, long budget)
    {
        return recommendEquipment(equipment, budget, GearSmithCombatStyle.SLASH);
    }

    public String recommendEquipment(ItemContainer equipment, long budget,
                                     GearSmithCombatStyle style)
    {
        return analyzeEquipment(equipment, budget, style).text;
    }

    GearSmithAnalysis analyzeEquipment(ItemContainer equipment, long budget,
                                       GearSmithCombatStyle style)
    {
        return analyzeEquipment(equipment, budget, style, true);
    }

    GearSmithAnalysis analyzeEquipment(ItemContainer equipment, long budget,
                                       GearSmithCombatStyle style, boolean preserveSets)
    {
        return analyzeEquipment(equipment, budget, style, preserveSets, false);
    }

    GearSmithAnalysis analyzeEquipment(ItemContainer equipment, long budget,
                                       GearSmithCombatStyle style, boolean preserveSets, boolean nextTier)
    {
        return analyzeEquipment(equipment, budget, style, preserveSets, nextTier, GearSmithPriority.BALANCED);
    }

    GearSmithAnalysis analyzeEquipment(ItemContainer equipment, long budget, GearSmithCombatStyle style,
                                       boolean preserveSets, boolean nextTier, GearSmithPriority priority)
    {
        if (budget < 0 || priority == null) throw new IllegalArgumentException("Invalid analysis options");
        missingStats = 0;
        conflictingEntries = 0;
        catalogConflicts.clear();
        variants = new GearSmithVariants(itemManager,profile.isMembersWorld());
        ownership = originalOwnership.withVariants(variants);
        boolean ironman = GearSmithIronmanRoutes.isIronman(profile);
        GearSmithSetProtection sets = GearSmithSetProtection.detect(equipment, itemManager);
        String setSummary = sets.summary(preserveSets);
        StringBuilder result = new StringBuilder();
        result.append(nextTier ? "NEXT TIER UPGRADES\n\n" : "BEST AVAILABLE UPGRADES\n\n");
        result.append("Player: ").append(profile.getUsername()).append("\n");
        result.append("Style: ").append(style).append("\n");
        result.append("Priority: ").append(priority).append("\n");
        result.append("Total upgrade budget: ").append(
                budget == Long.MAX_VALUE ? "Unlimited" : gp(budget))
                .append("\n\n");

        int notesStart = result.length();
        result.append(ownership.summary()).append("\n\n");
        if (!setSummary.isEmpty())
        {
            result.append(setSummary).append("\n\n");
        }

        if (profile.isRestrictedWorld()) result.append("Restricted world: normal-game recommendation cards and acquisition goals are disabled; readiness notes are reference only.\n\n");

        if (ironman)
        {
            result.append("Ironman mode: immediate upgrades require verified ownership. ")
                    .append("Unowned improvements are acquisition goals, never GE purchases. ")
                    .append("Group storage, shop stock, drops and materials are not verified.\n\n");
        }

        Item weapon = equipment.getItem(
                EquipmentInventorySlot.WEAPON.getSlotIdx());
        boolean hasWeapon = weapon != null && weapon.getId() > 0;
        GearSmithEquipmentCatalog.Entry wornWeapon = hasWeapon
                ? variants.entry(weapon.getId()) : null;
        boolean matchingWeapon = !hasWeapon ||
                (wornWeapon != null && wornWeapon.supports(style));
        Item ammo = equipment.getItem(EquipmentInventorySlot.AMMO.getSlotIdx());
        Item shield = equipment.getItem(EquipmentInventorySlot.SHIELD.getSlotIdx());
        boolean hasAmmo = ammo != null && ammo.getId() > 0;
        boolean hasShield = shield != null && shield.getId() > 0;
        ItemEquipmentStats wornWeaponStats = hasWeapon ? stats(weapon.getId()) : null;
        boolean wornTwoHanded = hasWeapon && GearSmithMeleeHands.isTwoHanded(variants.base(weapon.getId()), wornWeaponStats);
        ItemEquipmentStats offhandStats = hasShield ? stats(shield.getId()) : null;
        int weaponId = hasWeapon ? variants.base(weapon.getId()) : -1;
        if (hasWeapon && weaponId != weapon.getId())
            result.append("Recognized equipped variant: ").append(name(weapon.getId())).append(" → ").append(name(weaponId)).append("\n\n");
        atlatl = style == GearSmithCombatStyle.RANGED && weaponId == 29000;
        if (atlatl)
            result.append("Eclipse atlatl: ranged accuracy and melee strength are compared. ")
                    .append(nextTier ? "Next tier uses ranged catalog tiers. " : "Best available also checks melee armour. ")
                    .append("Weapon, darts and burn effects are not scored.\n\n");
        int ammoId = hasAmmo ? ammo.getId() : -1;
        String expansionNote = hasWeapon ? GearSmithExpansion.weaponNote(weaponId, name(weapon.getId())) : "";
        if (hasWeapon && GearSmithRestrictedGear.blocked(weapon.getId(),name(weapon.getId())))
            expansionNote = GearSmithRestrictedGear.excludedByPolicy(weapon.getId(),name(weapon.getId()))
                    ? "Third Age gear is excluded by catalog policy; standard weapon and ammunition comparisons disabled."
                    : "Restricted or unverified weapon ID; standard upgrade comparisons disabled.";
        GearSmithChargedWeapons charged = new GearSmithChargedWeapons(itemManager, profile, ownership);
        boolean selfAmmo = charged.kind(weaponId) != GearSmithChargedWeapons.Kind.NONE;
        GearSmithMagicReadiness magic = new GearSmithMagicReadiness(itemManager, profile, ownership);
        GearSmithMagicReadiness.Kind magicKind = magic.kind(weaponId);
        boolean specialMagic = magicKind != null && style == GearSmithCombatStyle.MAGIC;
        boolean specialistWeapon = GearSmithSpecialistGear.advisory(weaponId) || (!expansionNote.isEmpty() && !specialMagic);
        String weaponReadiness = style == GearSmithCombatStyle.RANGED
                ? charged.readiness(weaponId)
                : style == GearSmithCombatStyle.MAGIC ? magic.readiness(weaponId) : "";
        if (style.isMelee() && hasWeapon)
        {
            weaponReadiness = GearSmithMeleeHands.readiness(weaponId, name(weaponId), itemManager, profile);
        }
        if (specialistWeapon)
        {
            if (expansionNote.isEmpty()) weaponReadiness = GearSmithSpecialistGear.readiness(weaponId, profile);
            else if (!name(weaponId).toLowerCase(Locale.ROOT).contains("scythe of vitur") || weaponReadiness.isEmpty())
                weaponReadiness = expansionNote;
            if (GearSmithAmmoCompatibility.advancedWeapon(weaponId))
                weaponReadiness += "\nEquipped ammunition: " + (hasAmmo ?
                        (GearSmithAmmoCompatibility.canFire(weaponId, ammoId) ? "recognized family; check ammo requirements" :
                                "not a recognized compatible ammo ID") : "empty") + ".";
            result.append("Specialist weapon: weapon and ammunition swaps are not scored.\n\n");
        }
        String specialistNotes = GearSmithSpecialistGear.ownedNotes(ownership, profile, weaponId) + GearSmithExpansion.ownedNotes(ownership, weaponId);
        if (!specialistNotes.isEmpty()) result.append(specialistNotes).append("\n");
        result.append(GearSmithV17Gear.describe(equipment, ownership));
        if (ironman && !weaponReadiness.isEmpty())
        {
            weaponReadiness = "Ironman: GE figures below are reference values only, not purchase recommendations.\n\n" + weaponReadiness;
        }
        boolean crossbow = GearSmithAmmoCompatibility.isCrossbow(weaponId);
        boolean knownAmmo = !hasAmmo || GearSmithAmmoCompatibility.knownAmmo(ammoId);
        boolean rangedWeapon = hasWeapon && wornWeapon != null &&
                GearSmithAmmoCompatibility.maxAmmoTier(weaponId) > 0;
        boolean usableRangedWeapon = rangedWeapon &&
                equipBlockers(wornWeapon, weaponId).isEmpty() &&
                variants.catalogConflict(wornWeapon, wornWeaponStats) == null;
        boolean preserveAmmo = hasAmmo && (GearSmithAmmoCompatibility.preserveAmmo(ammoId) || GearSmithExpansion.specialAmmo(ammoId));
        boolean blessingSafe = priority == GearSmithPriority.PRAYER
                && (!hasAmmo || GearSmithAmmoCompatibility.isBlessing(ammoId))
                && ((style != GearSmithCombatStyle.RANGED && !specialistWeapon && matchingWeapon
                     && (!hasWeapon || wornWeapon.supports(style) && !wornWeapon.supports(GearSmithCombatStyle.RANGED)))
                    || (style == GearSmithCombatStyle.RANGED && selfAmmo));
        boolean ammoSafe = !specialistWeapon && style == GearSmithCombatStyle.RANGED && usableRangedWeapon &&
                knownAmmo && !preserveAmmo;
        boolean ammoUsable = hasAmmo && usableRangedWeapon && knownAmmo &&
                GearSmithAmmoCompatibility.canFire(weaponId, ammoId) &&
                GearSmithAmmoCompatibility.canEquipAmmo(ammoId, profile);
        // Do not suggest an offhand for a two-handed bow or unknown weapon.
        // With no ranged weapon equipped, defer shield recommendations until
        // an eligible crossbow is actually equipped.
        boolean shieldSafe = style == GearSmithCombatStyle.RANGED
                ? crossbow && usableRangedWeapon && !wornTwoHanded
                : specialMagic ? !wornTwoHanded && magic.offhandSafe(weaponId)
                : (!hasWeapon || (!wornTwoHanded && !selfAmmo && magicKind == null && matchingWeapon &&
                        wornWeapon != null && variants.catalogConflict(wornWeapon, wornWeaponStats) == null &&
                        equipBlockers(wornWeapon, weaponId).isEmpty() &&
                        GearSmithAmmoCompatibility.maxArrowTier(weaponId) == 0));
        String emptyFamily = hasAmmo && (ammoId == 10158 || ammoId == 10159) ? "HUNTER_CROSSBOW" :
                hasAmmo && (ammoId == 28872 || ammoId == 28878) ? "SUNLIGHT_CROSSBOW" :
                hasAmmo && ammoId == 8882 ? "BONE_CROSSBOW" :
                (hasAmmo && GearSmithAmmoCompatibility.boltTier(ammoId) > 0 || hasShield)
                        ? "CROSSBOW" : "SHORTBOW";
        String rangedName = crossbow || (!hasWeapon && !"SHORTBOW".equals(emptyFamily))
                ? "crossbow" : "bow";

        if (!specialistWeapon && !matchingWeapon && !(selfAmmo && style == GearSmithCombatStyle.RANGED) && !specialMagic)
        {
            result.append("Weapon is not in the selected style's supported path. ")
                    .append("Equip a supported weapon or empty the slot to analyze it.\n\n");
        }

        if (specialMagic)
        {
            result.append("Specialist magic weapon: see Weapon readiness for charge and spell costs. ")
                  .append("Weapon swaps are not scored.\n\n");
        }

        if (style == GearSmithCombatStyle.RANGED && selfAmmo)
        {
            result.append("Self-ammunition weapon: see Weapon readiness. External ammo and shield upgrades skipped.\n\n");
        }
        else if (style == GearSmithCombatStyle.RANGED && !specialistWeapon)
        {
            result.append("Ammo budget: ")
                    .append(GearSmithAmmoCompatibility.PURCHASE_QUANTITY)
                    .append(" ").append(rangedName.equals("crossbow") ? "bolts" : "arrows")
                    .append(" per purchase. Recommendations use the currently equipped ")
                    .append(rangedName).append(".\n");
            if (!hasWeapon)
            {
                result.append("Equip a supported ").append(rangedName)
                        .append(" first to analyze ammunition.\n");
            }
            else if (!usableRangedWeapon)
            {
                result.append("Ammunition requires an eligible supported bow or crossbow.\n");
            }
            if (!knownAmmo)
            {
                result.append("Equipped ammunition is not in the supported ammo catalog. ")
                        .append(crossbow ? "Crossbow" : "Bow").append(" and ammo upgrades are skipped.\n");
            }
            else if (preserveAmmo)
            {
                result.append(ammoUsable
                        ? "Keep equipped special-effect bolts: effects are not scored. "
                        : "Special-effect bolts are not usable with the current weapon or account. ")
                        .append("Weapon changes must preserve their compatibility; no ammo substitution is priced.\n");
            }
            else if (hasAmmo && ammoSafe && !ammoUsable)
            {
                result.append("Equipped ").append(GearSmithAmmoCompatibility.ammoNoun(ammoId))
                        .append("s cannot be used with this ").append(rangedName)
                        .append(" or account. Ammo comparison treats them as unusable.\n");
            }
            if (weaponId == 8880)
            {
                result.append("Bone crossbow uses a separate speed family. Equip a standard crossbow to analyze that progression.\n");
            }
            if (hasShield && !hasWeapon && hasAmmo && GearSmithAmmoCompatibility.arrowTier(ammoId) > 0)
            {
                result.append("Remove the shield or arrows to choose a compatible weapon.\n");
            }
            result.append("\n");
        }

        result.append(GearSmithVoidRewards.describe(profile, ownership, style));
        result.append(GearSmithSlayerRewards.describe(profile, ownership, equipment, itemManager, style));
        if (style.isMelee())
        {
            result.append("Weapon compatibility: two-handed changes compare against worn weapon plus offhand. "
                    + "The shared budget chooses a compatible loadout. Different attack speeds are not ranked.\n");
            if (wornTwoHanded)
                result.append("Offhand unavailable with current two-handed weapon. If switching to one-handed, reanalyze after equipping to find a shield.\n");
            result.append("\n");
        }
        String notes = result.substring(notesStart).trim();
        List<GearSmithAnalysis.Card> cards = new ArrayList<>();
        List<GearSmithAnalysis.Goal> activityCards = new ArrayList<>();

        Map<EquipmentInventorySlot, List<Upgrade>> paths =
                new EnumMap<>(EquipmentInventorySlot.class);

        Map<EquipmentInventorySlot, List<Upgrade>> goals = new EnumMap<>(EquipmentInventorySlot.class);

        for (GearSmithEquipmentCatalog.Entry entry : GearSmithEquipmentCatalog.ITEMS)
        {
            if (profile.isRestrictedWorld() || GearSmithRestrictedGear.blocked(entry.itemId,null) || GearSmithSpecialistGear.advisory(entry.itemId) || GearSmithExpansion.advisory(entry.itemId) ||
                    GearSmithV17Gear.advisory(entry.itemId) ||
                    (preserveSets && GearSmithV17Gear.protects(equipment.getItem(entry.slot.getSlotIdx()))) ||
                    (entry.slot == EquipmentInventorySlot.RING && equipment.getItem(entry.slot.getSlotIdx()) != null &&
                     GearSmithSpecialistGear.protectedRing(equipment.getItem(entry.slot.getSlotIdx()).getId())) ||
                    (preserveSets && sets.protects(entry.slot)) || !supportsCandidate(entry, style, nextTier))
            {
                continue;
            }
            // Same-style melee weapon changes still require equal attack speed.
            // The two-handed branch handles mutually exclusive offhand purchases.
            if (entry.slot == EquipmentInventorySlot.WEAPON &&
                    (specialistWeapon || !matchingWeapon || specialMagic || (hasWeapon &&
                            !style.isMelee() &&
                            !entry.weaponFamily.equals(wornWeapon.weaponFamily))))
            {
                continue;
            }
            if (style == GearSmithCombatStyle.RANGED &&
                    entry.slot == EquipmentInventorySlot.WEAPON)
            {
                // Preserve family, speed (checked in evaluate), and every
                // available ammo tier of the current weapon. This guarantees
                // the shared budget plan's ammo and weapon still work together.
                if (!knownAmmo || (!hasWeapon && !emptyFamily.equals(entry.weaponFamily)) ||
                        (hasShield && !GearSmithAmmoCompatibility.isCrossbow(entry.itemId)) ||
                        (rangedWeapon && GearSmithAmmoCompatibility.maxAmmoTier(entry.itemId) <
                                GearSmithAmmoCompatibility.maxAmmoTier(weaponId)) ||
                        (hasAmmo && (!GearSmithAmmoCompatibility.canFire(entry.itemId, ammoId) ||
                                !GearSmithAmmoCompatibility.canEquipAmmo(ammoId, profile))))
                {
                    continue;
                }
            }
            if (entry.slot == EquipmentInventorySlot.AMMO &&
                    (GearSmithAmmoCompatibility.isBlessing(entry.itemId) ? !blessingSafe :
                        !ammoSafe || !GearSmithAmmoCompatibility.canFire(weaponId, entry.itemId)))
            {
                continue;
            }
            if (entry.slot == EquipmentInventorySlot.SHIELD && !shieldSafe)
            {
                continue;
            }

            Item equipped = equipment.getItem(entry.slot.getSlotIdx());
            Upgrade upgrade = evaluate(entry, equipped, budget, style,
                    entry.slot == EquipmentInventorySlot.AMMO && hasAmmo && !ammoUsable && !GearSmithAmmoCompatibility.isBlessing(entry.itemId) && !GearSmithAmmoCompatibility.isBlessing(ammoId),
                    shield, offhandStats, weaponId, priority);

            if (upgrade != null && !(upgrade.removesShield && preserveSets && (GearSmithV17Gear.protects(shield) || sets.protects(EquipmentInventorySlot.SHIELD))))
            {
                // Unseen activity rewards never enter the affordable pool.
                Map<EquipmentInventorySlot, List<Upgrade>> destination =
                        upgrade.activity != null && upgrade.ownedSource == null ? goals : paths;
                destination.computeIfAbsent(entry.slot, slot -> new ArrayList<>()).add(upgrade);
            }
        }

        if (missingStats > 0 || conflictingEntries > 0)
        {
            String audit = "Catalog data skipped: " + missingStats + " unavailable, " +
                    conflictingEntries + " conflicting equipment records. Reanalyze when data is ready.";
            if (!catalogConflicts.isEmpty()) audit += "\nFirst conflicts: " + String.join("; ", catalogConflicts);
            notes += "\n\n" + audit;
            result.append(audit).append("\n\n");
        }

        Map<EquipmentInventorySlot, String> tierNotes = new EnumMap<>(EquipmentInventorySlot.class);
        if (nextTier)
        {
            restrictToNextTier(equipment, style, hasAmmo && !ammoUsable && !GearSmithAmmoCompatibility.isBlessing(ammoId), paths, goals, tierNotes);
            String policy = "Next tier mode: closest higher eligible catalog tier per slot. "
                    + "No tier skipping for price; same-tier sidegrades are omitted. "
                    + "If no eligible tier is known, report blockers for the closest locked tier.";
            notes += "\n\n" + policy;
            result.append(policy).append("\n\n");
        }

        // Retain all eligible alternatives so a cheaper per-slot choice
        // can enable greater aggregate improvements elsewhere.
        GearSmithBudgetOptimizer.Plan<Upgrade> plan = optimizeHands(paths, budget, false);
        boolean hasTwoHandedOption = paths.getOrDefault(EquipmentInventorySlot.WEAPON, List.of())
                .stream().anyMatch(u -> u.twoHanded && u.category() == AFFORDABLE);
        if (hasTwoHandedOption)
        {
            GearSmithBudgetOptimizer.Plan<Upgrade> alternative = optimizeHands(paths, budget, true);
            if (alternative.score > plan.score ||
                    (alternative.score == plan.score && alternative.cost < plan.cost))
                plan = alternative;
        }
        boolean selectedTwoHanded = plan.items.stream().anyMatch(u -> u.twoHanded);
        Map<EquipmentInventorySlot, Upgrade> winners =
                new EnumMap<>(EquipmentInventorySlot.class);
        for (Upgrade upgrade : plan.items)
        {
            winners.put(upgrade.entry.slot, upgrade);
        }
        result.append("PLAN SUMMARY\n")
                .append("Recommended slots: ").append(plan.items.size()).append("\n")
                .append("Estimated additional spend: ").append(gp(plan.cost)).append("\n")
                .append("Remaining budget: ")
                .append(budget == Long.MAX_VALUE ? "Unlimited" : gp(budget - plan.cost))
                .append("\n")
                .append(String.format(Locale.US, "Total improvement score: %,.1f\n\n",
                        (double) plan.score / GearSmithBudgetOptimizer.SCORE_SCALE));
        List<Upgrade> bestAvailable = new ArrayList<>(plan.items);
        bestAvailable.sort(ironman ? BEST_ORDER : VALUE_ORDER);

        if (bestAvailable.isEmpty())
        {
            result.append("No verified eligible upgrades within budget in the current catalog.\n\n");
        }

        boolean first = true;
        for (Upgrade upgrade : bestAvailable)
        {
            result.append(upgrade.entry.slot.name());
            if (first && upgrade.category() == AFFORDABLE)
            {
                result.append(ironman ? " - BEST OWNED IMPROVEMENT" : " - BEST VALUE");
            }
            result.append("\n");
            StringBuilder details = new StringBuilder();
            appendUpgrade(details, upgrade, style, nextTier, atlatl);
            result.append(details);
            Item worn = equipment.getItem(upgrade.entry.slot.getSlotIdx());
            List<GearSmithAnalysis.Delta> deltas = new ArrayList<>();
            deltas.add(new GearSmithAnalysis.Delta(style.attackLabel(),
                    style.attack(upgrade.bonuses) - style.attack(upgrade.current)));
            deltas.add(new GearSmithAnalysis.Delta(powerLabel(style, atlatl),
                    power(upgrade.bonuses, style, atlatl) - power(upgrade.current, style, atlatl)));
            deltas.add(new GearSmithAnalysis.Delta("Stab defence", upgrade.bonuses.getDstab() - upgrade.current.getDstab()));
            deltas.add(new GearSmithAnalysis.Delta("Slash defence", upgrade.bonuses.getDslash() - upgrade.current.getDslash()));
            deltas.add(new GearSmithAnalysis.Delta("Crush defence", upgrade.bonuses.getDcrush() - upgrade.current.getDcrush()));
            deltas.add(new GearSmithAnalysis.Delta("Magic defence", upgrade.bonuses.getDmagic() - upgrade.current.getDmagic()));
            deltas.add(new GearSmithAnalysis.Delta("Ranged defence", upgrade.bonuses.getDrange() - upgrade.current.getDrange()));
            int prayerDelta = upgrade.bonuses.getPrayer() - upgrade.current.getPrayer();
            if (prayerDelta != 0) deltas.add(new GearSmithAnalysis.Delta(priority == GearSmithPriority.PRAYER ? "Prayer" : "Prayer (not scored)", prayerDelta));
            cards.add(new GearSmithAnalysis.Card(upgrade.entry.slot,
                    worn == null ? -1 : worn.getId(), upgrade.entry.itemId,
                    upgrade.currentName, upgrade.itemName + (upgrade.twoHanded ? " (two-handed)" : ""), upgrade.price,
                    upgrade.ownedSource != null ? upgrade.quantity : upgrade.purchaseQuantity, upgrade.ownedSource, first, deltas, details.toString()));
            result.append("\n--------------------\n\n");
            first = false;
        }

        // One compact goal per applicable slot; do not displace an available
        // upgrade or claim an unseen reward has not been earned.
        boolean goalHeading = false;
        {
            for (Map.Entry<EquipmentInventorySlot, List<Upgrade>> path : goals.entrySet())
            {
                if (selectedTwoHanded && path.getKey() == EquipmentInventorySlot.SHIELD) continue;
                Upgrade winner = winners.get(path.getKey());
                Upgrade goal = path.getValue().stream()
                        .filter(u -> (profile.isMembersWorld() || !u.entry.members) &&
                                (winner == null || u.gain > winner.gain))
                        .min(Comparator.comparing((Upgrade u) -> !u.missing.isEmpty())
                                .thenComparingInt(u -> u.activity.order)
                                .thenComparingInt(u -> GearSmithActivityRewards.isGuildDefender(u.entry.itemId)
                                        ? u.missing.size() : 0)
                                .thenComparing(BEST_ORDER))
                        .orElse(null);
                if (goal == null) continue;
                if (!goalHeading)
                {
                    result.append(ironman ? "ACQUISITION GOALS (not immediate upgrades)\n\n"
                            : "ACTIVITY GOALS (not immediate upgrades)\n\n");
                    goalHeading = true;
                }
                int goalStart = result.length();
                result.append(goal.entry.slot.name()).append(": ").append(goal.itemName)
                        .append("\nOwnership unverified. ").append(goal.activity.route).append("\n");
                if (goal.twoHanded)
                    result.append("Two-handed alternative: replaces offhand; not part of the current plan.\n");
                if (!goal.missing.isEmpty())
                {
                    result.append("Requires: ").append(String.join(", ", goal.missing)).append("\n");
                }
                if (ironman)
                {
                    result.append("Route, materials, stock and access may need further checks. ");
                }
                result.append("Acquisition cost/time not included.\n\n");
                activityCards.add(new GearSmithAnalysis.Goal(goal.entry.slot, goal.entry.itemId,
                        goal.itemName, !goal.missing.isEmpty(), result.substring(goalStart).trim()));
            }
        }

        result.append("OTHER EQUIPMENT SLOTS\n");
        int otherStart = result.length();
        EquipmentInventorySlot[] slots = {
                EquipmentInventorySlot.HEAD,
                EquipmentInventorySlot.CAPE,
                EquipmentInventorySlot.AMULET,
                EquipmentInventorySlot.WEAPON,
                EquipmentInventorySlot.BODY,
                EquipmentInventorySlot.SHIELD,
                EquipmentInventorySlot.LEGS,
                EquipmentInventorySlot.GLOVES,
                EquipmentInventorySlot.BOOTS,
                EquipmentInventorySlot.RING,
                EquipmentInventorySlot.AMMO
        };

        // Explain missing recommendations without implying that the player
        // already owns the best possible item.
        for (EquipmentInventorySlot slot : slots)
        {
            if (winners.containsKey(slot))
            {
                continue;
            }

            boolean catalogued = GearSmithEquipmentCatalog.ITEMS.stream()
                    .anyMatch(entry -> entry.slot == slot && supportsCandidate(entry, style, nextTier) &&
                        (!GearSmithAmmoCompatibility.isBlessing(entry.itemId) || priority == GearSmithPriority.PRAYER));

            result.append(slot.name()).append(": ");
            if (preserveSets && GearSmithV17Gear.protects(equipment.getItem(slot.getSlotIdx())))
            {
                result.append("Protected specialist equipment; effects not scored");
            }
            else if (preserveSets && sets.protects(slot))
            {
                result.append("Protected: ").append(sets.reason(slot));
            }
            else if (slot == EquipmentInventorySlot.SHIELD && (selectedTwoHanded || wornTwoHanded))
            {
                result.append(selectedTwoHanded ? "Reserved for recommended two-handed weapon; remove offhand" :
                        "Current two-handed weapon occupies both hands");
            }
            else if (!catalogued)
            {
                result.append("Not in selected style catalog");
            }
            else if (specialistWeapon && (slot == EquipmentInventorySlot.WEAPON || slot == EquipmentInventorySlot.AMMO))
            {
                result.append("Specialist weapon: see readiness");
            }
            else if (slot == EquipmentInventorySlot.RING && equipment.getItem(slot.getSlotIdx()) != null &&
                    GearSmithSpecialistGear.protectedRing(equipment.getItem(slot.getSlotIdx()).getId()))
            {
                result.append("Retained specialist ring; passive effect not scored");
            }
            else if (slot == EquipmentInventorySlot.AMMO && !ammoSafe && !blessingSafe)
            {
                result.append(selfAmmo ? "Weapon uses internal ammunition or charges" :
                        !knownAmmo ? "Equipped ammo not supported" :
                        preserveAmmo ? "Special-effect bolts retained" :
                                "Equip an eligible supported " + rangedName);
            }
            else if ((slot == EquipmentInventorySlot.WEAPON &&
                    (!matchingWeapon || (style == GearSmithCombatStyle.RANGED && !knownAmmo))) ||
                    (slot == EquipmentInventorySlot.SHIELD && !shieldSafe))
            {
                result.append(specialMagic ? (slot == EquipmentInventorySlot.WEAPON ? "See weapon readiness" :
                        magicKind.twoHanded ? "Two-handed weapon" : "Weapon requirements not met") :
                        selfAmmo ? (slot == EquipmentInventorySlot.WEAPON ? "See weapon readiness" : "Two-handed weapon") :
                        slot == EquipmentInventorySlot.SHIELD && style == GearSmithCombatStyle.RANGED
                        ? "Equip an eligible supported one-handed crossbow"
                        : "Weapon compatibility not supported");
            }
            else if (nextTier && tierNotes.containsKey(slot))
            {
                result.append(tierNotes.get(slot));
            }
            else if (!paths.containsKey(slot) && goals.containsKey(slot) && goals.get(slot).stream()
                    .anyMatch(u -> profile.isMembersWorld() || !u.entry.members))
            {
                result.append(ironman ? "See acquisition goal; ownership unverified" : "See activity goal; ownership unverified");
            }
            else if (paths.containsKey(slot))
            {
                List<Upgrade> available = paths.get(slot);
                long cheapest = available.stream().filter(u -> u.category() == AFFORDABLE)
                        .mapToLong(u -> u.price).min().orElse(-1L);
                if (cheapest >= 0)
                {
                    result.append("Not selected by shared budget allocation (from ")
                            .append(gp(cheapest)).append(")");
                }
                else
                {
                    appendUnavailable(result, available);
                }
                if (nextTier)
                {
                    available.stream().min(Comparator.comparingInt(Upgrade::category)
                            .thenComparingLong(u -> u.price > 0 ? u.price : Long.MAX_VALUE)
                            .thenComparing(BEST_ORDER)).ifPresent(u ->
                            result.append(" — next tier example: ").append(u.itemName));
                }
            }
            else
            {
                result.append(nextTier ? "No verified higher-tier improvement" : "No verified stat improvement");
            }
            result.append("\n");
        }

        String otherSlots = result.substring(otherStart).trim();
        int explanationStart = result.length();
        if (ironman)
        {
            result.append("\nOnly verified owned equipment and batches of 100 compatible ammo enter the immediate plan. ")
                    .append("Goals prefer documented routes and tracked eligibility. GP figures for readiness are reference values only. ");
        }
        else
        {
            result.append("\nOne overall budget covers recommended gear and tops up compatible ammunition to 100, counting verified owned items. ")
                .append("The plan maximizes the sum of tracked improvement scores ")
                .append("among eligible catalog items; equal scores favour lower total cost. ")
                .append("Best value compares selected upgrades by GP per improvement point. ");
        }
        if (nextTier)
            result.append("Tier order uses the curated catalog, not a universal OSRS gear ranking. Unknown or off-style worn gear is not assigned a guessed tier. ");
        result.append(priority == GearSmithPriority.PRAYER || priority == GearSmithPriority.DEFENSIVE ? "Selected priority can trade away offensive stats; review red stat changes before purchase. " : "");
        result.append("No sale proceeds, DPS, repair costs or full set effects included. Same-stat variants are recognized when verified. Paid defence-only gains below one point are omitted; owned/free equipment and offensive gains are retained. ")
                .append("Protection preserves recognized equipped combinations and Slayer task gear; whole-set purchases are not compared.");
        return new GearSmithAnalysis(profile.getUsername(), priority == GearSmithPriority.BALANCED ? style.toString() : style + " / " + priority, budget,
                plan.cost, (double) plan.score / GearSmithBudgetOptimizer.SCORE_SCALE,
                notes, cards, activityCards, otherSlots,
                result.substring(explanationStart).trim(),
                result + (weaponReadiness.isEmpty() ? "" : "\n\nWEAPON READINESS\n" + weaponReadiness), weaponReadiness, setSummary, ironman, nextTier);
    }

    /** Limit the unchanged budget optimizer to one progression tier for each slot. */
    private void restrictToNextTier(ItemContainer equipment, GearSmithCombatStyle style,
                                    boolean unusableAmmo,
                                    Map<EquipmentInventorySlot, List<Upgrade>> paths,
                                    Map<EquipmentInventorySlot, List<Upgrade>> goals,
                                    Map<EquipmentInventorySlot, String> tierNotes)
    {
        for (EquipmentInventorySlot slot : EquipmentInventorySlot.values())
        {
            if (!paths.containsKey(slot) && !goals.containsKey(slot)) continue;
            Item worn = equipment.getItem(slot.getSlotIdx());
            int currentTier = 0;
            if (worn != null && worn.getId() > 0 && !(slot == EquipmentInventorySlot.AMMO && unusableAmmo))
            {
                GearSmithEquipmentCatalog.Entry entry = variants.entry(worn.getId());
                if (entry == null || entry.slot != slot || !entry.supports(style))
                {
                    paths.remove(slot);
                    goals.remove(slot);
                    tierNotes.put(slot, "Equipped tier unknown for this style; use Best available");
                    continue;
                }
                currentTier = entry.tier;
            }
            List<Upgrade> candidates = new ArrayList<>(paths.getOrDefault(slot, List.of()));
            candidates.addAll(goals.getOrDefault(slot, List.of()));
            final int baseline = currentTier;
            candidates.removeIf(u -> u.entry.tier <= baseline ||
                    (!profile.isMembersWorld() && u.entry.members));
            int tier = candidates.stream().filter(u -> u.missing.isEmpty())
                    .mapToInt(u -> u.entry.tier).min().orElse(Integer.MAX_VALUE);
            if (tier == Integer.MAX_VALUE)
                tier = candidates.stream().mapToInt(u -> u.entry.tier).min().orElse(Integer.MAX_VALUE);
            final int chosenTier = tier;
            for (Map<EquipmentInventorySlot, List<Upgrade>> pool : List.of(paths, goals))
            {
                List<Upgrade> list = pool.get(slot);
                if (list == null) continue;
                list.removeIf(u -> u.entry.tier != chosenTier ||
                        (!profile.isMembersWorld() && u.entry.members));
                if (list.isEmpty()) pool.remove(slot);
            }
        }
    }

    private static GearSmithBudgetOptimizer.Plan<Upgrade> optimizeHands(
            Map<EquipmentInventorySlot, List<Upgrade>> paths, long budget, boolean twoHanded)
    {
        List<List<GearSmithBudgetOptimizer.Option<Upgrade>>> groups = new ArrayList<>();
        for (Map.Entry<EquipmentInventorySlot,List<Upgrade>> path : paths.entrySet())
        {
            if (twoHanded && path.getKey() == EquipmentInventorySlot.SHIELD) continue;
            List<GearSmithBudgetOptimizer.Option<Upgrade>> group = new ArrayList<>();
            path.getValue().stream().filter(u -> u.category() == AFFORDABLE &&
                    (path.getKey() != EquipmentInventorySlot.WEAPON || u.twoHanded == twoHanded))
                    .sorted(BEST_ORDER).forEach(u ->
                    {
                        long units = GearSmithBudgetOptimizer.scoreUnits(u.gain);
                        if (units > 0) group.add(new GearSmithBudgetOptimizer.Option<>(u,u.price,units));
                    });
            groups.add(group);
        }
        return GearSmithBudgetOptimizer.optimize(groups, budget);
    }

    private Upgrade evaluate(GearSmithEquipmentCatalog.Entry entry,
                             Item equipped, long budget, GearSmithCombatStyle style,
                             boolean unusableAmmo, Item shield, ItemEquipmentStats offhandStats, int wornWeaponId, GearSmithPriority priority)
    {
        boolean empty = equipped == null || equipped.getId() <= 0;
        String currentName = "Empty";
        ItemEquipmentStats current = ItemEquipmentStats.builder().build();

        if (!empty)
        {
            if (!GearSmithAvernic.compatibleUpgrade(variants.base(equipped.getId()), entry.itemId)) return null;
            if (variants.base(equipped.getId()) == entry.itemId && !unusableAmmo)
            {
                return null;
            }

            currentName = name(equipped.getId());
            if (unusableAmmo)
            {
                currentName += " (unusable; effective bonuses 0)";
            }
            else
            {
                current = stats(equipped.getId());
                if (current == null)
                {
                    return null;
                }
            }
        }

        ItemEquipmentStats candidate = stats(entry.itemId);
        String conflict = variants.catalogConflict(entry, candidate);
        if (conflict != null)
        {
            if (candidate == null) missingStats++;
            else
            {
                conflictingEntries++;
                if (catalogConflicts.size() < 5) catalogConflicts.add(entry.itemId + " " + conflict);
            }
            return null;
        }

        if (!empty && entry.slot == EquipmentInventorySlot.WEAPON &&
                candidate.getAspeed() != current.getAspeed())
        {
            return null;
        }

        boolean twoHanded = entry.slot == EquipmentInventorySlot.WEAPON
                && GearSmithMeleeHands.isTwoHanded(entry.itemId, candidate);
        boolean removesShield = twoHanded && shield != null && shield.getId() > 0;
        if (removesShield)
        {
            if (offhandStats == null) return null; // unknown offhand cannot be valued safely
            current = GearSmithMeleeHands.combine(current, offhandStats);
            currentName += " + " + name(shield.getId());
        }
        double gain = priority == GearSmithPriority.BALANCED ? improvement(current, candidate, style, atlatl) : priority.score(current, candidate, style, atlatl);
        // Unlike individual armour improvements, a two-handed swap must pay
        // for any net melee defence lost alongside its offensive gain.
        if (removesShield && gain > 0 && priority == GearSmithPriority.BALANCED)
        {
            double defence = (candidate.getDstab() - current.getDstab()
                    + candidate.getDslash() - current.getDslash()
                    + candidate.getDcrush() - current.getDcrush()) / 3.0;
            gain += Math.min(0, defence);
        }
        if (!Double.isFinite(gain) || gain <= 0)
        {
            return null;
        }

        List<String> missing = equipBlockers(entry, wornWeaponId);

        boolean ironman = GearSmithIronmanRoutes.isIronman(profile);
        long price = entry.fixedCost == null
                ? (ironman || !variants.geTradeable(entry.itemId) ? 0L : variants.price(entry.itemId))
                : entry.fixedCost;

        // Untradeable upgrades have explicit purchase recipes. A missing
        // component price remains unknown; never use an untradeable GE price.
        if (!ironman && entry.itemId == 24271)
        {
            long jaw = variants.price(24268);
            long helm = !empty && equipped.getId() == 10828
                    ? 0L : variants.price(10828);
            price = jaw > 0 && (helm > 0 || (!empty && equipped.getId() == 10828))
                    ? jaw + helm : 0L;
        }
        else if (!ironman && entry.itemId == 10499)
        {
            long steelArrow = variants.price(886);
            long replacementFee = !empty && equipped.getId() == 10498 ? 0L : 999L;
            price = steelArrow > 0 ? steelArrow * 75L + replacementFee : 0L;
        }

        // Barrows gloves are discounted after claiming the Elite
        // Lumbridge & Draynor diary reward. Otherwise use the base price.
        if (entry.itemId == 7462 && entry.fixedCost != null &&
                profile.getDiaries().isRewardClaimed(
                        GearSmithDiaryProgress.Region.LUMBRIDGE,
                        GearSmithDiaryProgress.Tier.ELITE))
        {
            price = 104000L;
        }

        int quantity = entry.slot == EquipmentInventorySlot.AMMO && !GearSmithAmmoCompatibility.isBlessing(entry.itemId)
                ? GearSmithAmmoCompatibility.PURCHASE_QUANTITY : 1;
        String ownedSource = ownership.source(entry.itemId, quantity);
        int purchaseQuantity = quantity;
        if (!ironman && quantity > 1 && ownedSource == null)
            purchaseQuantity = (int)Math.max(1, quantity - ownership.availableQuantity(entry.itemId));
        GearSmithActivityRewards.Goal activity = GearSmithActivityRewards.GOALS.get(entry.itemId);
        String recipeNote = "";
        boolean recipeFree = false;
        if (ownedSource == null && GearSmithAvernic.mask(entry.itemId) > 0)
        {
            GearSmithAvernic.Recipe recipe = GearSmithAvernic.recipe(entry.itemId, ownership, variants);
            checkSkill(missing, net.runelite.api.Skill.RUNECRAFT, 60);
            if (recipe != null)
            {
                recipeNote = recipe.details;
                if (ironman && recipe.cost != 0)
                    activity = new GearSmithActivityRewards.Goal(30, recipeNote + " Obtain missing materials yourself.");
                else
                {
                    price = Math.max(0, recipe.cost);
                    recipeFree = recipe.cost == 0;
                }
            }
        }
        if (activity != null && ownedSource == null)
        {
            GearSmithActivityRewards.addAcquisitionBlockers(entry.itemId, profile, missing);
        }
        if (!ironman && ownedSource == null && activity == null && price > 0
                && priority == GearSmithPriority.BALANCED && gain < 1.0 && style.attack(candidate) == style.attack(current)
                && Double.compare(power(candidate, style, atlatl),power(current, style, atlatl)) == 0)
            return null; // don't spend GP for less than one defensive score point
        if (ironman && ownedSource == null && !recipeFree)
        {
            activity = GearSmithIronmanRoutes.goal(entry, profile, price, activity, missing);
        }
        return new Upgrade(entry, currentName, current,
                name(entry.itemId), candidate, ownedSource != null || ironman ? 0L : price * purchaseQuantity,
                budget, gain, new ArrayList<>(new java.util.LinkedHashSet<>(missing)), quantity, purchaseQuantity, ownedSource, activity, twoHanded, removesShield, recipeNote, recipeFree);
    }

    // Report blockers without presenting locked or over-budget gear as an
    // upgrade recommendation. The lowest known cost is useful for saving GP.
    private static void appendUnavailable(StringBuilder result, List<Upgrade> candidates)
    {
        long lowestCost = Long.MAX_VALUE;
        boolean overBudget = false;
        boolean unknownPrice = false;
        for (Upgrade upgrade : candidates)
        {
            if (upgrade.category() == OVER_BUDGET)
            {
                overBudget = true;
                lowestCost = Math.min(lowestCost, upgrade.price);
            }
            else if (upgrade.category() == UNKNOWN_PRICE)
            {
                unknownPrice = true;
            }
        }

        if (overBudget)
        {
            result.append("No eligible improvement within budget (from ")
                    .append(gp(lowestCost)).append(")");
            if (unknownPrice)
            {
                result.append("; other prices unavailable");
            }
        }
        else if (unknownPrice)
        {
            result.append("Eligible improvement price unavailable");
        }
        else
        {
            result.append("No eligible improvement; unmet requirements");
            candidates.stream().min(BEST_ORDER).ifPresent(u ->
                    result.append(" (example: ")
                            .append(String.join(", ", u.missing)).append(")"));
        }
    }

    private static String diaryLabel(GearSmithEquipmentCatalog.Entry entry)
    {
        return entry.diaryRegion.name().replace('_', ' ') + " "
                + entry.diaryTier.name() + " diary";
    }

    List<String> equipBlockers(GearSmithEquipmentCatalog.Entry entry, int wornWeaponId)
    {
        List<String> missing = new ArrayList<>();

        checkSkill(missing, entry.requiredSkill, entry.requiredLevel);
        checkSkill(missing, entry.secondarySkill, entry.secondaryLevel);
        if (GearSmithAvernic.isTreads(entry.itemId))
        {
            checkSkill(missing, net.runelite.api.Skill.MAGIC, 80);
            checkSkill(missing, net.runelite.api.Skill.RANGED, 80);
        }
        // Full Barbarian Training is a conservative unlock. For partial training,
        // a currently wielded hasta/lance proves Smithing; mere bank ownership does not.
        if (GearSmithSpecialistGear.barbarianSmithingRequired(entry.itemId) &&
                !GearSmithSpecialistGear.barbarianSmithingRequired(wornWeaponId) &&
                !profile.isQuestComplete(net.runelite.api.Quest.BARBARIAN_TRAINING))
            missing.add("Barbarian Smithing (finish Barbarian Training or wield a hasta/lance to confirm partial training)");

        // Culinaromancer chest stock depends on the number rescued, not
        // which specific guests are completed. Do not infer Daero training.
        if (entry.itemId >= 7453 && entry.itemId <= 7461)
        {
            int requiredRescues = entry.itemId - 7453;
            if (!profile.isRfdIntroComplete())
                missing.add("Recipe for Disaster introduction (unlock chest)");
            if (profile.getRfdRescues() < requiredRescues)
                missing.add("Rescue " + requiredRescues + " RFD guests (current: "
                        + profile.getRfdRescues() + "/8)");
            if (entry.itemId >= 7460 && !profile.isQuestComplete(net.runelite.api.Quest.RECIPE_FOR_DISASTER))
                missing.add("Daero training not checked; full Recipe for Disaster is the conservative equip unlock");
        }

        // Crystal halberd requires Agility in addition to Attack and Strength.
        if (entry.itemId == 23987)
        {
            checkSkill(missing, net.runelite.api.Skill.AGILITY, 50);
            if (!profile.getDiaries().isRewardClaimed(GearSmithDiaryProgress.Region.WESTERN,
                    GearSmithDiaryProgress.Tier.HARD))
                missing.add("Western Provinces hard diary (completed and reward claimed to verify)");
        }

        // Spirit shields and ancient sceptres have three independent equip requirements.
        if (entry.itemId == 25985 || entry.itemId == 27251)
        {
            checkSkill(missing, net.runelite.api.Skill.PRAYER, 80);
        }

        if (entry.itemId == 29000)
            checkSkill(missing, net.runelite.api.Skill.STRENGTH, 50);

        if (entry.itemId == 22951)
        {
            checkSkill(missing, net.runelite.api.Skill.RANGED, 70);
            checkSkill(missing, net.runelite.api.Skill.SLAYER, 44);
        }

        if (entry.itemId == 12825 || entry.itemId == 12821)
        {
            checkSkill(missing, net.runelite.api.Skill.PRAYER, 70);
        }
        if (entry.itemId == 27624 || entry.itemId == 28260 || entry.itemId == 28262 ||
                entry.itemId == 28264 || entry.itemId == 28266)
        {
            checkSkill(missing, net.runelite.api.Skill.STRENGTH, 60);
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
            else if (entry.itemId == 22003 && entry.requiredQuest == net.runelite.api.Quest.DRAGON_SLAYER_I)
            {
                if (state != QuestState.FINISHED && state != QuestState.IN_PROGRESS)
                    missing.add("Start Dragon Slayer I");
            }
            else if (state != QuestState.FINISHED)
            {
                missing.add(entry.requiredQuest == net.runelite.api.Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE
                        ? "Desert Treasure II completion (individual boss kill not tracked)"
                        : entry.requiredQuest.getName());
            }
        }

        if (entry.isDiaryReward())
        {
            GearSmithDiaryProgress.RewardState state = profile.getDiaries()
                    .getState(entry.diaryRegion, entry.diaryTier);

            if (state == GearSmithDiaryProgress.RewardState.UNKNOWN)
            {
                missing.add(diaryLabel(entry) + " reward (not checked)");
            }
            else if (state == GearSmithDiaryProgress.RewardState.NOT_CLAIMED)
            {
                missing.add("Complete and claim " + diaryLabel(entry) + " reward");
            }
        }

        if (entry.itemId == 22109 && !profile.isQuestComplete(net.runelite.api.Quest.ANIMAL_MAGNETISM))
        {
            missing.add("Animal Magnetism");
        }

        return missing;
    }

    private void checkSkill(List<String> missing, net.runelite.api.Skill skill, int required)
    {
        if (skill == null)
        {
            return;
        }

        int level = profile.getLevel(skill);
        if (level < 0)
        {
            missing.add(skill.name() + " level not checked");
        }
        else if (level < required)
        {
            missing.add(required + " " + skill.name() + " (current: " + level + ")");
        }
    }

    private boolean supportsCandidate(GearSmithEquipmentCatalog.Entry entry, GearSmithCombatStyle style, boolean nextTier)
    {
        if (entry.supports(style)) return true;
        // Atlatl has a nonstandard power stat. Do not treat weapons, ammo or
        // incomparable melee tier numbers as ordinary ranged paths.
        return atlatl && !nextTier && entry.slot != EquipmentInventorySlot.WEAPON &&
                entry.slot != EquipmentInventorySlot.AMMO &&
                (entry.supports(GearSmithCombatStyle.STAB) || entry.supports(GearSmithCombatStyle.SLASH) ||
                        entry.supports(GearSmithCombatStyle.CRUSH));
    }

    static double power(ItemEquipmentStats stats, GearSmithCombatStyle style, boolean atlatl)
    {
        return atlatl && style == GearSmithCombatStyle.RANGED ? stats.getStr() : style.power(stats);
    }

    static String powerLabel(GearSmithCombatStyle style, boolean atlatl)
    {
        return atlatl && style == GearSmithCombatStyle.RANGED ? "Melee strength (atlatl)" : style.powerLabel();
    }

    static double improvement(ItemEquipmentStats from, ItemEquipmentStats to, GearSmithCombatStyle style)
    {
        return improvement(from, to, style, false);
    }

    static double improvement(ItemEquipmentStats from, ItemEquipmentStats to,
                                      GearSmithCombatStyle style, boolean atlatl)
    {
        int attack = style.attack(to) - style.attack(from);
        double power = power(to, style, atlatl) - power(from, style, atlatl);
        int stabDef = to.getDstab() - from.getDstab();
        int slashDef = to.getDslash() - from.getDslash();
        int crushDef = to.getDcrush() - from.getDcrush();

        if (attack < 0 || power < 0 || !Double.isFinite(power))
        {
            return -1;
        }

        int magicDef = to.getDmagic() - from.getDmagic();
        int rangedDef = to.getDrange() - from.getDrange();
        if (attack + power == 0)
        {
            if (Math.min(Math.min(stabDef, slashDef), Math.min(crushDef, Math.min(magicDef, rangedDef))) < 0)
                return -1;
            return (stabDef + slashDef + crushDef + magicDef + rangedDef) / 5.0;
        }

        if (style.isMelee())
        {
            // Offensive changes can justify losing some defence.
            return attack + power + Math.max(0, (stabDef + slashDef + crushDef) / 3.0);
        }

        // Offensive accuracy and power are the priority in ranged/magic.
        // An offensive improvement may trade away defence. Defence-only
        // changes above use all five defensive bonuses.
        int defence = style.styleDefence(to) - style.styleDefence(from);
        return attack + power + Math.max(0, defence) * 0.25;
    }

    private String name(int itemId)
    {
        return variants.name(itemId);
    }

    private ItemEquipmentStats stats(int itemId)
    {
        return variants.stats(itemId);
    }

    private static String gp(long amount)
    {
        return String.format(Locale.US, "%,d GP", amount);
    }

    private static void appendUpgrade(StringBuilder result, Upgrade upgrade,
                                      GearSmithCombatStyle style, boolean nextTier, boolean atlatl)
    {
        if (upgrade.twoHanded)
            result.append(upgrade.removesShield
                    ? "TWO-HANDED: remove offhand; combined weapon/offhand bonuses compared.\n\n"
                    : "TWO-HANDED: offhand unavailable; special attacks and target effects not scored.\n\n");
        result.append("Currently equipped:\n")
                .append(upgrade.currentName).append("\n");

        result.append(nextTier ? "\nNext tier:\n" : "\nBest available:\n")
                .append(upgrade.itemName).append("\n\n")
                .append(style.attackLabel()).append(": ")
                .append(style.attack(upgrade.current))
                .append(" -> ").append(style.attack(upgrade.bonuses)).append("\n")
                .append(powerLabel(style, atlatl)).append(": ")
                .append(String.format(Locale.US, "%.1f", power(upgrade.current, style, atlatl)))
                .append(" -> ")
                .append(String.format(Locale.US, "%.1f", power(upgrade.bonuses, style, atlatl)))
                .append("\n")
                .append("Melee defence (stab/slash/crush):\n")
                .append(upgrade.current.getDstab()).append("/")
                .append(upgrade.current.getDslash()).append("/")
                .append(upgrade.current.getDcrush()).append(" -> ")
                .append(upgrade.bonuses.getDstab()).append("/")
                .append(upgrade.bonuses.getDslash()).append("/")
                .append(upgrade.bonuses.getDcrush()).append("\n");

        result.append("Magic defence: ").append(upgrade.current.getDmagic()).append(" -> ").append(upgrade.bonuses.getDmagic()).append("\n")
                .append("Ranged defence: ").append(upgrade.current.getDrange()).append(" -> ").append(upgrade.bonuses.getDrange()).append("\n");
        result.append("Prayer: ").append(upgrade.current.getPrayer()).append(" -> ").append(upgrade.bonuses.getPrayer()).append("\n\n");

        if (upgrade.entry.isDiaryReward())
        {
            result.append("Source: ").append(diaryLabel(upgrade.entry)).append("\n");
        }

        if (upgrade.entry.itemId == 24271)
        {
            result.append("Obtain: Combine Neitiznot helm and basilisk jaw after speaking to Olaf the Bard.\n");
        }
        else if (upgrade.entry.itemId == 10499)
        {
            result.append("Obtain from Ava: 75 steel arrows and attractor or 999 GP. ")
                    .append("Quest reward may already be owned.\n");
        }
        if (upgrade.entry.itemId == 10498 || upgrade.entry.itemId == 10499)
        {
            result.append("Ammo recovery can be blocked by torso armour; not scored.\n");
        }
        if (upgrade.entry.itemId == 4151)
        {
            result.append("No dedicated Strength-only training style.\n");
        }
        if (upgrade.entry.itemId == 22003)
        {
            result.append("Uncharged ward; Dragon Slayer I must be started. Charge gains and dragonfire effects are not scored.\n");
        }
        if (GearSmithAmmoCompatibility.isCrossbow(upgrade.entry.itemId))
        {
            result.append("Special attacks, bolt effects and monster-specific damage are not scored.\n");
        }
        if (upgrade.entry.requiredQuest == net.runelite.api.Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE)
        {
            result.append("Full quest completion is used as a conservative check; individual boss kills can unlock ancient rings earlier.\n");
        }
        if (upgrade.entry.itemId == 21742 || upgrade.entry.itemId == 27690 ||
                upgrade.entry.itemId == 11037 || upgrade.entry.itemId == 1215 ||
                upgrade.entry.itemId == 11902 || upgrade.entry.itemId == 24417)
        {
            result.append("Special attacks and target-specific effects are not scored.\n");
        }
        if (isBarrowsArmour(upgrade.entry.itemId))
        {
            result.append("Degrades in combat; repair costs and set effects not included.\n");
        }
        if (upgrade.entry.fixedCost != null)
        {
            result.append("Obtain from: ").append(upgrade.entry.acquisitionSource)
                    .append("\n");
        }

        if (!upgrade.recipeNote.isEmpty()) result.append(upgrade.recipeNote).append("\n");
        if (upgrade.ownedSource != null)
        {
            result.append("Owned: ").append(upgrade.ownedSource)
                    .append("\nAdditional purchase cost: 0 GP\n");
        }
        else if (upgrade.recipeFree)
        {
            result.append("Additional component cost: 0 GP (assembly required)\n");
        }
        else if (upgrade.entry.fixedCost != null && upgrade.entry.fixedCost == 0)
        {
            if (upgrade.isFreeReward())
            {
                result.append("Cost: Free reward or reclaim (0 GP)\n")
                        .append("Budget: No GE purchase required\n");
            }
            else
            {
                result.append("Cost: Free after unlocking; unlock costs not estimated\n");
            }
        }
        else
        {
            if (upgrade.quantity > 1 && upgrade.purchaseQuantity < upgrade.quantity)
                result.append("Ammo top-up: ").append(upgrade.quantity - upgrade.purchaseQuantity)
                        .append(" verified owned; buy ").append(upgrade.purchaseQuantity).append(" to reach ")
                        .append(upgrade.quantity).append(".\n");
            if (upgrade.quantity > 1 && upgrade.price > 0)
            {
                result.append("Estimated price per ").append(GearSmithAmmoCompatibility.ammoNoun(upgrade.entry.itemId)).append(": ")
                        .append(gp(upgrade.price / upgrade.purchaseQuantity)).append("\n");
            }
            result.append(upgrade.quantity > 1
                            ?  "Estimated cost (" + upgrade.purchaseQuantity + " " + GearSmithAmmoCompatibility.ammoNoun(upgrade.entry.itemId) + (upgrade.purchaseQuantity == 1 ? "): " : "s): ")
                            : (!upgrade.recipeNote.isEmpty() || upgrade.entry.itemId == 24271 || upgrade.entry.itemId == 10499
                                    ? "Estimated component cost: "
                                    : (upgrade.entry.fixedCost != null ? "Shop price: " : "Estimated GE price: ")))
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
                result.append("Budget: Included in shared plan\n");
            }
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

        result.append(String.format(Locale.US,
                "Improvement score: %,.1f\n", upgrade.gain));
        result.append(String.format(Locale.US,
                "Value: %,.1f GP per improvement point\n", upgrade.valueScore()));
    }

    private static boolean isBarrowsArmour(int id)
    {
        switch (id)
        {
            case 4718: case 4726: case 4747: case 4755:
            case 4708: case 4712: case 4714:
            case 4716: case 4720: case 4722:
            case 4724: case 4728: case 4730:
            case 4732: case 4736: case 4738:
            case 4745: case 4749: case 4751:
            case 4753: case 4757: case 4759:
                return true;
            default:
                return false;
        }
    }

    private static final class Upgrade
    {
        final GearSmithEquipmentCatalog.Entry entry;
        final String currentName;
        final ItemEquipmentStats current;
        final String itemName;
        final ItemEquipmentStats bonuses;
        final long price;
        final long budget;
        final double gain;
        final List<String> missing;
        final int quantity;
        final int purchaseQuantity;
        final String ownedSource;
        final GearSmithActivityRewards.Goal activity;
        final boolean twoHanded;
        final boolean removesShield;
        final String recipeNote;
        final boolean recipeFree;

        Upgrade(GearSmithEquipmentCatalog.Entry entry,
                String currentName, ItemEquipmentStats current,
                String itemName, ItemEquipmentStats bonuses,
                long price, long budget, double gain, List<String> missing, int quantity, int purchaseQuantity,
                String ownedSource, GearSmithActivityRewards.Goal activity, boolean twoHanded, boolean removesShield, String recipeNote, boolean recipeFree)
        {
            this.entry = entry;
            this.currentName = currentName;
            this.current = current;
            this.itemName = itemName;
            this.bonuses = bonuses;
            this.price = price;
            this.budget = budget;
            this.gain = gain;
            this.missing = List.copyOf(missing);
            this.quantity = quantity;
            this.purchaseQuantity = purchaseQuantity;
            this.ownedSource = ownedSource;
            this.activity = activity;
            this.twoHanded = twoHanded;
            this.removesShield = removesShield;
            this.recipeNote = recipeNote;
            this.recipeFree = recipeFree;
        }

        boolean isFreeReward()
        {
            return entry.fixedCost != null && entry.fixedCost == 0 && missing.isEmpty();
        }

        int category()
        {
            if (!missing.isEmpty())
            {
                return LOCKED;
            }
            if (ownedSource != null || isFreeReward() || recipeFree)
            {
                return AFFORDABLE;
            }
            if (price <= 0)
            {
                return UNKNOWN_PRICE;
            }
            return price <= budget ? AFFORDABLE : OVER_BUDGET;
        }

        double valueScore()
        {
            return ownedSource != null || isFreeReward() || recipeFree ? 0.0 :
                    (price > 0 ? price / gain : Double.POSITIVE_INFINITY);
        }
    }
}
