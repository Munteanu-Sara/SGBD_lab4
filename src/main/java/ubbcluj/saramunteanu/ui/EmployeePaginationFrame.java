package ubbcluj.saramunteanu.ui;

import ubbcluj.saramunteanu.dao.EmployeeDao;
import ubbcluj.saramunteanu.model.Employee;
import ubbcluj.saramunteanu.model.Page;
import ubbcluj.saramunteanu.service.DepartmentCacheService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayDeque;
import java.util.Deque;

public class EmployeePaginationFrame extends JPanel {
    /** Sentinel for first keyset page in back stack (Deque does not allow null). */
    private static final long KEYSET_FIRST_PAGE = 0L;

    private final EmployeeDao employeeDao = new EmployeeDao();
    private final DepartmentCacheService departmentCache = new DepartmentCacheService();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Name", "Email", "Salary", "Dept ID"}, 0);
    private final JTable table = new JTable(tableModel);

    private final JComboBox<String> strategyCombo = new JComboBox<>(new String[]{"OFFSET", "KEYSET"});
    private final JComboBox<Integer> pageSizeCombo = new JComboBox<>(new Integer[]{10, 25, 50, 100});
    private final JLabel pageInfoLabel = new JLabel("Page: -");
    private final JLabel totalLabel = new JLabel("Total: -");
    private final JLabel cacheLabel = new JLabel("Cache: -");
    private final JButton prevBtn = new JButton("Previous");
    private final JButton nextBtn = new JButton("Next");
    private final JButton cacheStatsBtn = new JButton("Cache stats");
    private final JButton loadDeptBtn = new JButton("Incarca dept. #1");

    private int currentPage = 0;
    private long totalEmployees;
    /** Start cursor for keyset page (null = first page). */
    private Long keysetStartCursor = null;
    private final Deque<Long> keysetBackStack = new ArrayDeque<>();
    /** Last id on the currently displayed keyset page (for Next navigation). */
    private Long keysetPageLastId = null;

    public EmployeePaginationFrame() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel paginationBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        paginationBar.add(new JLabel("Strategy:"));
        paginationBar.add(strategyCombo);
        paginationBar.add(new JLabel("Page size:"));
        paginationBar.add(pageSizeCombo);
        paginationBar.add(prevBtn);
        paginationBar.add(nextBtn);
        paginationBar.add(pageInfoLabel);
        paginationBar.add(totalLabel);

        JPanel cacheBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        cacheBar.add(loadDeptBtn);
        cacheBar.add(cacheStatsBtn);
        cacheBar.add(cacheLabel);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(paginationBar);
        JPanel cachePanel = new JPanel(new BorderLayout());
        cachePanel.setBorder(BorderFactory.createTitledBorder("Cache departamente (Lab 4)"));
        cachePanel.add(cacheBar, BorderLayout.CENTER);
        top.add(cachePanel);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        strategyCombo.addActionListener(e -> resetPagination());
        pageSizeCombo.addActionListener(e -> resetPagination());
        prevBtn.addActionListener(e -> goPrevious());
        nextBtn.addActionListener(e -> goNext());
        cacheStatsBtn.addActionListener(e -> showCacheStats());
        loadDeptBtn.addActionListener(e -> loadDepartmentCached());

        pageSizeCombo.setSelectedItem(25);
        refresh();
    }

    private void resetPagination() {
        currentPage = 0;
        keysetStartCursor = null;
        keysetPageLastId = null;
        keysetBackStack.clear();
        refresh();
    }

    private void goPrevious() {
        if (isOffset()) {
            if (currentPage > 0) {
                currentPage--;
                refresh();
            }
        } else {
            if (!keysetBackStack.isEmpty()) {
                long previous = keysetBackStack.pop();
                keysetStartCursor = previous == KEYSET_FIRST_PAGE ? null : previous;
                refresh();
            }
        }
    }

    private void goNext() {
        if (isOffset()) {
            int totalPages = (int) Math.ceil((double) totalEmployees / getPageSize());
            if (currentPage < totalPages - 1) {
                currentPage++;
                refresh();
            }
        } else {
            if (!hasNextKeysetPage()) {
                return;
            }
            keysetBackStack.push(keysetStartCursor == null ? KEYSET_FIRST_PAGE : keysetStartCursor);
            keysetStartCursor = keysetPageLastId;
            refresh();
        }
    }

    private void refresh() {
        try {
            totalEmployees = employeeDao.countAll();
            if (isOffset()) {
                Page<Employee> page = employeeDao.getEmployeesPageOffset(currentPage, getPageSize());
                displayPage(page, currentPage);
            } else {
                Page<Employee> page = employeeDao.getEmployeesAfterKeyset(keysetStartCursor, getPageSize());
                displayPage(page, -1);
            }
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void displayPage(Page<Employee> page, int pageNumber) {
        tableModel.setRowCount(0);
        for (Employee e : page.content()) {
            tableModel.addRow(new Object[]{
                    e.getId(), e.getName(), e.getEmail(), e.getSalary(), e.getDepartmentId()
            });
        }
        int size = getPageSize();
        if (isOffset() && pageNumber >= 0) {
            int totalPages = (int) Math.ceil((double) totalEmployees / size);
            pageInfoLabel.setText("Page: " + (pageNumber + 1) + " / " + Math.max(1, totalPages));
            prevBtn.setEnabled(pageNumber > 0);
            nextBtn.setEnabled(pageNumber < totalPages - 1);
        } else {
            keysetPageLastId = page.lastId();
            pageInfoLabel.setText("Keyset after id: " + (keysetStartCursor == null ? "0" : keysetStartCursor)
                    + "  |  rows: " + page.content().size());
            prevBtn.setEnabled(!keysetBackStack.isEmpty());
            nextBtn.setEnabled(hasNextKeysetPage(page));
        }
        totalLabel.setText("Total records: " + totalEmployees);
        var stats = departmentCache.cacheStatistics();
        cacheLabel.setText(String.format("Cache hit rate: %.1f%%", stats.hitRatePercent()));
    }

    private void showCacheStats() {
        var s = departmentCache.cacheStatistics();
        String hint = (s.hits() + s.misses() == 0)
                ? "\n\n(Incă nu ai folosit cache-ul.\nApasă mai întâi „Incarca dept. #1” de 1–2 ori.)"
                : "";
        JOptionPane.showMessageDialog(this,
                "Hits: " + s.hits() + "\nMisses: " + s.misses() +
                        "\nEvictions: " + s.evictions() + "\nHit rate: " + String.format("%.1f%%", s.hitRatePercent()) + hint,
                "Department cache", JOptionPane.INFORMATION_MESSAGE);
    }

    private void loadDepartmentCached() {
        long start = System.nanoTime();
        var dept = departmentCache.getDepartmentById(1L);
        long ms = (System.nanoTime() - start) / 1_000_000;
        var stats = departmentCache.cacheStatistics();
        JOptionPane.showMessageDialog(this,
                "Department: " + (dept != null ? dept.getName() : "N/A") +
                        "\nLoad time: " + ms + " ms" +
                        "\nHits: " + stats.hits() + ", Misses: " + stats.misses(),
                "Cached department", JOptionPane.INFORMATION_MESSAGE);
        var s = departmentCache.cacheStatistics();
        cacheLabel.setText(String.format("Cache hit rate: %.1f%%", s.hitRatePercent()));
    }

    private boolean isOffset() {
        return "OFFSET".equals(strategyCombo.getSelectedItem());
    }

    private int getPageSize() {
        Object selected = pageSizeCombo.getSelectedItem();
        if (selected instanceof Integer i) {
            return i;
        }
        return 25;
    }

    private boolean hasNextKeysetPage() {
        return keysetPageLastId != null && keysetPageLastId < totalEmployees;
    }

    private boolean hasNextKeysetPage(Page<Employee> page) {
        if (page.content().isEmpty() || page.lastId() == null) {
            return false;
        }
        return page.lastId() < totalEmployees;
    }
}
