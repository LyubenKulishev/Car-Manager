package cars;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Main application window: menu bar, search bar, table with the cars and a status bar.
 *
 *   Data menu:  Add car (INSERT) | Edit selected (UPDATE) | Delete selected (DELETE) | Refresh (SELECT)
 */
public class MainWindow extends JFrame {

    private static final String[] COLUMNS = {
            "ID", "Brand", "Model", "Year", "Color", "Fuel", "Mileage (km)", "Price (EUR)"
    };

    private final CarDao dao = new CarDao();

    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;   // editing is done through the dialog, not in the table
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JTextField tfSearch = new JTextField(20);
    private final JLabel statusLabel = new JLabel(" ");

    // Actions are shared by the menu items and the buttons
    private final Action addAction = new AbstractAction("Add car...") {
        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
            addCar();
        }
    };
    private final Action editAction = new AbstractAction("Edit selected...") {
        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
            editSelected();
        }
    };
    private final Action deleteAction = new AbstractAction("Delete selected") {
        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
            deleteSelected();
        }
    };
    private final Action refreshAction = new AbstractAction("Refresh") {
        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
            tfSearch.setText("");
            loadData();
        }
    };

    public MainWindow() {
        super("Cars Manager - " + AppInfo.STUDENT_NAME + " (" + AppInfo.FACULTY_NUMBER + ")");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 480);
        setLocationRelativeTo(null);

        setJMenuBar(createMenuBar());
        add(createSearchPanel(), BorderLayout.NORTH);
        add(createTablePanel(), BorderLayout.CENTER);
        add(createBottomPanel(), BorderLayout.SOUTH);

        updateActionsState();
        loadData();
    }

    // ------------------------------------------------------------------ UI construction

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        // File menu
        JMenu fileMenu = new JMenu("File");
        fileMenu.setMnemonic(KeyEvent.VK_F);
        JMenuItem exitItem = new JMenuItem("Exit", KeyEvent.VK_X);
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);

        // Data menu
        JMenu dataMenu = new JMenu("Data");
        dataMenu.setMnemonic(KeyEvent.VK_D);

        JMenuItem addItem = new JMenuItem(addAction);
        addItem.setMnemonic(KeyEvent.VK_A);
        addItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, KeyEvent.CTRL_DOWN_MASK));

        JMenuItem editItem = new JMenuItem(editAction);
        editItem.setMnemonic(KeyEvent.VK_E);
        editItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, KeyEvent.CTRL_DOWN_MASK));

        JMenuItem deleteItem = new JMenuItem(deleteAction);
        deleteItem.setMnemonic(KeyEvent.VK_D);
        deleteItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0));

        JMenuItem refreshItem = new JMenuItem(refreshAction);
        refreshItem.setMnemonic(KeyEvent.VK_R);
        refreshItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));

        dataMenu.add(addItem);
        dataMenu.add(editItem);
        dataMenu.add(deleteItem);
        dataMenu.addSeparator();
        dataMenu.add(refreshItem);
        menuBar.add(dataMenu);

        // Help menu
        JMenu helpMenu = new JMenu("Help");
        helpMenu.setMnemonic(KeyEvent.VK_H);
        JMenuItem aboutItem = new JMenuItem("About", KeyEvent.VK_A);
        aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Cars Manager\nJava Swing + JDBC + MS SQL Server\nCoursework project\n\n"
                        + AppInfo.STUDENT_NAME + "\nFaculty No. " + AppInfo.FACULTY_NUMBER,
                "About", JOptionPane.INFORMATION_MESSAGE));
        helpMenu.add(aboutItem);
        menuBar.add(helpMenu);

        return menuBar;
    }

    private JPanel createSearchPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnSearch = new JButton("Search");
        JButton btnClear = new JButton("Clear");

        panel.add(new JLabel("Brand / model:"));
        panel.add(tfSearch);
        panel.add(btnSearch);
        panel.add(btnClear);

        btnSearch.addActionListener(e -> loadData());
        tfSearch.addActionListener(e -> loadData());          // Enter in the text field
        btnClear.addActionListener(e -> refreshAction.actionPerformed(null));
        return panel;
    }

    private JScrollPane createTablePanel() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);                   // click on a header to sort
        table.setRowHeight(table.getFontMetrics(table.getFont()).getHeight() + 8);   // follows the font size
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(3).setMaxWidth(70);

        table.getSelectionModel().addListSelectionListener(e -> updateActionsState());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {                 // double click = edit
                    editSelected();
                }
            }
        });
        return new JScrollPane(table);
    }

    private JPanel createBottomPanel() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(new JButton(addAction));
        buttons.add(new JButton(editAction));
        buttons.add(new JButton(deleteAction));
        buttons.add(new JButton(refreshAction));

        statusLabel.setBorder(BorderFactory.createEmptyBorder(2, 10, 6, 10));

        // student details, always visible at the bottom right
        JLabel studentLabel = new JLabel(AppInfo.studentLabel());
        studentLabel.setFont(studentLabel.getFont().deriveFont(java.awt.Font.BOLD));
        studentLabel.setBorder(BorderFactory.createEmptyBorder(2, 10, 6, 10));

        JPanel statusRow = new JPanel(new BorderLayout());
        statusRow.add(statusLabel, BorderLayout.WEST);
        statusRow.add(studentLabel, BorderLayout.EAST);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(statusRow, BorderLayout.SOUTH);
        return bottom;
    }

    /** Edit/Delete are enabled only when a row is selected. */
    private void updateActionsState() {
        boolean selected = table.getSelectedRow() >= 0;
        editAction.setEnabled(selected);
        deleteAction.setEnabled(selected);
    }

    // ------------------------------------------------------------------ operations

    /** SELECT: reloads the table from the database (applying the search text, if any). */
    private void loadData() {
        try {
            List<Car> cars = dao.findAll(tfSearch.getText());
            tableModel.setRowCount(0);
            for (Car c : cars) {
                tableModel.addRow(new Object[]{
                        c.getId(), c.getBrand(), c.getModel(), c.getProductionYear(),
                        c.getColor() == null ? "" : c.getColor(),
                        c.getFuelType(), c.getMileageKm(),
                        c.getPrice().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
                });
            }
            statusLabel.setText(cars.size() + " car(s) loaded  |  " + DbConfig.describe());
        } catch (SQLException ex) {
            tableModel.setRowCount(0);
            statusLabel.setText("Not connected  |  " + DbConfig.describe());
            showError("Could not load data", ex);
        }
        updateActionsState();
    }

    /** INSERT */
    private void addCar() {
        Car car = new CarDialog(this, "Add car", null).showDialog();
        if (car == null) {
            return;
        }
        try {
            dao.insert(car);
            loadData();
            statusLabel.setText("Car added.  |  " + DbConfig.describe());
        } catch (SQLException ex) {
            showError("Could not add the car", ex);
        }
    }

    /** UPDATE */
    private void editSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);      // the table may be sorted
        Car current = readCarFromRow(modelRow);

        Car edited = new CarDialog(this, "Edit car #" + current.getId(), current).showDialog();
        if (edited == null) {
            return;
        }
        try {
            if (dao.update(edited) == 0) {
                JOptionPane.showMessageDialog(this, "The car no longer exists in the database.",
                        "Not found", JOptionPane.WARNING_MESSAGE);
            }
            loadData();
        } catch (SQLException ex) {
            showError("Could not update the car", ex);
        }
    }

    /** DELETE */
    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        int id = (Integer) tableModel.getValueAt(modelRow, 0);
        String name = tableModel.getValueAt(modelRow, 1) + " " + tableModel.getValueAt(modelRow, 2);

        int answer = JOptionPane.showConfirmDialog(this,
                "Delete car #" + id + " (" + name + ")?",
                "Confirm delete", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            dao.delete(id);
            loadData();
        } catch (SQLException ex) {
            showError("Could not delete the car", ex);
        }
    }

    // ------------------------------------------------------------------ helpers

    private Car readCarFromRow(int modelRow) {
        return new Car(
                (Integer) tableModel.getValueAt(modelRow, 0),
                (String) tableModel.getValueAt(modelRow, 1),
                (String) tableModel.getValueAt(modelRow, 2),
                (Integer) tableModel.getValueAt(modelRow, 3),
                emptyToNull((String) tableModel.getValueAt(modelRow, 4)),
                (String) tableModel.getValueAt(modelRow, 5),
                (Integer) tableModel.getValueAt(modelRow, 6),
                new java.math.BigDecimal(((String) tableModel.getValueAt(modelRow, 7)).replace(',', '.')));
    }

    private static String emptyToNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    private void showError(String title, SQLException ex) {
        JOptionPane.showMessageDialog(this,
                title + ":\n" + ex.getMessage()
                        + "\n\nCheck db.properties and that SQL Server is running and reachable over TCP/IP."
                        + "\n(SQL Server LocalDB, i.e. (localdb)\\MSSQLLocalDB, is not supported by the JDBC driver.)",
                "Database error", JOptionPane.ERROR_MESSAGE);
    }
}
