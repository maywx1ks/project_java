package com.enterprise.ui;


import com.enterprise.model.AlertChannel;
import com.enterprise.model.AlertConfig;
import com.enterprise.model.AssertionConfig;
import com.enterprise.model.ConnectionConfig;
import com.enterprise.model.MonitoringConfig;
import com.enterprise.model.Resource;
import com.enterprise.model.ResourceType;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JButton;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class ResourceDialog extends JDialog {
    private final JTextField nameField = new JTextField(24);
    private final JComboBox<ResourceType> typeCombo = new JComboBox<ResourceType>(ResourceType.values());
    private final JTextField urlField = new JTextField(24);
    private final JTextField hostField = new JTextField(24);
    private final JTextField portField = new JTextField(8);
    private final JTextField usernameField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JTextField intervalField = new JTextField(8);
    private final JTextField timeoutField = new JTextField(8);
    private final JTextField slaTargetField = new JTextField(8);
    private final JTextField statusField = new JTextField(8);
    private final JTextField textField = new JTextField(24);
    private final JTextField latencyField = new JTextField(8);
    private final JComboBox<AlertChannel> alertChannelCombo = new JComboBox<AlertChannel>(AlertChannel.values());
    private final JTextField destinationField = new JTextField(24);
    private final JTextField delayField = new JTextField(8);
    private final JTextField suppressionField = new JTextField(8);

    private Resource resource;
    private boolean saved;

    public ResourceDialog(JFrame owner, Resource existingResource) {
        super(owner, existingResource == null ? "Add Resource" : "Edit Resource", true);
        buildLayout();
        fillDefaults(existingResource);
        pack();
        setLocationRelativeTo(owner);
    }

    public Resource getResource() {
        return resource;
    }

    public boolean isSaved() {
        return saved;
    }

    private void buildLayout() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTheme.PANEL);
        form.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        int row = 0;
        addSection(form, row++, "Resource");
        addRow(form, row++, "Name", nameField);
        addRow(form, row++, "Type", typeCombo);
        addSection(form, row++, "Connection");
        addRow(form, row++, "URL", urlField);
        addRow(form, row++, "Host", hostField);
        addRow(form, row++, "Port", portField);
        addRow(form, row++, "Username", usernameField);
        addRow(form, row++, "Password", passwordField);
        addSection(form, row++, "Monitoring");
        addRow(form, row++, "Interval seconds", intervalField);
        addRow(form, row++, "Timeout seconds", timeoutField);
        addRow(form, row++, "SLA target %", slaTargetField);
        addSection(form, row++, "Assertions");
        addRow(form, row++, "Expected HTTP status", statusField);
        addRow(form, row++, "Required text", textField);
        addRow(form, row++, "Max latency ms", latencyField);
        addSection(form, row++, "Alerts");
        addRow(form, row++, "Alert channel", alertChannelCombo);
        addRow(form, row++, "Alert destination", destinationField);
        addRow(form, row++, "Alert delay seconds", delayField);
        addRow(form, row, "Alert suppression seconds", suppressionField);

        JButton saveButton = new JButton("Save");
        JButton cancelButton = new JButton("Cancel");
        JLabel hintLabel = new JLabel("Use URL for WEBSITE/REST_API/DATABASE. For DATABASE, Required text can be an SQL query.");
        hintLabel.setForeground(UiTheme.MUTED);
        hintLabel.setBorder(BorderFactory.createEmptyBorder(10, 14, 0, 14));
        saveButton.setIcon(new ButtonIcon(ButtonIcon.SAVE, UiTheme.PRIMARY));
        saveButton.setToolTipText("Save resource");
        cancelButton.setIcon(new ButtonIcon(ButtonIcon.CANCEL, UiTheme.TEXT));
        cancelButton.setToolTipText("Close without saving");
        UiTheme.stylePrimaryButton(saveButton);
        UiTheme.styleNeutralButton(cancelButton);

        JPanel buttons = new JPanel();
        buttons.setBackground(UiTheme.BACKGROUND);
        buttons.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        buttons.add(saveButton);
        buttons.add(cancelButton);

        saveButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveResource();
            }
        });
        cancelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        add(form, BorderLayout.CENTER);
        add(hintLabel, BorderLayout.NORTH);
        add(buttons, BorderLayout.SOUTH);
    }

    private void addRow(JPanel panel, int row, String label, java.awt.Component field) {
        GridBagConstraints labelConstraints = new GridBagConstraints();
        labelConstraints.gridx = 0;
        labelConstraints.gridy = row;
        labelConstraints.anchor = GridBagConstraints.WEST;
        labelConstraints.insets = new Insets(4, 4, 4, 8);
        panel.add(new JLabel(label), labelConstraints);

        GridBagConstraints fieldConstraints = new GridBagConstraints();
        fieldConstraints.gridx = 1;
        fieldConstraints.gridy = row;
        fieldConstraints.fill = GridBagConstraints.HORIZONTAL;
        fieldConstraints.weightx = 1.0;
        fieldConstraints.insets = new Insets(4, 4, 4, 4);
        panel.add(field, fieldConstraints);
    }

    private void addSection(JPanel panel, int row, String title) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.gridwidth = 2;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(10, 4, 3, 4);
        panel.add(UiTheme.sectionTitle(title), constraints);
    }

    private void fillDefaults(Resource existingResource) {
        if (existingResource == null) {
            intervalField.setText("60");
            timeoutField.setText("5");
            slaTargetField.setText("99.0");
            statusField.setText("200");
            latencyField.setText("1000");
            delayField.setText("0");
            suppressionField.setText("300");
            portField.setText("0");
            return;
        }

        nameField.setText(existingResource.getName());
        typeCombo.setSelectedItem(existingResource.getType());
        if (existingResource.getConnectionConfig() != null) {
            urlField.setText(existingResource.getConnectionConfig().getUrl());
            hostField.setText(existingResource.getConnectionConfig().getHost());
            portField.setText(String.valueOf(existingResource.getConnectionConfig().getPort()));
            usernameField.setText(existingResource.getConnectionConfig().getUsername());
            passwordField.setText(existingResource.getConnectionConfig().getPassword());
        }
        if (existingResource.getMonitoringConfig() != null) {
            intervalField.setText(String.valueOf(existingResource.getMonitoringConfig().getIntervalSeconds()));
            timeoutField.setText(String.valueOf(existingResource.getMonitoringConfig().getTimeoutSeconds()));
            slaTargetField.setText(String.valueOf(existingResource.getMonitoringConfig().getSlaTargetPercent()));
        }
        if (existingResource.getAssertionConfig() != null) {
            statusField.setText(String.valueOf(existingResource.getAssertionConfig().getExpectedStatusCode()));
            textField.setText(existingResource.getAssertionConfig().getRequiredText());
            latencyField.setText(String.valueOf(existingResource.getAssertionConfig().getMaxLatencyMs()));
        }
        if (existingResource.getAlertConfig() != null) {
            alertChannelCombo.setSelectedItem(existingResource.getAlertConfig().getChannel());
            destinationField.setText(existingResource.getAlertConfig().getDestination());
            delayField.setText(String.valueOf(existingResource.getAlertConfig().getDelaySeconds()));
            suppressionField.setText(String.valueOf(existingResource.getAlertConfig().getSuppressionSeconds()));
        }
    }

    private void saveResource() {
        try {
            Resource newResource = new Resource(
                    nameField.getText(),
                    (ResourceType) typeCombo.getSelectedItem(),
                    new ConnectionConfig(urlField.getText(),
                            hostField.getText(),
                            parseOptionalInt(portField, "Port"),
                            usernameField.getText(),
                            new String(passwordField.getPassword())),
                    new MonitoringConfig(parseInt(intervalField, "Interval"),
                            parseInt(timeoutField, "Timeout"),
                            parseDouble(slaTargetField, "SLA target")),
                    new AssertionConfig(parseInt(statusField, "Status"), textField.getText(), parseInt(latencyField, "Latency")),
                    new AlertConfig((AlertChannel) alertChannelCombo.getSelectedItem(),
                            destinationField.getText(),
                            parseInt(delayField, "Alert delay"),
                            parseInt(suppressionField, "Alert suppression"))
            );
            newResource.validate();
            resource = newResource;
            saved = true;
            dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private int parseInt(JTextField field, String fieldName) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a number.");
        }
    }

    private int parseOptionalInt(JTextField field, String fieldName) {
        if (field.getText().trim().isEmpty()) {
            return 0;
        }
        return parseInt(field, fieldName);
    }

    private double parseDouble(JTextField field, String fieldName) {
        try {
            return Double.parseDouble(field.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a number.");
        }
    }
}

