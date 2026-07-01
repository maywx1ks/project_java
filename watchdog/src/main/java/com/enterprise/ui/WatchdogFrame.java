package com.enterprise.ui;


import com.enterprise.monitoring.CheckResult;
import com.enterprise.monitoring.DefaultResourceChecker;
import com.enterprise.monitoring.MonitoringListener;
import com.enterprise.monitoring.MonitoringService;
import com.enterprise.monitoring.MonitoringStatus;
import com.enterprise.monitoring.ResourceChecker;
import com.enterprise.monitoring.SlaStatistics;
import com.enterprise.model.AlertChannel;
import com.enterprise.model.Resource;
import com.enterprise.repository.ResourceRepository;
import com.enterprise.storage.CsvTableData;
import com.enterprise.storage.JdbcArchiveStorage;
import com.enterprise.service.AlertService;
import com.enterprise.service.HistoryService;
import com.enterprise.service.ResourceService;

import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JSplitPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Glowne okno Swing calej aplikacji.
 *
 * <p>Laczy akcje uzytkownika z serwisami odpowiedzialnymi za zasoby, monitoring,
 * historie, alerty oraz raportowanie SLA.</p>
 */
public class WatchdogFrame extends JFrame implements MonitoringListener {
    /*
     * WatchdogFrame to centrum interfejsu.
     * Tworzy okno, tabele, zakladki, przyciski i laczy klikniecia uzytkownika z serwisami.
     * Klasa implementuje MonitoringListener, bo odbiera wyniki kontroli z MonitoringService.
     */
    private final ResourceRepository repository = new ResourceRepository();
    private final ResourceTableModel tableModel = new ResourceTableModel(repository);
    private final JTable table = new JTable(tableModel);
    private final TableRowSorter<ResourceTableModel> tableSorter = new TableRowSorter<ResourceTableModel>(tableModel);
    private final SummaryPanel summaryPanel = new SummaryPanel();
    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final StatusBar statusBar = new StatusBar();
    private final JTextField searchField = new JTextField(24);
    private final JComboBox<String> statusFilter = new JComboBox<String>(new String[]{
            "All statuses", "UNKNOWN", "UP", "DOWN", "WARNING"
    });
    private final ResourceChecker resourceChecker = new DefaultResourceChecker();

    // MonitoringService wykonuje automatyczne kontrole w tle po kliknieciu Start Monitoring.
    private final MonitoringService monitoringService = new MonitoringService(repository, resourceChecker, this);

    // Osobny executor sluzy do pojedynczego Check Now, zeby nie zawiesic GUI.
    private final ExecutorService manualCheckExecutor = Executors.newSingleThreadExecutor();

    // H2 storage, resource service, history service i alert service tworza warstwe logiki aplikacji.
    private final JdbcArchiveStorage jdbcArchiveStorage = JdbcArchiveStorage.createDefault();
    private final ResourceService resourceService = ResourceService.createDefault(repository, jdbcArchiveStorage);
    private final HistoryService historyService = HistoryService.createDefault(jdbcArchiveStorage);
    private final AlertService alertService = AlertService.createDefault(jdbcArchiveStorage);
    private final JButton startButton = new JButton("Start Monitoring");
    private final JButton stopButton = new JButton("Stop Monitoring");
    private final JButton checkNowButton = new JButton("Check Now");
    private final JButton dataFolderButton = new JButton("Open Data Folder");
    private final JButton historyButton = new JButton("View History");
    private final JButton incidentsButton = new JButton("View Incidents");
    private final JButton slaReportButton = new JButton("SLA Report");
    private final JButton alertCenterButton = new JButton("Alert Center");
    private final JButton importButton = new JButton("Import Resources");
    private final JButton exportButton = new JButton("Export Resources");
    private final JButton demoButton = new JButton("Add Demo Resources");
    private final JButton clearHistoryButton = new JButton("Clear History");
    private final JButton settingsButton = new JButton("Settings");
    private final JButton helpButton = new JButton("Help / About");
    private final Map<Resource, Boolean> slaViolationShownByResource = new IdentityHashMap<Resource, Boolean>();

    public WatchdogFrame() {
        super("Enterprise Watchdog");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        getContentPane().setBackground(UiTheme.BACKGROUND);

        // Kolejnosc startu jest wazna: najpierw baza, potem zasoby, alerty i dopiero UI.
        initializeJdbcArchive();
        loadResources();
        loadAlerts();
        buildLayout();
        restoreArchivedChecks();
        updateSummary();
        setLocationRelativeTo(null);
    }

    private void buildLayout() {
        // Tabela pokazuje zasoby i wyniki monitoringu; sorter obsluguje filtrowanie i wyszukiwanie.
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(tableSorter);
        table.setDefaultRenderer(Object.class, new StatusCellRenderer());
        UiTheme.styleTable(table);
        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent event) {
                if (!event.getValueIsAdjusting()) {
                    updateDashboardFromSelection();
                }
            }
        });

        JButton addButton = new JButton("Add");
        JButton editButton = new JButton("Edit");
        JButton deleteButton = new JButton("Delete");
        stopButton.setEnabled(false);
        styleButtons(addButton, editButton, deleteButton);

        // Dolny panel akcji jest zbudowany z grup przyciskow: Resources, Monitoring, Reports, Files.
        JPanel actions = buildActionsPanel(addButton, editButton, deleteButton);

        // Kazdy listener laczy klikniecie przycisku z konkretna metoda biznesowa.
        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addResource();
            }
        });
        editButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                editResource();
            }
        });
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deleteResource();
            }
        });
        checkNowButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                checkSelectedResourceNow();
            }
        });
        startButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startMonitoring();
            }
        });
        stopButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                stopMonitoring();
            }
        });
        dataFolderButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openDataFolder();
            }
        });
        historyButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showHistory();
            }
        });
        incidentsButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showIncidents();
            }
        });
        slaReportButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showSlaReport();
            }
        });
        alertCenterButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showAlertCenter();
            }
        });
        importButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                importResources();
            }
        });
        exportButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportResources();
            }
        });
        demoButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addDemoResources();
            }
        });
        clearHistoryButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clearHistory();
            }
        });
        settingsButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showSettings();
            }
        });
        helpButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showHelp();
            }
        });

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);
        add(buildFooter(actions), BorderLayout.SOUTH);
    }

    private JTabbedPane buildTabs() {
        // Zakladki pomagaja pokazac projekt jako kompletna aplikacje, nie tylko jedna tabele.
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(UiTheme.BACKGROUND);
        tabs.addTab("Dashboard", new ButtonIcon(ButtonIcon.REPORT, UiTheme.PRIMARY), buildDashboardTab());
        tabs.addTab("Resources", new ButtonIcon(ButtonIcon.DATABASE, UiTheme.PRIMARY), buildResourcesTab());
        tabs.addTab("History", new ButtonIcon(ButtonIcon.REPORT, UiTheme.PRIMARY), buildHistoryTab());
        tabs.addTab("Alerts", new ButtonIcon(ButtonIcon.ALERT, UiTheme.DANGER), buildAlertsTab());
        tabs.addTab("SLA", new ButtonIcon(ButtonIcon.REPORT, UiTheme.SUCCESS), buildSlaTab());
        return tabs;
    }

    private JPanel buildDashboardTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        panel.add(dashboardPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildResourcesTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JScrollPane tableScrollPane = new JScrollPane(table);
        tableScrollPane.setBorder(UiTheme.panelBorder());
        panel.add(tableScrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        panel.add(UiTheme.sectionTitle("Archived checks and incidents"), BorderLayout.NORTH);
        panel.add(buttonGroup("Open Archive",
                actionButton("View History", ButtonIcon.REPORT, new Runnable() {
                    @Override
                    public void run() {
                        showHistory();
                    }
                }),
                actionButton("View Incidents", ButtonIcon.ALERT, new Runnable() {
                    @Override
                    public void run() {
                        showIncidents();
                    }
                })), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildAlertsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        panel.add(UiTheme.sectionTitle("Alert Center"), BorderLayout.NORTH);
        panel.add(buttonGroup("Notifications",
                actionButton("Alert Center", ButtonIcon.ALERT, new Runnable() {
                    @Override
                    public void run() {
                        showAlertCenter();
                    }
                })), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSlaTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(UiTheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        panel.add(UiTheme.sectionTitle("SLA analytics"), BorderLayout.NORTH);
        panel.add(buttonGroup("Reports",
                actionButton("SLA Report", ButtonIcon.REPORT, new Runnable() {
                    @Override
                    public void run() {
                        showSlaReport();
                    }
                })), BorderLayout.CENTER);
        return panel;
    }

    private JButton actionButton(String text, int iconType, final Runnable action) {
        JButton button = new JButton(text);
        button.setIcon(new ButtonIcon(iconType, UiTheme.TEXT));
        UiTheme.styleNeutralButton(button);
        button.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
        return button;
    }

    private JPanel buildFooter(JPanel actions) {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(UiTheme.BACKGROUND);
        footer.add(actions, BorderLayout.CENTER);
        footer.add(statusBar, BorderLayout.SOUTH);
        return footer;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setBackground(UiTheme.BACKGROUND);
        header.setBorder(BorderFactory.createEmptyBorder(12, 14, 4, 14));

        JLabel title = new JLabel("Enterprise Watchdog");
        title.setForeground(UiTheme.TEXT);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 22f));

        JLabel subtitle = new JLabel("Resource monitoring, SLA analytics, alerts, and archived check history");
        subtitle.setForeground(UiTheme.MUTED);

        JPanel titlePanel = new JPanel(new GridLayout(2, 1));
        titlePanel.setBackground(UiTheme.BACKGROUND);
        titlePanel.add(title);
        titlePanel.add(subtitle);

        header.add(titlePanel, BorderLayout.NORTH);
        header.add(summaryPanel, BorderLayout.CENTER);
        header.add(buildFilterPanel(), BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildFilterPanel() {
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterPanel.setBackground(UiTheme.BACKGROUND);
        JLabel searchLabel = new JLabel("Search");
        searchLabel.setForeground(UiTheme.MUTED);
        JLabel statusLabel = new JLabel("Status");
        statusLabel.setForeground(UiTheme.MUTED);

        searchField.setToolTipText("Search by resource name, type, address, status, or message");
        statusFilter.setToolTipText("Filter resources by current status");

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyTableFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyTableFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyTableFilters();
            }
        });
        statusFilter.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                applyTableFilters();
            }
        });

        filterPanel.add(searchLabel);
        filterPanel.add(searchField);
        filterPanel.add(statusLabel);
        filterPanel.add(statusFilter);
        return filterPanel;
    }

    private JPanel buildActionsPanel(JButton addButton, JButton editButton, JButton deleteButton) {
        JPanel actions = new JPanel(new GridLayout(1, 4, 10, 0));
        actions.setBackground(UiTheme.BACKGROUND);
        actions.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));

        actions.add(buttonGroup("Resources", addButton, editButton, deleteButton, demoButton, importButton, exportButton));
        actions.add(buttonGroup("Monitoring", checkNowButton, startButton, stopButton));
        actions.add(buttonGroup("Reports", historyButton, incidentsButton, slaReportButton, alertCenterButton));
        actions.add(buttonGroup("Files", dataFolderButton, settingsButton, clearHistoryButton, helpButton));
        return actions;
    }

    private JPanel buttonGroup(String title, JButton... buttons) {
        JPanel group = new JPanel(new BorderLayout(0, 6));
        UiTheme.panel(group);
        group.add(UiTheme.sectionTitle(title), BorderLayout.NORTH);

        JPanel row = new JPanel(new GridLayout(0, 2, 6, 6));
        row.setBackground(UiTheme.PANEL);
        for (JButton button : buttons) {
            row.add(button);
        }
        group.add(row, BorderLayout.CENTER);
        return group;
    }

    private void styleButtons(JButton addButton, JButton editButton, JButton deleteButton) {
        configureButton(addButton, ButtonIcon.ADD, ButtonStyle.PRIMARY, "Add a new monitored resource");
        configureButton(editButton, ButtonIcon.EDIT, ButtonStyle.NEUTRAL, "Edit the selected resource");
        configureButton(deleteButton, ButtonIcon.DELETE, ButtonStyle.DANGER, "Delete the selected resource");
        configureButton(checkNowButton, ButtonIcon.SEARCH, ButtonStyle.PRIMARY, "Run one check for the selected resource");
        configureButton(startButton, ButtonIcon.PLAY, ButtonStyle.PRIMARY, "Start automatic monitoring");
        configureButton(stopButton, ButtonIcon.STOP, ButtonStyle.NEUTRAL, "Stop automatic monitoring");
        configureButton(historyButton, ButtonIcon.REPORT, ButtonStyle.NEUTRAL, "Open archived check history");
        configureButton(incidentsButton, ButtonIcon.ALERT, ButtonStyle.NEUTRAL, "Open incident archive");
        configureButton(slaReportButton, ButtonIcon.REPORT, ButtonStyle.NEUTRAL, "Open SLA report");
        configureButton(alertCenterButton, ButtonIcon.ALERT, ButtonStyle.NEUTRAL, "Open alert center");
        configureButton(demoButton, ButtonIcon.ADD, ButtonStyle.NEUTRAL, "Add demo resources for testing");
        configureButton(importButton, ButtonIcon.FOLDER, ButtonStyle.NEUTRAL, "Import resources from CSV");
        configureButton(exportButton, ButtonIcon.FOLDER, ButtonStyle.NEUTRAL, "Export resources to CSV");
        configureButton(dataFolderButton, ButtonIcon.FOLDER, ButtonStyle.NEUTRAL, "Open the data folder");
        configureButton(settingsButton, ButtonIcon.HELP, ButtonStyle.NEUTRAL, "Open application settings");
        configureButton(clearHistoryButton, ButtonIcon.DELETE, ButtonStyle.DANGER, "Clear checks, incidents, alerts, and runtime SLA data");
        configureButton(helpButton, ButtonIcon.HELP, ButtonStyle.NEUTRAL, "Open help and project description");
    }

    private void configureButton(JButton button, int iconType, ButtonStyle style, String tooltip) {
        java.awt.Color iconColor = style == ButtonStyle.DANGER ? UiTheme.DANGER
                : style == ButtonStyle.PRIMARY ? UiTheme.PRIMARY : UiTheme.TEXT;
        button.setIcon(new ButtonIcon(iconType, iconColor));
        button.setToolTipText(tooltip);
        if (style == ButtonStyle.PRIMARY) {
            UiTheme.stylePrimaryButton(button);
        } else if (style == ButtonStyle.DANGER) {
            UiTheme.styleDangerButton(button);
        } else {
            UiTheme.styleNeutralButton(button);
        }
    }

    private enum ButtonStyle {
        PRIMARY,
        NEUTRAL,
        DANGER
    }

    private void addResource() {
        // ResourceDialog zbiera dane od uzytkownika i zwraca gotowy model Resource.
        ResourceDialog dialog = new ResourceDialog(this, null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            repository.add(dialog.getResource());
            // Po zmianie zasobow zapisujemy dane i odswiezamy tabele oraz summary.
            saveResources();
            tableModel.refresh();
            selectLastRow();
            updateSummary();
            statusBar.showMessage("Resource added: " + dialog.getResource().getName());
        }
    }

    private void editResource() {
        // Edycja dziala tylko na aktualnie zaznaczonym wierszu tabeli.
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            showSelectResourceMessage();
            return;
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        Resource existingResource = tableModel.getResourceAt(modelRow);
        ResourceDialog dialog = new ResourceDialog(this, existingResource);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            repository.update(modelRow, dialog.getResource());
            saveResources();
            tableModel.refresh();
            updateDashboardFromSelection();
            updateSummary();
            statusBar.showMessage("Resource updated: " + dialog.getResource().getName());
        }
    }

    private void deleteResource() {
        // Usuwanie wymaga potwierdzenia, zeby przypadkowo nie stracic zasobu.
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            showSelectResourceMessage();
            return;
        }
        int result = JOptionPane.showConfirmDialog(this,
                "Delete selected resource?",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            int modelRow = table.convertRowIndexToModel(selectedRow);
            repository.delete(modelRow);
            saveResources();
            tableModel.refresh();
            updateDashboardFromSelection();
            updateSummary();
            statusBar.showMessage("Resource deleted.");
        }
    }

    private void startMonitoring() {
        // Nie startujemy monitoringu, jezeli nie ma ani jednego zasobu.
        if (repository.findAll().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add at least one resource before starting monitoring.", "No resources", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        monitoringService.start();
        startButton.setEnabled(false);
        stopButton.setEnabled(true);
        updateSummary();
        statusBar.setBusy(true, "Monitoring started.");
    }

    private void stopMonitoring() {
        monitoringService.stop();
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
        updateSummary();
        statusBar.setBusy(false, "Monitoring stopped.");
    }

    @Override
    public void dispose() {
        monitoringService.stop();
        manualCheckExecutor.shutdownNow();
        super.dispose();
    }

    @Override
    public void onCheckFinished(final Resource resource, final CheckResult result) {
        // Wynik kontroli moze przyjsc z watku roboczego, wiec UI aktualizujemy przez SwingUtilities.
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                // Jeden wynik aktualizuje kilka miejsc: tabele, dashboard, historie, alerty i summary.
                tableModel.updateResult(resource, result);
                updateDashboardForResource(resource);
                recordCheck(resource, result);
                processAlert(resource, result);
                processSlaViolation(resource);
                updateSummary();
                statusBar.showMessage("Checked " + resource.getName() + ": " + result.getStatus());
            }
        });
    }

    private void loadResources() {
        // Start aplikacji odtwarza zasoby z H2 albo z CSV fallback.
        try {
            ResourceService.LoadResult result = resourceService.loadResources();
            if (result.isMigratedFromCsv()) {
                statusBar.showMessage("Resources migrated from CSV to H2.");
            } else {
                statusBar.showMessage("Resources loaded: " + result.getCount());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load resources: " + ex.getMessage(),
                    "Storage error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveResources() {
        // Kazda zmiana zasobow jest zapisywana przez ResourceService do H2 i CSV.
        try {
            resourceService.saveResources();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not save resources: " + ex.getMessage(),
                    "Storage error",
                    JOptionPane.ERROR_MESSAGE);
            statusBar.showMessage("Could not save resources.");
        }
    }

    private void loadAlerts() {
        try {
            alertService.loadAlerts();
            updateAlertCenterButtonText();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load alerts: " + ex.getMessage(),
                    "Storage error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void restoreArchivedChecks() {
        try {
            CsvTableData data = historyService.loadChecks();
            for (List<String> row : data.getRows()) {
                restoreArchivedCheck(row);
            }
            tableModel.refresh();
            updateSummary();
            statusBar.showMessage("Archived checks restored: " + data.getRows().size());
        } catch (Exception ex) {
            statusBar.showMessage("Could not restore archived checks.");
            System.err.println("[WATCHDOG HISTORY RESTORE ERROR] " + ex.getMessage());
        }
    }

    private void restoreArchivedCheck(List<String> row) {
        if (row.size() < 6) {
            return;
        }
        Resource resource = findResource(row.get(1), row.get(2));
        if (resource == null) {
            return;
        }
        CheckResult result = new CheckResult(
                MonitoringStatus.valueOf(row.get(3)),
                Long.parseLong(row.get(4)),
                row.get(5),
                LocalDateTime.parse(row.get(0))
        );
        tableModel.restoreResult(resource, result);
    }

    private Resource findResource(String name, String type) {
        for (Resource resource : repository.findAll()) {
            if (resource.getName().equals(name) && resource.getType().name().equals(type)) {
                return resource;
            }
        }
        return null;
    }

    private void recordCheck(Resource resource, CheckResult result) {
        try {
            historyService.recordCheck(resource, result);
        } catch (IOException ex) {
            System.err.println("[WATCHDOG STORAGE ERROR] " + ex.getMessage());
            statusBar.showMessage("Could not archive check result.");
        }
    }

    private void initializeJdbcArchive() {
        statusBar.showMessage(resourceService.initializeStorage());
    }

    private void checkSelectedResourceNow() {
        // Check Now sprawdza tylko zaznaczony zasob.
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            showSelectResourceMessage();
            return;
        }
        final int modelRow = table.convertRowIndexToModel(selectedRow);
        final Resource resource = tableModel.getResourceAt(modelRow);
        checkNowButton.setEnabled(false);
        statusBar.setBusy(true, "Checking " + resource.getName() + "...");
        manualCheckExecutor.submit(new Runnable() {
            @Override
            public void run() {
                try {
                    // Realna kontrola dzieje sie poza watkiem Swing, wiec okno nie zamarza.
                    CheckResult result = resourceChecker.check(resource);
                    onCheckFinished(resource, result);
                } finally {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            checkNowButton.setEnabled(true);
                            if (!monitoringService.isRunning()) {
                                statusBar.setBusy(false, "Manual check finished.");
                            }
                        }
                    });
                }
            }
        });
    }

    private void openDataFolder() {
        try {
            Files.createDirectories(Paths.get("data"));
            Desktop.getDesktop().open(Paths.get("data").toFile());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not open data folder: " + ex.getMessage(),
                    "Storage error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showHistory() {
        try {
            CsvTableDialog dialog = new CsvTableDialog(this, "Check History", historyService.loadChecks());
            dialog.setVisible(true);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load check history: " + ex.getMessage(),
                    "Storage error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showIncidents() {
        try {
            CsvTableDialog dialog = new CsvTableDialog(this, "Incidents", historyService.loadIncidents());
            dialog.setVisible(true);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load incidents: " + ex.getMessage(),
                    "Storage error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showSlaReport() {
        SlaReportDialog dialog = new SlaReportDialog(this, tableModel);
        dialog.setVisible(true);
    }

    private void showAlertCenter() {
        AlertCenterDialog dialog = new AlertCenterDialog(this, alertService.findAll());
        dialog.setVisible(true);
    }

    private void showHelp() {
        AboutDialog dialog = new AboutDialog(this);
        dialog.setVisible(true);
    }

    private void showSettings() {
        SettingsDialog dialog = new SettingsDialog(this, jdbcArchiveStorage);
        dialog.setVisible(true);
    }

    private void clearHistory() {
        int result = JOptionPane.showConfirmDialog(this,
                "Clear check history, incidents, alerts, SLA statistics, and dashboard history? Resources will stay.",
                "Clear history",
                JOptionPane.YES_NO_OPTION);
        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            historyService.clear();
            alertService.clear();
            tableModel.clearRuntimeData();
            slaViolationShownByResource.clear();
            updateAlertCenterButtonText();
            updateDashboardFromSelection();
            updateSummary();
            statusBar.showMessage("History cleared.");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not clear history: " + ex.getMessage(),
                    "Storage error",
                    JOptionPane.ERROR_MESSAGE);
            statusBar.showMessage("Could not clear history.");
        }
    }

    private void importResources() {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            resourceService.importResources(chooser.getSelectedFile().toPath());
            tableModel.refresh();
            updateDashboardFromSelection();
            updateSummary();
            statusBar.showMessage("Resources imported.");
            JOptionPane.showMessageDialog(this,
                    "Resources imported successfully.",
                    "Import resources",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not import resources: " + ex.getMessage(),
                    "Import error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportResources() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("resources-export.csv"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            resourceService.exportResources(chooser.getSelectedFile().toPath());
            statusBar.showMessage("Resources exported.");
            JOptionPane.showMessageDialog(this,
                    "Resources exported successfully.",
                    "Export resources",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not export resources: " + ex.getMessage(),
                    "Export error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addDemoResources() {
        // Przykladowe dane demo sa generowane w ResourceService, a GUI tylko pokazuje wynik.
        int added = resourceService.addDemoResources();
        saveResources();
        tableModel.refresh();
        updateSummary();
        statusBar.showMessage("Demo resources added: " + added);
        JOptionPane.showMessageDialog(this,
                added + " demo resources added. Use Check Now or Start Monitoring to test them.",
                "Demo resources",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void processSlaViolation(Resource resource) {
        // SLA violation pojawia sie, gdy uptime spada ponizej celu ustawionego w zasobie.
        int row = repository.findAll().indexOf(resource);
        if (row < 0) {
            return;
        }
        SlaStatistics statistics = tableModel.getStatisticsAt(row);
        boolean violated = statistics.isSlaViolated(resource.getMonitoringConfig().getSlaTargetPercent());
        if (!violated) {
            slaViolationShownByResource.remove(resource);
            return;
        }
        if (Boolean.TRUE.equals(slaViolationShownByResource.get(resource))) {
            return;
        }
        slaViolationShownByResource.put(resource, Boolean.TRUE);
        JOptionPane.showMessageDialog(this,
                "SLA violation for " + resource.getName()
                        + ": uptime is " + String.format("%.2f", statistics.getUptimePercent())
                        + "%, target is " + String.format("%.2f", resource.getMonitoringConfig().getSlaTargetPercent()) + "%.",
                "SLA violation",
                JOptionPane.WARNING_MESSAGE);
    }

    private void processAlert(Resource resource, CheckResult result) {
        // AlertService decyduje, czy wynik DOWN powinien utworzyc powiadomienie.
        AlertService.AlertNotification notification = alertService.processAlert(resource, result);
        if (notification == null) {
            return;
        }
        updateAlertCenterButtonText();
        if (notification.getChannel() == AlertChannel.GUI) {
            JOptionPane.showMessageDialog(this, notification.getMessage(), "Watchdog alert", JOptionPane.WARNING_MESSAGE);
        }
        if (notification.getStatusMessage() != null) {
            statusBar.showMessage(notification.getStatusMessage());
        }
    }

    private void updateAlertCenterButtonText() {
        int alertCount = alertService.size();
        if (alertCount == 0) {
            alertCenterButton.setText("Alert Center");
        } else {
            alertCenterButton.setText("Alert Center (" + alertCount + ")");
        }
    }

    private void showSelectResourceMessage() {
        JOptionPane.showMessageDialog(this, "Select a resource first.", "No resource selected", JOptionPane.INFORMATION_MESSAGE);
    }

    private void selectLastRow() {
        int lastRow = tableModel.getRowCount() - 1;
        if (lastRow >= 0) {
            int viewRow = table.convertRowIndexToView(lastRow);
            table.setRowSelectionInterval(viewRow, viewRow);
        }
    }

    private void updateDashboardFromSelection() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            dashboardPanel.clear();
            return;
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        dashboardPanel.showResource(
                tableModel.getResourceAt(modelRow),
                tableModel.getStatisticsAt(modelRow),
                tableModel.getHistoryAt(modelRow));
    }

    private void updateDashboardForResource(Resource resource) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        if (tableModel.getResourceAt(modelRow) == resource) {
            updateDashboardFromSelection();
        }
    }

    private void updateSummary() {
        // SummaryPanel liczy ogolny stan systemu: ile zasobow jest UP, DOWN, WARNING i SLA violations.
        int total = tableModel.getRowCount();
        int up = 0;
        int down = 0;
        int warning = 0;
        int slaViolations = 0;

        for (int row = 0; row < total; row++) {
            if (tableModel.getResultAt(row).getStatus() == com.enterprise.monitoring.MonitoringStatus.UP) {
                up++;
            } else if (tableModel.getResultAt(row).getStatus() == com.enterprise.monitoring.MonitoringStatus.DOWN) {
                down++;
            } else if (tableModel.getResultAt(row).getStatus() == com.enterprise.monitoring.MonitoringStatus.WARNING) {
                warning++;
            }

            Resource resource = tableModel.getResourceAt(row);
            if (tableModel.getStatisticsAt(row).isSlaViolated(resource.getMonitoringConfig().getSlaTargetPercent())) {
                slaViolations++;
            }
        }

        summaryPanel.update(total, up, down, warning, slaViolations, monitoringService.isRunning());
    }

    private void applyTableFilters() {
        // Filtr laczy wyszukiwanie tekstowe z filtrem statusu.
        final String searchText = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        final String selectedStatus = String.valueOf(statusFilter.getSelectedItem());

        tableSorter.setRowFilter(new RowFilter<ResourceTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends ResourceTableModel, ? extends Integer> entry) {
                boolean matchesSearch = searchText.isEmpty() || rowContains(entry, searchText);
                boolean matchesStatus = "All statuses".equals(selectedStatus)
                        || selectedStatus.equals(String.valueOf(entry.getValue(4)));
                return matchesSearch && matchesStatus;
            }
        });
        updateDashboardFromSelection();
        statusBar.showMessage("Visible resources: " + table.getRowCount() + " / " + tableModel.getRowCount());
    }

    private boolean rowContains(RowFilter.Entry<? extends ResourceTableModel, ? extends Integer> entry, String searchText) {
        for (int column = 0; column < entry.getValueCount(); column++) {
            Object value = entry.getValue(column);
            if (value != null && String.valueOf(value).toLowerCase().contains(searchText)) {
                return true;
            }
        }
        return false;
    }
}

