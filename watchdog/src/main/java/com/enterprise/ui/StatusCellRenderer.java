package com.enterprise.ui;


import com.enterprise.monitoring.MonitoringStatus;

import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

/**
 * Renderer komorek tabeli zasobow.
 *
 * <p>Klasa zmienia kolor tla wiersza na podstawie aktualnego statusu zasobu
 * oraz informacji, czy zostal naruszony cel SLA.</p>
 */
public class StatusCellRenderer extends DefaultTableCellRenderer {
    // Kolor dla zasobu, ktory dziala poprawnie.
    private static final Color UP = new Color(210, 245, 222);

    // Kolor dla zasobu, ktory jest niedostepny.
    private static final Color DOWN = new Color(255, 218, 218);

    // Kolor ostrzegawczy, uzywany dla WARNING albo naruszenia SLA.
    private static final Color WARNING = new Color(255, 241, 194);

    // Kolor domyslny dla zasobow jeszcze niesprawdzonych.
    private static final Color UNKNOWN = new Color(238, 238, 238);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        // Najpierw pozwalamy klasie bazowej przygotowac standardowy komponent komorki.
        Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

        // Zaznaczonego wiersza nie kolorujemy recznie, bo Swing sam pokazuje zaznaczenie.
        if (isSelected) {
            return component;
        }

        // JTable moze byc filtrowana lub sortowana, dlatego indeks widoku trzeba zamienic na indeks modelu.
        ResourceTableModel model = (ResourceTableModel) table.getModel();
        int modelRow = table.convertRowIndexToModel(row);

        // Status pochodzi z ostatniego wyniku kontroli danego zasobu.
        MonitoringStatus status = model.getResultAt(modelRow).getStatus();

        // SLA liczymy osobno: zasob moze byc aktualnie UP, ale miec zbyt niski uptime historyczny.
        boolean slaViolated = model.getStatisticsAt(modelRow).isSlaViolated(
                model.getResourceAt(modelRow).getMonitoringConfig().getSlaTargetPercent());

        // UP jest zielony, chyba ze statystyki pokazuja naruszenie SLA.
        if (status == MonitoringStatus.UP) {
            component.setBackground(slaViolated ? WARNING : UP);

        // DOWN oznacza realny problem, dlatego dostaje czerwone tlo.
        } else if (status == MonitoringStatus.DOWN) {
            component.setBackground(DOWN);

        // WARNING oznacza stan posredni lub ostrzegawczy.
        } else if (status == MonitoringStatus.WARNING) {
            component.setBackground(WARNING);

        // UNKNOWN jest uzywany przed pierwsza kontrola.
        } else {
            component.setBackground(UNKNOWN);
        }
        return component;
    }
}

