package ubbcluj.saramunteanu.ui;

import ubbcluj.saramunteanu.health.DatabaseHealthCheck;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

public class MainApplicationFrame extends JFrame {
    public MainApplicationFrame() {
        setTitle("SGBD Lab 3 + Lab 4 - Spitale & Performance");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 650);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Lab 3 - Spitale", new SpitaleFrame());
        tabs.addTab("Lab 4 - Paginare angajati", new EmployeePaginationFrame());

        JPanel healthPanel = new JPanel(new BorderLayout());
        JTextArea healthArea = new JTextArea();
        healthArea.setEditable(false);
        JButton refreshHealth = new JButton("Refresh health check");
        refreshHealth.addActionListener(e -> healthArea.setText(formatHealth(new DatabaseHealthCheck().check())));
        refreshHealth.doClick();
        healthPanel.add(new JScrollPane(healthArea), BorderLayout.CENTER);
        healthPanel.add(refreshHealth, BorderLayout.SOUTH);
        tabs.addTab("Lab 4 - Health check DB", healthPanel);

        setContentPane(tabs);
    }

    private static String formatHealth(Map<String, Object> check) {
        StringBuilder sb = new StringBuilder("Database Health Check\n========================\n");
        check.forEach((k, v) -> sb.append(k).append(": ").append(v).append('\n'));
        return sb.toString();
    }
}
