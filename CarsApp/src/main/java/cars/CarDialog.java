package cars;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Year;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Modal form used both for adding a new car (INSERT) and editing an existing one (UPDATE).
 * Call showDialog(): it returns the entered Car, or null if the user pressed Cancel.
 */
public class CarDialog extends JDialog {

    private final JTextField tfBrand = new JTextField(20);
    private final JTextField tfModel = new JTextField(20);
    private final JTextField tfYear = new JTextField(6);
    private final JTextField tfColor = new JTextField(20);
    private final JComboBox<String> cbFuel =
            new JComboBox<>(CarValidator.FUEL_TYPES.toArray(new String[0]));
    private final JTextField tfMileage = new JTextField(10);
    private final JTextField tfPrice = new JTextField(10);

    private final int carId;     // 0 when adding a new car
    private Car result;          // null until OK is pressed with valid data

    /** @param existing the car to edit, or null to create a new one */
    public CarDialog(Frame owner, String title, Car existing) {
        super(owner, title, true);
        this.carId = existing == null ? 0 : existing.getId();

        if (existing != null) {
            tfBrand.setText(existing.getBrand());
            tfModel.setText(existing.getModel());
            tfYear.setText(String.valueOf(existing.getProductionYear()));
            tfColor.setText(existing.getColor() == null ? "" : existing.getColor());
            cbFuel.setSelectedItem(existing.getFuelType());
            tfMileage.setText(String.valueOf(existing.getMileageKm()));
            tfPrice.setText(existing.getPrice().toPlainString());
        } else {
            tfYear.setText(String.valueOf(Year.now().getValue()));
            tfMileage.setText("0");
        }

        buildForm();
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));

        addRow(form, 0, "Brand *", tfBrand);
        addRow(form, 1, "Model *", tfModel);
        addRow(form, 2, "Production year *", tfYear);
        addRow(form, 3, "Color", tfColor);
        addRow(form, 4, "Fuel type *", cbFuel);
        addRow(form, 5, "Mileage (km) *", tfMileage);
        addRow(form, 6, "Price (EUR) *", tfPrice);

        JButton btnOk = new JButton("Save");
        JButton btnCancel = new JButton("Cancel");
        btnOk.addActionListener(e -> onSave());
        btnCancel.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(btnOk);
        buttons.add(btnCancel);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(btnOk);   // Enter = Save
    }

    private void addRow(JPanel panel, int row, String label, java.awt.Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        panel.add(new JLabel(label), c);

        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        panel.add(field, c);
    }

    /** Validates the input; on success stores the Car in "result" and closes the dialog. */
    private void onSave() {
        try {
            result = CarValidator.parse(carId,
                    tfBrand.getText(), tfModel.getText(), tfYear.getText(), tfColor.getText(),
                    (String) cbFuel.getSelectedItem(), tfMileage.getText(), tfPrice.getText());
            dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid input", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** Shows the dialog (blocks until closed). Returns the entered car or null if cancelled. */
    public Car showDialog() {
        result = null;
        setVisible(true);
        return result;
    }
}
