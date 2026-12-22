package com.gearsmith;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.ImageIcon;
import javax.swing.JToggleButton;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import net.runelite.client.util.AsyncBufferedImage;
import java.util.function.BiConsumer;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.BoxLayout;
import javax.swing.JTextArea;
import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.JTabbedPane;
import javax.swing.JScrollPane;
import javax.swing.JComboBox;
import javax.swing.JCheckBox;

import net.runelite.client.ui.PluginPanel;

public class GearSmithPanel extends PluginPanel
{
    private static final Color GOLD = new Color(217, 174, 96);
    private static final Color GREEN = new Color(130, 206, 144);
    private static final Color RED = new Color(239, 133, 125);
    private static final Color MUTED = new Color(175, 175, 175);
    private static final Color CARD = new Color(48, 48, 48);
    private static final Color LINE = new Color(72, 72, 72);
    private final CardList upgradesList = new CardList();
    private final JScrollPane upgradeScroll = new JScrollPane(upgradesList,
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    private final Set<String> expanded = new HashSet<>();
    private String lastPlayer;
    private String lastPlanText;
    private final JTextArea equipmentArea = createTextArea();
    private final JTextArea playerArea = createTextArea();

    @FunctionalInterface
    interface RefreshAction
    {
        void accept(long budget, GearSmithCombatStyle style, boolean preserveSets, boolean nextTier);
    }

    @FunctionalInterface
    interface PriorityRefreshAction
    {
        void accept(long budget, GearSmithCombatStyle style, boolean preserveSets, boolean nextTier, GearSmithPriority priority);
    }

    public GearSmithPanel(BiConsumer<Long, GearSmithCombatStyle> refreshAction)
    {
        this((budget, style, preserveSets, nextTier) -> refreshAction.accept(budget, style));
    }

    GearSmithPanel(RefreshAction refreshAction)
    {
        this(refreshAction, GearSmithPreferences.defaults());
    }

    @FunctionalInterface
    interface LegacyRefreshAction
    {
        void accept(long budget, GearSmithCombatStyle style, boolean preserveSets);
    }

    GearSmithPanel(LegacyRefreshAction refreshAction)
    {
        this(refreshAction, GearSmithPreferences.defaults());
    }

    GearSmithPanel(LegacyRefreshAction refreshAction, GearSmithPreferences initial)
    {
        this((budget, style, preserveSets, nextTier) -> refreshAction.accept(budget, style, preserveSets), initial);
    }

    GearSmithPanel(RefreshAction refreshAction, GearSmithPreferences initial)
    {
        this((budget, style, preserveSets, nextTier, priority) ->
                refreshAction.accept(budget, style, preserveSets, nextTier), initial);
    }

    GearSmithPanel(PriorityRefreshAction refreshAction, GearSmithPreferences initial)
    {
        setLayout(new BorderLayout(0, 8));

        setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        );

        JPanel controls = new JPanel();

        controls.setLayout(
                new BoxLayout(controls, BoxLayout.Y_AXIS)
        );

        controls.setOpaque(false);

        // Branding
        JLabel title = new JLabel("GearSmith");

        title.setFont(
                new Font("SansSerif", Font.BOLD, 20)
        );

        title.setForeground(
                new Color(217, 174, 96)
        );

        JLabel version = new JLabel("v1.19.0-beta.1");
        version.setForeground(MUTED);

        JLabel styleLabel = new JLabel("Combat style");
        JComboBox<GearSmithCombatStyle> styleSelect =
                new JComboBox<>(GearSmithCombatStyle.values());
        styleSelect.setSelectedItem(initial.style);
        styleSelect.setToolTipText("Compare bonuses for your selected combat style.");
        styleSelect.setMaximumSize(new Dimension(
                Integer.MAX_VALUE, styleSelect.getPreferredSize().height));

        JLabel priorityLabel = new JLabel("Equipment priority");
        JComboBox<GearSmithPriority> prioritySelect = new JComboBox<>(GearSmithPriority.values());
        prioritySelect.setSelectedItem(initial.priority);
        prioritySelect.setMaximumSize(new Dimension(Integer.MAX_VALUE, prioritySelect.getPreferredSize().height));
        prioritySelect.setToolTipText("Choose which stats improve. Defensive and prayer modes may trade offensive stats away.");

        // Budget controls
        JLabel budgetLabel = new JLabel("Total budget (GP)");

        JTextField budgetField = new JTextField(initial.budget == Long.MAX_VALUE ? "" : String.format(Locale.US, "%,d", initial.budget));
        budgetField.setToolTipText("Total GP for all recommended upgrades. Blank means unlimited.");

        budgetField.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        budgetField.getPreferredSize().height
                )
        );

        JLabel budgetStatus =
                new JLabel(initial.budget == Long.MAX_VALUE ? "Blank = no budget limit" : "Saved budget loaded");

        budgetStatus.setForeground(MUTED);

        JCheckBox preserveSets = new JCheckBox("Preserve set bonuses", initial.preserveSets);
        preserveSets.setOpaque(false);
        preserveSets.setForeground(Color.WHITE);
        preserveSets.setToolTipText("Keep recognized worn set combinations. Turn off to compare raw stats only.");

        JCheckBox nextTier = new JCheckBox("Next tier only", initial.nextTier);
        nextTier.setOpaque(false);
        nextTier.setForeground(Color.WHITE);
        nextTier.setToolTipText("Recommend the nearest eligible higher catalog tier per slot, not the strongest available gear.");

        JButton analyzeButton = new JButton("Analyze");
        analyzeButton.setToolTipText("Refresh your account, gear, ownership and estimated prices.");

        analyzeButton.addActionListener(event ->
        {
            try
            {
                long budget = GearSmithPreferences.parseBudget(budgetField.getText());

                budgetStatus.setForeground(MUTED);
                budgetStatus.setText(budget == Long.MAX_VALUE ? "Unlimited budget" : "Budget applied");

                refreshAction.accept(budget,
                        (GearSmithCombatStyle) styleSelect.getSelectedItem(), preserveSets.isSelected(), nextTier.isSelected(), (GearSmithPriority) prioritySelect.getSelectedItem());
            }
            catch (NumberFormatException exception)
            {
                budgetStatus.setForeground(Color.RED);
                budgetStatus.setText("Invalid GP — not applied");
            }
        });

        budgetField.addActionListener(
                event -> analyzeButton.doClick()
        );

        styleSelect.addActionListener(event -> analyzeButton.doClick());
        prioritySelect.addActionListener(event -> analyzeButton.doClick());
        preserveSets.addActionListener(event -> analyzeButton.doClick());
        nextTier.addActionListener(event -> analyzeButton.doClick());

        // Align controls
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        version.setAlignmentX(Component.LEFT_ALIGNMENT);
        styleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        styleSelect.setAlignmentX(Component.LEFT_ALIGNMENT);
        priorityLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        prioritySelect.setAlignmentX(Component.LEFT_ALIGNMENT);
        budgetLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        budgetField.setAlignmentX(Component.LEFT_ALIGNMENT);
        budgetStatus.setAlignmentX(Component.LEFT_ALIGNMENT);
        analyzeButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        preserveSets.setAlignmentX(Component.LEFT_ALIGNMENT);
        nextTier.setAlignmentX(Component.LEFT_ALIGNMENT);

        controls.add(title);
        controls.add(version);
        controls.add(Box.createVerticalStrut(6));
        controls.add(styleLabel);
        controls.add(styleSelect);
        controls.add(priorityLabel);
        controls.add(prioritySelect);
        controls.add(Box.createVerticalStrut(4));
        controls.add(budgetLabel);
        controls.add(budgetField);
        controls.add(budgetStatus);
        controls.add(Box.createVerticalStrut(4));
        controls.add(preserveSets);
        controls.add(nextTier);
        JPanel buttons = new JPanel(new java.awt.GridLayout(1, 2, 4, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton reset = new JButton("Reset");
        reset.setToolTipText("Restore unlimited budget, Slash, balanced priority, set protection and best available mode.");
        // Suppress intermediate callbacks when resetting the form.
        reset.addActionListener(event -> {
            java.awt.event.ActionListener[] styleListeners = styleSelect.getActionListeners();
            java.awt.event.ActionListener[] priorityListeners = prioritySelect.getActionListeners();
            for (java.awt.event.ActionListener l : priorityListeners) prioritySelect.removeActionListener(l);
            java.awt.event.ActionListener[] setListeners = preserveSets.getActionListeners();
            for (java.awt.event.ActionListener l : styleListeners) styleSelect.removeActionListener(l);
            for (java.awt.event.ActionListener l : setListeners) preserveSets.removeActionListener(l);
            styleSelect.setSelectedItem(GearSmithCombatStyle.SLASH);
            prioritySelect.setSelectedItem(GearSmithPriority.BALANCED);
            preserveSets.setSelected(true);
            nextTier.setSelected(false);
            budgetField.setText("");
            for (java.awt.event.ActionListener l : styleListeners) styleSelect.addActionListener(l);
            for (java.awt.event.ActionListener l : setListeners) preserveSets.addActionListener(l);
            for (java.awt.event.ActionListener l : priorityListeners) prioritySelect.addActionListener(l);
            analyzeButton.doClick();
        });
        buttons.add(analyzeButton);
        buttons.add(reset);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, buttons.getPreferredSize().height));
        controls.add(Box.createVerticalStrut(3));
        controls.add(buttons);

        // Create separate analysis tabs
        JTabbedPane tabs = new JTabbedPane();

        upgradeScroll.setBorder(BorderFactory.createEmptyBorder());
        upgradeScroll.getVerticalScrollBar().setUnitIncrement(16);
        upgradeScroll.setPreferredSize(new Dimension(190, 430));
        upgradesList.add(wrap("Waiting for player login...", MUTED, 120));
        tabs.addTab("Upgrades", upgradeScroll);

        tabs.addTab(
                "Gear",
                createScrollPane(equipmentArea)
        );

        tabs.addTab(
                "Player",
                createScrollPane(playerArea)
        );

        add(controls, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
    }

    private JTextArea createTextArea()
    {
        JTextArea area = new JTextArea();

        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setText("Waiting for player login...");

        area.setBorder(
                BorderFactory.createEmptyBorder(6, 6, 6, 6)
        );

        return area;
    }

    private JScrollPane createScrollPane(JTextArea area)
    {
        JScrollPane scrollPane = new JScrollPane(
                area,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        scrollPane.setPreferredSize(
                new Dimension(190, 430)
        );

        return scrollPane;
    }

    /** Status-only updates clear old account details immediately. */
    public void setAnalysis(String upgrades, String equipment, String player)
    {
        expanded.clear();
        lastPlayer = null;
        lastPlanText = null;
        upgradesList.removeAll();
        upgradesList.add(wrap(upgrades, MUTED, 120));
        upgradesList.revalidate();
        upgradesList.repaint();
        upgradeScroll.getVerticalScrollBar().setValue(0);
        setTextTabs(equipment, player);
    }

    void setAnalysis(GearSmithAnalysis analysis, Map<Integer, AsyncBufferedImage> sprites,
                     String equipment, String player)
    {
        setTextTabs(equipment, player);
        boolean samePlayer = analysis.player.equals(lastPlayer);
        if (samePlayer && analysis.text.equals(lastPlanText))
        {
            return;
        }
        int scroll = samePlayer ? upgradeScroll.getVerticalScrollBar().getValue() : 0;
        if (!samePlayer)
        {
            expanded.clear();
        }
        lastPlayer = analysis.player;
        lastPlanText = analysis.text;
        upgradesList.removeAll();

        JPanel summary = card();
        summary.add(heading("Upgrade plan"));
        summary.add(wrap(analysis.nextTier ? "Next tier only" : "Best available", GOLD, 116));
        summary.add(wrap(analysis.player + " | " + analysis.style, MUTED, 116));
        if (analysis.ironman)
        {
            summary.add(wrap("Ironman mode • verified owned upgrades", GOLD, 116));
        }
        summary.add(metric("Budget", analysis.ironman ? "Owned only" : analysis.budget == Long.MAX_VALUE ? "Unlimited" : gp(analysis.budget), Color.WHITE));
        summary.add(metric("Total cost", gp(analysis.spend), GOLD));
        if (!analysis.ironman)
        {
            summary.add(metric("Remaining", analysis.budget == Long.MAX_VALUE ? "Unlimited" :
                    gp(analysis.budget - analysis.spend), GREEN));
        }
        summary.add(metric("Slots improved", Integer.toString(analysis.upgrades.size()), Color.WHITE));
        long zeroCost = analysis.upgrades.stream().filter(u -> u.cost == 0).count();
        if (!analysis.upgrades.isEmpty())
            summary.add(wrap(zeroCost + " zero-GP / " + (analysis.upgrades.size() - zeroCost) +
                    " paid", MUTED, 116));
        if (!analysis.goals.isEmpty())
            summary.add(metric("Separate goals", Integer.toString(analysis.goals.size()), MUTED));
        JLabel score = metric("Improvement score", String.format(Locale.US, "%,.1f", analysis.score), Color.WHITE);
        score.setToolTipText("Weighted stat improvement, not DPS or percent damage.");
        summary.add(score);
        if (!analysis.setProtection.isEmpty())
        {
            summary.add(wrap(analysis.setProtection, GOLD, 116));
        }
        collapse(summary, "Analysis notes", "notes", wrap(analysis.notes + "\n\n" + analysis.explanation, MUTED, 116));
        addCard(summary);
        if (!analysis.weaponReadiness.isEmpty())
        {
            JPanel readiness = card();
            readiness.add(heading("Weapon readiness"));
            collapse(readiness, "Charges & paths", "readiness",
                    wrap(analysis.weaponReadiness, Color.WHITE, 116));
            addCard(readiness);
        }

        if (analysis.upgrades.isEmpty())
        {
            addCard(messageCard(analysis.ironman ? "No verified owned upgrades" : "No verified eligible upgrades",
                    analysis.ironman ? "Open your bank and Analyze; see acquisition goals for unowned gear."
                            : "Try a different budget or combat style. See other slots for blockers."));
        }
        for (GearSmithAnalysis.Card upgrade : analysis.upgrades)
        {
            JPanel panel = card();
            panel.add(heading(slotName(upgrade.slot.name())));
            panel.add(wrap(upgrade.bestValue ? (analysis.ironman ? "Eligible | Best owned improvement" : "Eligible | Best value") : "Eligible", GREEN, 116));
            panel.add(Box.createVerticalStrut(4));
            panel.add(itemRow(upgrade.currentId, upgrade.current, "Equipped", MUTED, sprites));
            panel.add(Box.createVerticalStrut(3));
            panel.add(itemRow(upgrade.itemId, upgrade.name, "Recommended", GOLD, sprites));
            if (upgrade.details.startsWith("TWO-HANDED:"))
                panel.add(wrap("Offhand unavailable", GOLD, 116));
            panel.add(Box.createVerticalStrut(4));
            for (GearSmithAnalysis.Delta delta : upgrade.deltas)
            {
                if (Math.abs(delta.change) > 0.000001)
                {
                    String number = String.format(Locale.US, "%+.1f", delta.change).replaceFirst("\\.0$", "");
                    panel.add(wrap(number + " " + delta.label,
                            delta.change > 0 ? GREEN : RED, 116));
                }
            }
            panel.add(Box.createVerticalStrut(4));
            String cost = upgrade.ownedSource != null ? "Owned • 0 GP" :
                    gp(upgrade.cost) + (upgrade.slot == net.runelite.api.EquipmentInventorySlot.AMMO &&
                            !GearSmithAmmoCompatibility.isBlessing(upgrade.itemId)
                    ? " / buy " + upgrade.quantity + " " + GearSmithAmmoCompatibility.ammoNoun(upgrade.itemId) +
                      (upgrade.quantity == 1 ? "" : "s") : "");
            JLabel price = wrap(cost, upgrade.cost == 0 ? GREEN : GOLD, 116);
            price.setToolTipText(upgrade.ownedSource != null ? upgrade.ownedSource : "Estimated acquisition cost; actual prices may vary");
            panel.add(price);
            if (upgrade.slot == net.runelite.api.EquipmentInventorySlot.AMMO &&
                    upgrade.ownedSource == null && upgrade.quantity < GearSmithAmmoCompatibility.PURCHASE_QUANTITY &&
                    !GearSmithAmmoCompatibility.isBlessing(upgrade.itemId))
                panel.add(wrap("Top up to 100 (owned ammo counted)", MUTED, 116));
            collapse(panel, "Details", "slot:" + upgrade.slot.name(),
                    wrap(upgrade.details.trim(), Color.WHITE, 116));
            addCard(panel);
        }

        if (!analysis.goals.isEmpty())
        {
            upgradesList.add(heading(analysis.ironman ? "Acquisition goals" : "Activity goals"));
            upgradesList.add(wrap("Not included in this budget plan.", MUTED, 120));
            upgradesList.add(Box.createVerticalStrut(5));
            for (GearSmithAnalysis.Goal goal : analysis.goals)
            {
                JPanel panel = card();
                panel.add(heading(slotName(goal.slot.name())));
                panel.add(itemRow(goal.itemId, goal.name, "Ownership unverified", GOLD, sprites));
                if (goal.requirementsMissing)
                {
                    panel.add(wrap("Requirements unmet or unverified", RED, 116));
                }
                collapse(panel, "Unlock details", "goal:" + goal.slot.name(),
                        wrap(goal.details, Color.WHITE, 116));
                addCard(panel);
            }
        }
        JPanel other = card();
        collapse(other, "Other equipment slots", "other", wrap(
                analysis.otherSlots.isEmpty() ? "All covered slots have recommendations." :
                        analysis.otherSlots, MUTED, 116));
        addCard(other);
        upgradesList.revalidate();
        upgradesList.repaint();
        SwingUtilities.invokeLater(() ->
        {
            if (analysis.player.equals(lastPlayer) && analysis.text.equals(lastPlanText))
            {
                upgradeScroll.getVerticalScrollBar().setValue(scroll);
            }
        });
    }

    private void setTextTabs(String equipment, String player)
    {
        if (!equipmentArea.getText().equals(equipment))
        {
            equipmentArea.setText(equipment);
            equipmentArea.setCaretPosition(0);
        }
        if (!playerArea.getText().equals(player))
        {
            playerArea.setText(player);
            playerArea.setCaretPosition(0);
        }
    }

    private static String gp(long value)
    {
        return String.format(Locale.US, "%,d GP", value);
    }

    private static String slotName(String name)
    {
        return name.substring(0, 1) + name.substring(1).toLowerCase(Locale.ROOT);
    }

    private static String escape(String text)
    {
        return text.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\n", "<br>");
    }

    private static JLabel wrap(String text, Color color, int width)
    {
        JLabel label = new JLabel("<html><div style='width:" + width + "px'>" +
                escape(text) + "</div></html>");
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel heading(String text)
    {
        JLabel label = new JLabel(text);
        label.setForeground(GOLD);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 13f));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel metric(String name, String value, Color color)
    {
        return wrap(name + ": " + value, color, 116);
    }

    private static JPanel card()
    {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), BorderFactory.createEmptyBorder(7, 7, 7, 7)));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    private static JPanel messageCard(String title, String message)
    {
        JPanel panel = card();
        panel.add(wrap(title, GOLD, 116));
        panel.add(wrap(message, MUTED, 116));
        return panel;
    }

    private void addCard(JPanel panel)
    {
        upgradesList.add(panel);
        upgradesList.add(Box.createVerticalStrut(7));
    }

    private static JPanel itemRow(int id, String name, String caption, Color color,
                                  Map<Integer, AsyncBufferedImage> sprites)
    {
        JPanel row = new JPanel(new BorderLayout(5, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel icon = new JLabel();
        icon.setPreferredSize(new Dimension(36, 32));
        icon.setToolTipText(name);
        AsyncBufferedImage sprite = sprites.get(id);
        if (sprite != null)
        {
            icon.setIcon(new ImageIcon(sprite));
            sprite.onLoaded(() -> SwingUtilities.invokeLater(icon::repaint));
        }
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(wrap(caption, MUTED, 86));
        text.add(wrap(name, color, 86));
        row.add(icon, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        return row;
    }

    private void collapse(JPanel panel, String label, String key, JLabel content)
    {
        JToggleButton toggle = new JToggleButton();
        toggle.setAlignmentX(Component.LEFT_ALIGNMENT);
        toggle.setSelected(expanded.contains(key));
        toggle.setText((toggle.isSelected() ? "− " : "+ ") + label);
        toggle.setFocusPainted(false);
        content.setVisible(toggle.isSelected());
        toggle.addActionListener(event ->
        {
            if (toggle.isSelected())
            {
                expanded.add(key);
            }
            else
            {
                expanded.remove(key);
            }
            toggle.setText((toggle.isSelected() ? "− " : "+ ") + label);
            content.setVisible(toggle.isSelected());
            upgradesList.revalidate();
            upgradesList.repaint();
        });
        panel.add(Box.createVerticalStrut(5));
        panel.add(toggle);
        panel.add(content);
    }

    private static final class CardList extends JPanel implements Scrollable
    {
        CardList()
        {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(3, 1, 3, 3));
            setOpaque(false);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(190, 430); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) { return Math.max(16, visible.height - 16); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
