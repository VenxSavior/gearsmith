package com.gearsmith;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.BoxLayout;
import javax.swing.JTextArea;
import javax.swing.JButton;

import net.runelite.client.ui.PluginPanel;
import java.awt.Component;

public class GearSmithPanel extends PluginPanel
{
    private final JTextArea equipmentArea = new JTextArea();

    public GearSmithPanel(Runnable refreshAction)
    {
        setLayout(new BorderLayout());
        setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        );

        JPanel content = new JPanel();
        content.setLayout(
                new BoxLayout(content, BoxLayout.Y_AXIS)
        );
        content.setOpaque(false);

        JLabel title = new JLabel("GearSmith");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(new Color(217, 174, 96));

        JLabel version = new JLabel("v0.4.0-alpha");
        version.setForeground(Color.GRAY);

        JLabel equipmentTitle = new JLabel("Current Equipment");
        equipmentTitle.setForeground(new Color(217, 174, 96));

        equipmentArea.setEditable(false);
        equipmentArea.setOpaque(false);
        equipmentArea.setLineWrap(true);
        equipmentArea.setWrapStyleWord(true);
        equipmentArea.setText("Waiting for player login...");

        JButton refreshButton = new JButton("Refresh");

        refreshButton.addActionListener(
                event -> refreshAction.run()
        );
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        version.setAlignmentX(Component.LEFT_ALIGNMENT);
        equipmentTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        equipmentArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        refreshButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(title);
        content.add(version);
        content.add(equipmentTitle);
        content.add(equipmentArea);
        content.add(refreshButton);

        add(content, BorderLayout.NORTH);
    }

    public void setEquipment(String equipment)
    {
        equipmentArea.setText(equipment);
    }
}