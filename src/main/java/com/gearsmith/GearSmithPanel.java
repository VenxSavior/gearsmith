package com.gearsmith;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Component;
import java.awt.Dimension;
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

import net.runelite.client.ui.PluginPanel;

public class GearSmithPanel extends PluginPanel
{
    private final JTextArea upgradesArea = createTextArea();
    private final JTextArea equipmentArea = createTextArea();
    private final JTextArea playerArea = createTextArea();

    public GearSmithPanel(BiConsumer<Long, GearSmithCombatStyle> refreshAction)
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

        JLabel version = new JLabel("v0.8.0-alpha.1");
        version.setForeground(Color.GRAY);

        JLabel styleLabel = new JLabel("Combat style");
        JComboBox<GearSmithCombatStyle> styleSelect =
                new JComboBox<>(GearSmithCombatStyle.values());
        styleSelect.setSelectedItem(GearSmithCombatStyle.SLASH);
        styleSelect.setMaximumSize(new Dimension(
                Integer.MAX_VALUE, styleSelect.getPreferredSize().height));

        // Budget controls
        JLabel budgetLabel = new JLabel("Total budget (GP)");

        JTextField budgetField = new JTextField();

        budgetField.setMaximumSize(
                new Dimension(
                        Integer.MAX_VALUE,
                        budgetField.getPreferredSize().height
                )
        );

        JLabel budgetStatus =
                new JLabel("Blank = no budget limit");

        budgetStatus.setForeground(Color.GRAY);

        JButton analyzeButton = new JButton("Analyze");

        analyzeButton.addActionListener(event ->
        {
            try
            {
                String input = budgetField.getText()
                        .trim()
                        .replace(",", "");

                long budget = input.isEmpty()
                        ? Long.MAX_VALUE
                        : Long.parseLong(input);

                if (budget < 0)
                {
                    throw new NumberFormatException();
                }

                budgetStatus.setForeground(Color.GRAY);
                budgetStatus.setText("Total budget applied");

                refreshAction.accept(budget,
                        (GearSmithCombatStyle) styleSelect.getSelectedItem());
            }
            catch (NumberFormatException exception)
            {
                budgetStatus.setForeground(Color.RED);
                budgetStatus.setText("Invalid GP amount");
            }
        });

        budgetField.addActionListener(
                event -> analyzeButton.doClick()
        );

        styleSelect.addActionListener(event -> analyzeButton.doClick());

        // Align controls
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        version.setAlignmentX(Component.LEFT_ALIGNMENT);
        styleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        styleSelect.setAlignmentX(Component.LEFT_ALIGNMENT);
        budgetLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        budgetField.setAlignmentX(Component.LEFT_ALIGNMENT);
        budgetStatus.setAlignmentX(Component.LEFT_ALIGNMENT);
        analyzeButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        controls.add(title);
        controls.add(version);
        controls.add(styleLabel);
        controls.add(styleSelect);
        controls.add(budgetLabel);
        controls.add(budgetField);
        controls.add(budgetStatus);
        controls.add(analyzeButton);

        // Create separate analysis tabs
        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab(
                "Upgrades",
                createScrollPane(upgradesArea)
        );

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

    public void setAnalysis(
            String upgrades,
            String equipment,
            String player)
    {
        upgradesArea.setText(upgrades);
        equipmentArea.setText(equipment);
        playerArea.setText(player);

        upgradesArea.setCaretPosition(0);
        equipmentArea.setCaretPosition(0);
        playerArea.setCaretPosition(0);
    }
}
