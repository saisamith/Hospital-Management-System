import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import com.formdev.flatlaf.FlatDarculaLaf;
import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.TimePicker;

public class ProClinicManager {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(new FlatDarculaLaf());
        } catch (UnsupportedLookAndFeelException e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new LoginChoiceFrame().setVisible(true);
            }
        });
    }

    // --- UTILITY & MANAGER CLASSES ---
    private static class DatabaseManager {
        private static final String DB_URL = "jdbc:mysql://localhost:3306/clinic_management";
        private static final String DB_USER = "root";
        private static final String DB_PASSWORD = "@Ak070707";

        public static Connection getConnection() throws SQLException {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        }
    }

    private static class User {
        int id; String username; String role;
        public User(int id, String username, String role) { this.id = id; this.username = username; this.role = role; }
    }

    private static class Doctor {
        int id; int userId; String name; String specialty;
        @Override public String toString() { return name + " - " + specialty; }
    }

    private static class Patient {
        int id; int userId; String name;
    }

    private static class SessionManager {
        private static User currentUser;
        public static void login(User user) { currentUser = user; }
        public static void logout() { currentUser = null; }
        public static User getCurrentUser() { return currentUser; }
        public static boolean hasRole(String... roles) {
            if (currentUser == null) return false;
            for (String r : roles) if (currentUser.role.equalsIgnoreCase(r)) return true;
            return false;
        }
    }

    // --- LOGIN FLOW FRAMES ---
    public static class LoginChoiceFrame extends JFrame {
        public LoginChoiceFrame() {
            setTitle("Welcome to Pro Clinic Manager");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(700, 450);
            setLocationRelativeTo(null);
            setLayout(new BorderLayout(10, 10));

            JLabel titleLabel = new JLabel("Select Your Role to Login", SwingConstants.CENTER);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
            titleLabel.setBorder(new EmptyBorder(40, 0, 20, 0));
            add(titleLabel, BorderLayout.NORTH);

            JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 30, 20));
            buttonPanel.setBorder(new EmptyBorder(20, 50, 80, 50));
            buttonPanel.add(createRoleButton("Patient", new ActionListener() {
                public void actionPerformed(ActionEvent e) { new RoleLoginFrame("Patient").setVisible(true); dispose(); }
            }));
            buttonPanel.add(createRoleButton("Doctor", new ActionListener() {
                public void actionPerformed(ActionEvent e) { new RoleLoginFrame("Doctor").setVisible(true); dispose(); }
            }));
            buttonPanel.add(createRoleButton("Admin", new ActionListener() {
                public void actionPerformed(ActionEvent e) { new AdminLoginFrame().setVisible(true); dispose(); }
            }));
            add(buttonPanel, BorderLayout.CENTER);
        }

        private JButton createRoleButton(String text, ActionListener action) {
            JButton button = new JButton(text);
            button.setFont(new Font("Segoe UI", Font.BOLD, 20));
            button.addActionListener(action);
            return button;
        }
    }

    public static class AdminLoginFrame extends JFrame {
        public AdminLoginFrame() {
            setTitle("Admin Login");
            setSize(400, 250);
            setLocationRelativeTo(null);
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setLayout(new BorderLayout(10, 10));

            add(new JLabel("Enter Admin Password", SwingConstants.CENTER), BorderLayout.NORTH);
            final JPasswordField passwordField = new JPasswordField();
            passwordField.setHorizontalAlignment(SwingConstants.CENTER);
            add(passwordField, BorderLayout.CENTER);

            JButton loginButton = new JButton("Login");
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
            buttonPanel.add(loginButton);
            add(buttonPanel, BorderLayout.SOUTH);

            ActionListener loginAction = new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    if ("12345678".equals(new String(passwordField.getPassword()))) {
                        SessionManager.login(new User(1, "Admin", "admin")); // Hardcoded admin user
                        new MainApplicationFrame().setVisible(true);
                        dispose();
                    } else {
                        JOptionPane.showMessageDialog(AdminLoginFrame.this, "Incorrect Password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            loginButton.addActionListener(loginAction);
            passwordField.addActionListener(loginAction);
        }
    }

    public static class RoleLoginFrame extends JFrame {
        public RoleLoginFrame(final String role) {
            setTitle(role + " Portal");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(450, "Patient".equals(role) ? 500 : 350);
            setLocationRelativeTo(null);

            JTabbedPane tabbedPane = new JTabbedPane();
            tabbedPane.addTab("Login", createLoginPanel(role));
            if ("Patient".equals(role)) {
                tabbedPane.addTab("Register", createPatientRegisterPanel());
            }
            add(tabbedPane);
        }

        private JPanel createLoginPanel(final String role) {
            JPanel panel = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(5, 5, 5, 5); gbc.fill = GridBagConstraints.HORIZONTAL;

            final JComboBox<Doctor> doctorCombo = new JComboBox<Doctor>();
            final JTextField usernameField = new JTextField(20);
            final JPasswordField passwordField = new JPasswordField(20);

            if ("Doctor".equals(role)) {
                gbc.gridx=0; gbc.gridy=0; panel.add(new JLabel("Doctor:"), gbc);
                gbc.gridx=1; gbc.gridy=0; panel.add(doctorCombo, gbc);
                loadDoctorsIntoComboBox(doctorCombo);
            } else {
                gbc.gridx=0; gbc.gridy=0; panel.add(new JLabel("Username:"), gbc);
                gbc.gridx=1; gbc.gridy=0; panel.add(usernameField, gbc);
            }
            gbc.gridx=0; gbc.gridy=1; panel.add(new JLabel("Password:"), gbc);
            gbc.gridx=1; gbc.gridy=1; panel.add(passwordField, gbc);

            JButton loginButton = new JButton("Login");
            gbc.gridx=1; gbc.gridy=2; panel.add(loginButton, gbc);

            loginButton.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    String username = "Doctor".equals(role) ? "dr_" + ((Doctor)doctorCombo.getSelectedItem()).name.toLowerCase() : usernameField.getText();
                    String password = new String(passwordField.getPassword());
                    performLogin(username, password);
                }
            });
            return panel;
        }

        private JPanel createPatientRegisterPanel() {
            JPanel panel = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(5, 5, 5, 5); gbc.fill = GridBagConstraints.HORIZONTAL;

            final JTextField regUser = new JTextField();
            final JPasswordField regPass = new JPasswordField();
            final JTextField regName = new JTextField();
            final DatePicker regDob = new DatePicker();
            final JTextField regPhone = new JTextField();

            gbc.gridx=0; gbc.gridy=0; panel.add(new JLabel("Username:"), gbc);
            gbc.gridx=1; gbc.gridy=0; panel.add(regUser, gbc);
            gbc.gridx=0; gbc.gridy=1; panel.add(new JLabel("Password:"), gbc);
            gbc.gridx=1; gbc.gridy=1; panel.add(regPass, gbc);
            gbc.gridx=0; gbc.gridy=2; panel.add(new JLabel("Full Name:"), gbc);
            gbc.gridx=1; gbc.gridy=2; panel.add(regName, gbc);
            gbc.gridx=0; gbc.gridy=3; panel.add(new JLabel("Date of Birth:"), gbc);
            gbc.gridx=1; gbc.gridy=3; panel.add(regDob, gbc);
            gbc.gridx=0; gbc.gridy=4; panel.add(new JLabel("Phone:"), gbc);
            gbc.gridx=1; gbc.gridy=4; panel.add(regPhone, gbc);

            JButton registerButton = new JButton("Register");
            gbc.gridx=1; gbc.gridy=5; panel.add(registerButton, gbc);

            registerButton.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    performRegistration(regUser.getText(), new String(regPass.getPassword()),
                            regName.getText(), regDob.getDate(), regPhone.getText());
                }
            });
            return panel;
        }

        private void performLogin(String username, String password) {
            String sql = "SELECT id, username, role FROM users WHERE username = ? AND password = ?";
            try (Connection conn = DatabaseManager.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, username);
                pstmt.setString(2, password);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    SessionManager.login(new User(rs.getInt("id"), rs.getString("username"), rs.getString("role")));
                    new MainApplicationFrame().setVisible(true);
                    dispose();
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid Credentials.", "Login Failed", JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void performRegistration(String username, String password, String name, LocalDate dob, String phone) {
            if (username.isEmpty() || password.isEmpty() || name.isEmpty() || dob == null) {
                JOptionPane.showMessageDialog(this, "All fields are required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Connection conn = null;
            try {
                conn = DatabaseManager.getConnection();
                conn.setAutoCommit(false); // Start transaction

                int userId = -1;
                // 1. Insert into users table
                String userSql = "INSERT INTO users (username, password, role) VALUES (?, ?, 'patient')";
                try (PreparedStatement userPstmt = conn.prepareStatement(userSql, Statement.RETURN_GENERATED_KEYS)) {
                    userPstmt.setString(1, username);
                    userPstmt.setString(2, password);
                    userPstmt.executeUpdate();
                    ResultSet rs = userPstmt.getGeneratedKeys();
                    if (rs.next()) userId = rs.getInt(1);
                }

                // 2. Insert into patients table
                String patientSql = "INSERT INTO patients (user_id, name, dob, phone) VALUES (?, ?, ?, ?)";
                try (PreparedStatement patientPstmt = conn.prepareStatement(patientSql)) {
                    patientPstmt.setInt(1, userId);
                    patientPstmt.setString(2, name);
                    patientPstmt.setDate(3, java.sql.Date.valueOf(dob));
                    patientPstmt.setString(4, phone);
                    patientPstmt.executeUpdate();
                }
                conn.commit();
                JOptionPane.showMessageDialog(this, "Registration successful!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                try { if (conn != null) conn.rollback(); } catch (SQLException e) { e.printStackTrace(); }
                JOptionPane.showMessageDialog(this, "Registration failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            } finally {
                try { if (conn != null) conn.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
            }
        }

        private void loadDoctorsIntoComboBox(JComboBox<Doctor> doctorCombo) {
            try (Connection conn = DatabaseManager.getConnection(); Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM doctors ORDER BY name")) {
                while (rs.next()) {
                    Doctor d = new Doctor();
                    d.id = rs.getInt("id");
                    d.userId = rs.getInt("user_id");
                    d.name = rs.getString("name");
                    d.specialty = rs.getString("specialty");
                    doctorCombo.addItem(d);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // --- MAIN APPLICATION FRAME & PANELS ---
    public static class MainApplicationFrame extends JFrame {
        public MainApplicationFrame() {
            setTitle("Pro Clinic Manager - " + SessionManager.getCurrentUser().role.toUpperCase());
            setSize(1200, 700);
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setLocationRelativeTo(null);
            setLayout(new BorderLayout());

            // Simple welcome panel for all roles
            JLabel welcomeLabel = new JLabel("Welcome, " + SessionManager.getCurrentUser().username, SwingConstants.CENTER);
            welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));

            JPanel mainPanel;
            if (SessionManager.hasRole("patient")) {
                mainPanel = new PatientDashboardPanel();
            } else if (SessionManager.hasRole("doctor")) {
                mainPanel = new DoctorDashboardPanel();
            } else { // Admin
                mainPanel = new AdminDashboardPanel();
            }

            add(welcomeLabel, BorderLayout.NORTH);
            add(mainPanel, BorderLayout.CENTER);

            // Logout Button
            JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton logoutButton = new JButton("Logout");
            logoutButton.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    SessionManager.logout();
                    new LoginChoiceFrame().setVisible(true);
                    dispose();
                }
            });
            bottomPanel.add(logoutButton);
            add(bottomPanel, BorderLayout.SOUTH);
        }
    }

    public static class PatientDashboardPanel extends JPanel {
        private AppointmentsViewPanel appointmentsView;
        public PatientDashboardPanel() {
            setLayout(new BorderLayout());

            JButton bookAppointmentButton = new JButton("Book New Appointment");
            add(bookAppointmentButton, BorderLayout.NORTH);

            appointmentsView = new AppointmentsViewPanel();
            add(appointmentsView, BorderLayout.CENTER);

            bookAppointmentButton.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    new AppointmentBookingDialog(PatientDashboardPanel.this).setVisible(true);
                }
            });
        }
        public void refreshAppointments() {
            appointmentsView.refreshData();
        }
    }

    public static class DoctorDashboardPanel extends JPanel {
        public DoctorDashboardPanel() {
            setLayout(new BorderLayout());
            add(new AppointmentsViewPanel(), BorderLayout.CENTER);
        }
    }

    public static class AdminDashboardPanel extends JPanel {
        public AdminDashboardPanel() {
            setLayout(new BorderLayout());
            add(new AppointmentsViewPanel(), BorderLayout.CENTER);
        }
    }

    public static class AppointmentsViewPanel extends JPanel {
        private DefaultTableModel tableModel;

        public AppointmentsViewPanel() {
            setLayout(new BorderLayout());
            tableModel = new DefaultTableModel(new String[]{"ID", "Patient", "Doctor", "Date & Time", "Status"}, 0);
            JTable table = new JTable(tableModel);
            add(new JScrollPane(table), BorderLayout.CENTER);
            refreshData();
        }

        public void refreshData() {
            tableModel.setRowCount(0); // Clear table
            String sql = "SELECT a.id, p.name as patient_name, d.name as doctor_name, a.appointment_datetime, a.status " +
                    "FROM appointments a " +
                    "JOIN patients p ON a.patient_id = p.id " +
                    "JOIN doctors d ON a.doctor_id = d.id ";

            // Filter appointments based on role
            User currentUser = SessionManager.getCurrentUser();
            if (SessionManager.hasRole("patient")) {
                sql += "WHERE p.user_id = " + currentUser.id;
            } else if (SessionManager.hasRole("doctor")) {
                sql += "WHERE d.user_id = " + currentUser.id;
            }
            sql += " ORDER BY a.appointment_datetime DESC";

            try (Connection conn = DatabaseManager.getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while(rs.next()) {
                    Vector<Object> row = new Vector<>();
                    row.add(rs.getInt("id"));
                    row.add(rs.getString("patient_name"));
                    row.add(rs.getString("doctor_name"));
                    row.add(rs.getTimestamp("appointment_datetime").toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                    row.add(rs.getString("status"));
                    tableModel.addRow(row);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public static class AppointmentBookingDialog extends JDialog {
        private PatientDashboardPanel parentPanel;

        public AppointmentBookingDialog(PatientDashboardPanel parent) {
            this.parentPanel = parent;
            setTitle("Book an Appointment");
            setModal(true);
            setSize(500, 300);
            setLocationRelativeTo(parent);
            setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(5,5,5,5); gbc.fill = GridBagConstraints.HORIZONTAL;

            final JComboBox<Doctor> doctorCombo = new JComboBox<Doctor>();
            final DatePicker datePicker = new DatePicker();
            final TimePicker timePicker = new TimePicker();

            gbc.gridx=0; gbc.gridy=0; add(new JLabel("Select Doctor:"), gbc);
            gbc.gridx=1; gbc.gridy=0; add(doctorCombo, gbc);
            gbc.gridx=0; gbc.gridy=1; add(new JLabel("Select Date:"), gbc);
            gbc.gridx=1; gbc.gridy=1; add(datePicker, gbc);
            gbc.gridx=0; gbc.gridy=2; add(new JLabel("Select Time:"), gbc);
            gbc.gridx=1; gbc.gridy=2; add(timePicker, gbc);

            JButton bookButton = new JButton("Book");
            gbc.gridx=1; gbc.gridy=3; add(bookButton, gbc);

            loadDoctorsIntoComboBox(doctorCombo);

            bookButton.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    Doctor selectedDoctor = (Doctor) doctorCombo.getSelectedItem();
                    LocalDate selectedDate = datePicker.getDate();
                    LocalTime selectedTime = timePicker.getTime();

                    if(selectedDoctor == null || selectedDate == null || selectedTime == null) {
                        JOptionPane.showMessageDialog(AppointmentBookingDialog.this, "All fields are required.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    LocalDateTime appointmentDateTime = LocalDateTime.of(selectedDate, selectedTime);

                    // Get patient ID
                    int patientId = -1;
                    try(Connection conn = DatabaseManager.getConnection(); PreparedStatement pstmt = conn.prepareStatement("SELECT id FROM patients WHERE user_id = ?")) {
                        pstmt.setInt(1, SessionManager.getCurrentUser().id);
                        ResultSet rs = pstmt.executeQuery();
                        if(rs.next()) patientId = rs.getInt(1);
                    } catch (SQLException ex) { ex.printStackTrace(); }

                    if(patientId == -1) {
                        JOptionPane.showMessageDialog(AppointmentBookingDialog.this, "Could not find patient profile.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    // Insert appointment
                    String sql = "INSERT INTO appointments (patient_id, doctor_id, appointment_datetime) VALUES (?, ?, ?)";
                    try(Connection conn = DatabaseManager.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
                        pstmt.setInt(1, patientId);
                        pstmt.setInt(2, selectedDoctor.id);
                        pstmt.setTimestamp(3, Timestamp.valueOf(appointmentDateTime));
                        pstmt.executeUpdate();

                        JOptionPane.showMessageDialog(AppointmentBookingDialog.this, "Appointment booked successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                        parentPanel.refreshAppointments(); // Refresh the table in the parent panel
                        dispose();

                    } catch(SQLException ex) {
                        JOptionPane.showMessageDialog(AppointmentBookingDialog.this, "Booking failed: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            });
        }

        private void loadDoctorsIntoComboBox(JComboBox<Doctor> doctorCombo) {
            try (Connection conn = DatabaseManager.getConnection(); Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM doctors ORDER BY name")) {
                while (rs.next()) {
                    Doctor d = new Doctor();
                    d.id = rs.getInt("id");
                    d.userId = rs.getInt("user_id");
                    d.name = rs.getString("name");
                    d.specialty = rs.getString("specialty");
                    doctorCombo.addItem(d);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}