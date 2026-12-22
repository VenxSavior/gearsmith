package com.gearsmith;

import java.util.List;

import net.runelite.api.EquipmentInventorySlot;

/** Immutable snapshot: the UI never recomputes eligibility or the budget plan. */
final class GearSmithAnalysis
{
    final String player;
    final String style;
    final long budget;
    final long spend;
    final double score;
    final String notes;
    final String weaponReadiness;
    final String setProtection;
    final boolean ironman;
    final boolean nextTier;
    final List<Card> upgrades;
    final List<Goal> goals;
    final String otherSlots;
    final String explanation;
    final String text;

    GearSmithAnalysis(String player, String style, long budget, long spend, double score,
                      String notes, List<Card> upgrades, List<Goal> goals,
                      String otherSlots, String explanation, String text, String weaponReadiness, String setProtection, boolean ironman)
    {
        this(player, style, budget, spend, score, notes, upgrades, goals, otherSlots, explanation,
                text, weaponReadiness, setProtection, ironman, false);
    }

    GearSmithAnalysis(String player, String style, long budget, long spend, double score,
                      String notes, List<Card> upgrades, List<Goal> goals,
                      String otherSlots, String explanation, String text, String weaponReadiness,
                      String setProtection, boolean ironman, boolean nextTier)
    {
        this.player = player;
        this.style = style;
        this.budget = budget;
        this.spend = spend;
        this.score = score;
        this.notes = notes;
        this.weaponReadiness = weaponReadiness;
        this.setProtection = setProtection;
        this.ironman = ironman;
        this.nextTier = nextTier;
        this.upgrades = List.copyOf(upgrades);
        this.goals = List.copyOf(goals);
        this.otherSlots = otherSlots;
        this.explanation = explanation;
        this.text = text;
    }

    static final class Card
    {
        final EquipmentInventorySlot slot;
        final int currentId;
        final int itemId;
        final String current;
        final String name;
        final long cost;
        final int quantity;
        final String ownedSource;
        final boolean bestValue;
        final List<Delta> deltas;
        final String details;

        Card(EquipmentInventorySlot slot, int currentId, int itemId,
             String current, String name, long cost, int quantity, String ownedSource,
             boolean bestValue, List<Delta> deltas, String details)
        {
            this.slot = slot;
            this.currentId = currentId;
            this.itemId = itemId;
            this.current = current;
            this.name = name;
            this.cost = cost;
            this.quantity = quantity;
            this.ownedSource = ownedSource;
            this.bestValue = bestValue;
            this.deltas = List.copyOf(deltas);
            this.details = details;
        }
    }

    static final class Delta
    {
        final String label;
        final double change;

        Delta(String label, double change)
        {
            this.label = label;
            this.change = change;
        }
    }

    static final class Goal
    {
        final EquipmentInventorySlot slot;
        final int itemId;
        final String name;
        final boolean requirementsMissing;
        final String details;

        Goal(EquipmentInventorySlot slot, int itemId, String name, boolean requirementsMissing, String details)
        {
            this.slot = slot;
            this.itemId = itemId;
            this.name = name;
            this.requirementsMissing = requirementsMissing;
            this.details = details;
        }
    }
}
