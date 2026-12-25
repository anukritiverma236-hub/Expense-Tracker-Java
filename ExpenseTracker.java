import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
/* ===================== INTERFACE ===================== */
interface Trackable {
    double calculateAmount();
}

/* ===================== ABSTRACT CLASS ===================== */
abstract class Expense implements Trackable {

    private int expenseId;
    private String description;
    private double amount;
    private String date;

    public Expense(int expenseId, String description, double amount, String date) {
        this.expenseId = expenseId;
        this.description = description;
        this.amount = amount;
        this.date = date;
    }

    public int getExpenseId()      { return expenseId; }
    public String getDescription() { return description; }
    public double getAmount()      { return amount; }
    public String getDate()        { return date; }

    public abstract String getCategory();
    public abstract String getDetails();
}

/* ===================== SUBCLASSES ===================== */
class FoodExpense extends Expense {

    private String foodType;

    public FoodExpense(int id, String description, double amount, String date, String foodType) {
        super(id, description, amount, date);
        this.foodType = foodType;
    }

    public String getFoodType() { return foodType; }

    @Override public double calculateAmount() { return getAmount(); }
    @Override public String getCategory()     { return "Food"; }
    @Override public String getDetails()      { return foodType; }
}

class TravelExpense extends Expense {

    private String transportMode;

    public TravelExpense(int id, String description, double amount, String date, String transportMode) {
        super(id, description, amount, date);
        this.transportMode = transportMode;
    }

    public String getTransportMode() { return transportMode; }

    @Override public double calculateAmount() { return getAmount(); }
    @Override public String getCategory()     { return "Travel"; }
    @Override public String getDetails()      { return transportMode; }
}

/* ===================== LOGIC / FILE HANDLING ===================== */
class ExpenseManager {

    private static final String FILE_NAME = "expenses.txt";

    private List<Expense> expenses = new ArrayList<>();
    private int nextExpenseId = 1;

    private String clean(String text) {
        return text.replace("|", "/").trim();
    }

    public void addFoodExpense(String desc, String foodType, double amount, String date) {
        expenses.add(new FoodExpense(nextExpenseId++, clean(desc), amount, clean(date), clean(foodType)));
    }

    public void addTravelExpense(String desc, String mode, double amount, String date) {
        expenses.add(new TravelExpense(nextExpenseId++, clean(desc), amount, clean(date), clean(mode)));
    }

    public List<Expense> getExpenses() { return expenses; }

    public boolean deleteExpense(int id) {
        return expenses.removeIf(e -> e.getExpenseId() == id);
    }

    public double calculateTotal() {
        double total = 0;
        for (Expense e : expenses) total += e.calculateAmount();
        return total;
    }

    public double calculateFoodTotal() {
        double total = 0;
        for (Expense e : expenses)
            if (e instanceof FoodExpense) total += e.calculateAmount();
        return total;
    }

    public double calculateTravelTotal() {
        double total = 0;
        for (Expense e : expenses)
            if (e instanceof TravelExpense) total += e.calculateAmount();
        return total;
    }

    public boolean saveToFile() {
        try (FileWriter writer = new FileWriter(FILE_NAME)) {
            for (Expense e : expenses) {
                String type = (e instanceof FoodExpense) ? "FOOD" : "TRAVEL";
                writer.write(type + "|" + e.getExpenseId() + "|" + e.getDescription() + "|"
                        + e.getAmount() + "|" + e.getDate() + "|" + e.getDetails() + "\n");
            }
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    public int loadFromFile() {
        File file = new File(FILE_NAME);
        if (!file.exists()) return 0;

        try (Scanner reader = new Scanner(file)) {
            while (reader.hasNextLine()) {
                String line = reader.nextLine().trim();
                if (line.isEmpty()) continue;
                try {
                    String[] p = line.split("\\|", -1);
                    if (p.length < 6) continue;

                    int id = Integer.parseInt(p[1]);
                    double amount = Double.parseDouble(p[3]);

                    if (p[0].equals("FOOD"))        expenses.add(new FoodExpense(id, p[2], amount, p[4], p[5]));
                    else if (p[0].equals("TRAVEL")) expenses.add(new TravelExpense(id, p[2], amount, p[4], p[5]));
                    else continue;

                    if (id >= nextExpenseId) nextExpenseId = id + 1;
                } catch (NumberFormatException ex) {
                    // skip bad line
                }
            }
        } catch (FileNotFoundException ex) {
            return 0;
        }
        return expenses.size();
    }
}

/* ===================== GUI (FRONTEND) ===================== */
class ExpenseTrackerGUI extends JFrame {

    private final ExpenseManager manager = new ExpenseManager();

    private final JComboBox<String> categoryBox = new JComboBox<>(new String[]{"Food", "Travel"});
    private final JTextField descField   = new JTextField(14);
    private final JLabel     extraLabel  = new JLabel("Food Type:");
    private final JTextField extraField  = new JTextField(12);
    private final JTextField amountField = new JTextField(8);
    private final JTextField dateField   = new JTextField(LocalDate.now().toString(), 9);

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Category", "Description", "Type / Mode", "Amount (Rs.)", "Date"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(tableModel);

    private final JLabel totalLabel  = new JLabel();
    private final JLabel foodLabel   = new JLabel();
    private final JLabel travelLabel = new JLabel();

    public ExpenseTrackerGUI() {
        super("Expense Tracker");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(850, 520);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        add(buildFormPanel(), BorderLayout.NORTH);
        add(buildTablePanel(), BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);

        categoryBox.addActionListener(e ->
            extraLabel.setText(categoryBox.getSelectedItem().equals("Food") ? "Food Type:" : "Transport Mode:"));

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exitApp(); }
        });

        int loaded = manager.loadFromFile();
        refreshTable();
        if (loaded > 0) setTitle("Expense Tracker  -  " + loaded + " saved expense(s) loaded");
    }

    private JPanel buildFormPanel() {
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        form.setBorder(BorderFactory.createTitledBorder("Add New Expense"));

        form.add(new JLabel("Category:"));   form.add(categoryBox);
        form.add(new JLabel("Description:")); form.add(descField);
        form.add(extraLabel);                form.add(extraField);
        form.add(new JLabel("Amount (Rs.):")); form.add(amountField);
        form.add(new JLabel("Date:"));       form.add(dateField);

        JButton addBtn = new JButton("Add Expense");
        addBtn.addActionListener(e -> addExpense());
        form.add(addBtn);
        return form;
    }

    private JScrollPane buildTablePanel() {
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createTitledBorder("All Expenses"));
        return sp;
    }

    private JPanel buildBottomPanel() {
        JPanel totals = new JPanel(new FlowLayout(FlowLayout.LEFT, 25, 6));
        totals.setBorder(BorderFactory.createTitledBorder("Totals"));
        Font bold = totalLabel.getFont().deriveFont(Font.BOLD, 14f);
        for (JLabel l : new JLabel[]{totalLabel, foodLabel, travelLabel}) {
            l.setFont(bold);
            totals.add(l);
        }

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        JButton deleteBtn = new JButton("Delete Selected");
        JButton saveBtn   = new JButton("Save to File");
        JButton exitBtn   = new JButton("Exit");
        deleteBtn.addActionListener(e -> deleteSelected());
        saveBtn.addActionListener(e -> {
            if (manager.saveToFile())
                JOptionPane.showMessageDialog(this, "Expenses saved to expenses.txt");
            else
                error("Error while saving expenses.");
        });
        exitBtn.addActionListener(e -> exitApp());
        buttons.add(deleteBtn); buttons.add(saveBtn); buttons.add(exitBtn);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(totals, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.EAST);
        return bottom;
    }

    private void addExpense() {
        String desc  = descField.getText().trim();
        String extra = extraField.getText().trim();
        String date  = dateField.getText().trim();

        if (desc.isEmpty() || extra.isEmpty() || date.isEmpty()) {
            error("Please fill in all fields.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            error("Invalid amount. Enter a number.");
            return;
        }
        if (amount < 0) {
            error("Amount cannot be negative.");
            return;
        }

        if (categoryBox.getSelectedItem().equals("Food"))
            manager.addFoodExpense(desc, extra, amount, date);
        else
            manager.addTravelExpense(desc, extra, amount, date);

        descField.setText("");
        extraField.setText("");
        amountField.setText("");
        descField.requestFocus();
        refreshTable();
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row == -1) {
            error("Select an expense in the table first.");
            return;
        }
        int id = (int) tableModel.getValueAt(row, 0);
        int ok = JOptionPane.showConfirmDialog(this, "Delete expense ID " + id + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) {
            manager.deleteExpense(id);
            refreshTable();
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        for (Expense e : manager.getExpenses()) {
            tableModel.addRow(new Object[]{
                e.getExpenseId(), e.getCategory(), e.getDescription(),
                e.getDetails(), String.format("%.2f", e.getAmount()), e.getDate()
            });
        }
        totalLabel.setText(String.format("Total: Rs.%.2f", manager.calculateTotal()));
        foodLabel.setText(String.format("Food: Rs.%.2f", manager.calculateFoodTotal()));
        travelLabel.setText(String.format("Travel: Rs.%.2f", manager.calculateTravelTotal()));
    }

    private void exitApp() {
        manager.saveToFile();
        dispose();
        System.exit(0);
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}

/* ===================== MAIN ===================== */
public class ExpenseTracker { {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }

        SwingUtilities.invokeLater(() -> new ExpenseTrackerGUI().setVisible(true));
    }
}
