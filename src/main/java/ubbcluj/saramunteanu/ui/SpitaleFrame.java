package ubbcluj.saramunteanu.ui;

import ubbcluj.saramunteanu.dao.DatabaseManager;
import ubbcluj.saramunteanu.model.SectieSpital;
import ubbcluj.saramunteanu.model.Spital;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Main desktop window: master-detail view.
 * Master: Spital (hospitals) – CRUD with validation and delete confirmation.
 * Detail: Sectii_Spital (departments) – shown for selected hospital; CRUD with validation and delete confirmation.
 * Database logic is in DatabaseManager (DAO); this class handles UI only.
 */
public class SpitaleFrame extends JPanel {

    private final DatabaseManager db = new DatabaseManager();

    private final DefaultTableModel masterModel = new DefaultTableModel(
            new String[]{"ID", "Hospital name", "Address"}, 0);
    private final DefaultTableModel detailModel = new DefaultTableModel(
            new String[]{"ID", "Section name", "Hospital ID"}, 0);

    private final JTable masterTable = new JTable(masterModel);
    private final JTable detailTable = new JTable(detailModel);
    private final JButton addHospitalBtn = new JButton("Add hospital");
    private final JButton editHospitalBtn = new JButton("Edit hospital");
    private final JButton deleteHospitalBtn = new JButton("Delete hospital");
    private final JButton addSectionBtn = new JButton("Add section");
    private final JButton editSectionBtn = new JButton("Edit section");
    private final JButton deleteSectionBtn = new JButton("Delete section");

    private List<Spital> spitaleCache;
    private List<SectieSpital> sectiiCache;
    private Integer selectedSpitalId;

    public SpitaleFrame() {
        setLayout(new BorderLayout(10, 10));

        masterTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        masterTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onMasterSelectionChanged();
            }
        });

        detailTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        addHospitalBtn.addActionListener(e -> addHospital());
        editHospitalBtn.addActionListener(e -> editHospital());
        deleteHospitalBtn.addActionListener(e -> deleteHospital());
        addSectionBtn.addActionListener(e -> addSection());
        editSectionBtn.addActionListener(e -> editSection());
        deleteSectionBtn.addActionListener(e -> deleteSection());

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JScrollPane masterScroll = new JScrollPane(masterTable);
        masterScroll.setPreferredSize(new Dimension(650, 140));
        masterScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        JPanel masterPanel = new JPanel(new BorderLayout(5, 5));
        masterPanel.setBorder(BorderFactory.createTitledBorder("Hospitals (master)"));
        masterPanel.add(masterScroll, BorderLayout.CENTER);
        JPanel masterButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        masterButtons.add(addHospitalBtn);
        masterButtons.add(editHospitalBtn);
        masterButtons.add(deleteHospitalBtn);
        masterPanel.add(masterButtons, BorderLayout.SOUTH);
        main.add(masterPanel, BorderLayout.NORTH);

        JScrollPane detailScroll = new JScrollPane(detailTable);
        detailScroll.setPreferredSize(new Dimension(650, 180));
        detailScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        JPanel detailPanel = new JPanel(new BorderLayout(5, 5));
        detailPanel.setBorder(BorderFactory.createTitledBorder("Departments (detail) – select a hospital above"));
        detailPanel.add(detailScroll, BorderLayout.CENTER);
        JPanel detailButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        detailButtons.add(addSectionBtn);
        detailButtons.add(editSectionBtn);
        detailButtons.add(deleteSectionBtn);
        detailPanel.add(detailButtons, BorderLayout.SOUTH);
        main.add(detailPanel, BorderLayout.CENTER);

        add(main, BorderLayout.CENTER);
        loadMaster();
    }

    private void loadMaster() {
        try {
            spitaleCache = db.getAllSpitale();
            masterModel.setRowCount(0);
            for (Spital s : spitaleCache) {
                masterModel.addRow(new Object[]{s.getCodSpital(), s.getNumeSpital(), s.getAdresa()});
            }
            selectedSpitalId = null;
            detailModel.setRowCount(0);
            sectiiCache = null;
            setDetailButtonsEnabled(false);
            setMasterButtonsEnabled(true);
            // Select first hospital so the departments table shows data immediately
            if (masterModel.getRowCount() > 0) {
                masterTable.getSelectionModel().setSelectionInterval(0, 0);
            }
        } catch (RuntimeException ex) {
            showDbError(ex);
        }
    }

    private void onMasterSelectionChanged() {
        int row = masterTable.getSelectedRow();
        if (row < 0) {
            selectedSpitalId = null;
            detailModel.setRowCount(0);
            sectiiCache = null;
            setDetailButtonsEnabled(false);
            return;
        }
        selectedSpitalId = (Integer) masterModel.getValueAt(row, 0);
        loadDetail();
        setDetailButtonsEnabled(true);
    }

    private void loadDetail() {
        if (selectedSpitalId == null) return;
        try {
            sectiiCache = db.getSectiiBySpital(selectedSpitalId);
            detailModel.setRowCount(0);
            for (SectieSpital s : sectiiCache) {
                detailModel.addRow(new Object[]{s.getCodSectie(), s.getNumeSectie(), s.getCodSpital()});
            }
        } catch (RuntimeException ex) {
            showDbError(ex);
        }
    }

    private void setDetailButtonsEnabled(boolean enabled) {
        addSectionBtn.setEnabled(enabled);
        editSectionBtn.setEnabled(enabled);
        deleteSectionBtn.setEnabled(enabled);
    }

    private void setMasterButtonsEnabled(boolean enabled) {
        addHospitalBtn.setEnabled(enabled);
        editHospitalBtn.setEnabled(enabled);
        deleteHospitalBtn.setEnabled(enabled);
    }

    private void addHospital() {
        String nume = JOptionPane.showInputDialog(this, "Hospital name:", "Add hospital", JOptionPane.QUESTION_MESSAGE);
        if (nume == null) return;
        nume = nume.trim();
        if (nume.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Hospital name is mandatory.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String adresa = JOptionPane.showInputDialog(this, "Address (optional):", "Add hospital", JOptionPane.QUESTION_MESSAGE);
        if (adresa == null) return;
        try {
            db.insertSpital(nume, adresa.trim());
            JOptionPane.showMessageDialog(this, "Hospital added successfully.");
            loadMaster();
        } catch (RuntimeException ex) {
            showDbError(ex);
        }
    }

    private void editHospital() {
        int row = masterTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a hospital to edit.", "Edit", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int codSpital = (Integer) masterModel.getValueAt(row, 0);
        String currentNume = (String) masterModel.getValueAt(row, 1);
        String currentAdresa = (String) masterModel.getValueAt(row, 2);
        String nume = JOptionPane.showInputDialog(this, "Hospital name:", currentNume);
        if (nume == null) return;
        nume = nume.trim();
        if (nume.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Hospital name is mandatory.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String adresa = JOptionPane.showInputDialog(this, "Address (optional):", currentAdresa != null ? currentAdresa : "");
        if (adresa == null) return;
        try {
            db.updateSpital(codSpital, nume, adresa.trim());
            JOptionPane.showMessageDialog(this, "Hospital updated successfully.");
            loadMaster();
        } catch (RuntimeException ex) {
            showDbError(ex);
        }
    }

    private void deleteHospital() {
        int row = masterTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a hospital to delete.", "Delete", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int codSpital = (Integer) masterModel.getValueAt(row, 0);
        String nume = (String) masterModel.getValueAt(row, 1);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete hospital \"" + nume + "\"? All its departments will be deleted too.",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            db.deleteSpital(codSpital);
            JOptionPane.showMessageDialog(this, "Hospital deleted successfully.");
            loadMaster();
        } catch (RuntimeException ex) {
            showDbError(ex);
        }
    }

    private void addSection() {
        if (selectedSpitalId == null) return;
        String nume = JOptionPane.showInputDialog(this, "Section name:", "Add section", JOptionPane.QUESTION_MESSAGE);
        if (nume == null) return;
        nume = nume.trim();
        if (nume.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Section name is mandatory.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            db.insertSectie(nume, selectedSpitalId);
            JOptionPane.showMessageDialog(this, "Section added successfully.");
            loadDetail();
        } catch (RuntimeException ex) {
            showDbError(ex);
        }
    }

    private void editSection() {
        int row = detailTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a section to edit.", "Edit", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int codSectie = (Integer) detailModel.getValueAt(row, 0);
        String current = (String) detailModel.getValueAt(row, 1);
        String nume = JOptionPane.showInputDialog(this, "Section name:", current);
        if (nume == null) return;
        nume = nume.trim();
        if (nume.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Section name is mandatory.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            db.updateSectie(codSectie, nume);
            JOptionPane.showMessageDialog(this, "Section updated successfully.");
            loadDetail();
        } catch (RuntimeException ex) {
            showDbError(ex);
        }
    }

    private void deleteSection() {
        int row = detailTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a section to delete.", "Delete", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int codSectie = (Integer) detailModel.getValueAt(row, 0);
        String nume = (String) detailModel.getValueAt(row, 1);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete section \"" + nume + "\"?",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            db.deleteSectie(codSectie);
            JOptionPane.showMessageDialog(this, "Section deleted successfully.");
            loadDetail();
        } catch (RuntimeException ex) {
            showDbError(ex);
        }
    }

    /**
     * Shows user-friendly messages for database errors (including constraint violations).
     */
    private void showDbError(RuntimeException ex) {
        String msg = ex.getMessage();
        if (msg == null) msg = "Database error.";
        if (msg.contains("foreign key") || msg.contains("violates foreign key") || msg.contains("constraint") || msg.contains("unique")) {
            msg = "Operation not allowed: this record is linked to other data, or the reference is invalid, or a duplicate value was entered.";
        } else if (msg.contains("connection") || msg.contains("refused")) {
            msg = "Cannot connect to the database. Check that PostgreSQL is running and connection settings in src/main/resources/database.properties (host, port, database name, user, password).";
        }
        JOptionPane.showMessageDialog(this, msg, "Database error", JOptionPane.ERROR_MESSAGE);
    }
}
