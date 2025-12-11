package FinalExam;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;


import java.io.InputStream;
import java.sql.*;

public class ApplicantFormController {

    private GridPane root;

    private TextField txtFullName;
    private TextField txtContactNumber;
    private ComboBox<String> cboEducation;
    private DatePicker dpApplicationDate;
    private TextField txtSalary;

    private Label lblMessage;

    public ApplicantFormController() {
        createUI();
    }

    public GridPane getRoot() {
        return root;
    }

    private void createUI() {
        root = new GridPane();
        root.setPadding(new Insets(20));
        root.setHgap(10);
        root.setVgap(10);
        root.setAlignment(Pos.TOP_CENTER);

        // === Logo ===
        InputStream logoStream = getClass().getResourceAsStream("/logo.png");

        if (logoStream != null) {
            Image logo = new Image(logoStream);
            ImageView logoView = new ImageView(logo);

            logoView.setFitWidth(80);
            logoView.setFitHeight(80);
            logoView.setPreserveRatio(true);
            logoView.setSmooth(true);


            logoView.setEffect(new DropShadow(12, Color.color(0, 0, 0, 0.25)));

            HBox logoBox = new HBox(logoView);
            logoBox.setAlignment(Pos.CENTER);
            logoBox.setPadding(new Insets(15));
            logoBox.setStyle("-fx-background-color: white; -fx-background-radius: 15;");


            root.add(logoBox, 0, 0, 2, 1);
        }



        // === Fields ===
        Label lblFullName = new Label("Full Name:");
        txtFullName = new TextField();
        txtFullName.setPromptText("Enter full name");

        Label lblContact = new Label("Contact Number:");
        txtContactNumber = new TextField();
        txtContactNumber.setPromptText("10 digits");

        Label lblEducation = new Label("Highest Education:");
        cboEducation = new ComboBox<>();
        cboEducation.getItems().addAll("Masters", "Bachelors", "College Diploma");
        cboEducation.setPromptText("Select");

        Label lblDate = new Label("Application Date:");
        dpApplicationDate = new DatePicker();

        Label lblSalary = new Label("Expected Salary:");
        txtSalary = new TextField();
        txtSalary.setPromptText("e.g. 50000.00");

        Button btnSubmit = new Button("Submit");

        lblMessage = new Label();

        // === GridPane ===
        int row = 1;
        root.add(lblFullName, 0, row);
        root.add(txtFullName, 1, row++);

        root.add(lblContact, 0, row);
        root.add(txtContactNumber, 1, row++);

        root.add(lblEducation, 0, row);
        root.add(cboEducation, 1, row++);

        root.add(lblDate, 0, row);
        root.add(dpApplicationDate, 1, row++);

        root.add(lblSalary, 0, row);
        root.add(txtSalary, 1, row++);

        root.add(btnSubmit, 1, row++);
        root.add(lblMessage, 0, row, 2, 1);

        btnSubmit.setOnAction(e -> handleSubmit());
    }

    private void handleSubmit() {
        lblMessage.setText("");

        // === Read input ===
        String fullName = txtFullName.getText().trim();
        String contact = txtContactNumber.getText().trim();
        String education = cboEducation.getValue();
        java.time.LocalDate appDate = dpApplicationDate.getValue();
        String salaryStr = txtSalary.getText().trim();

        // === Validate ===
        String error = validateForm(fullName, contact, education, appDate, salaryStr);
        if (!error.isEmpty()) {
            lblMessage.setText(error);
            return;
        }

        double salary = Double.parseDouble(salaryStr);

        // === Insert into DB ===
        try (Connection conn = DatabaseUtil.getConnection()) {

            conn.setAutoCommit(false);

            // Insert into ApplicantTable
            String insertApplicantSql = "INSERT INTO ApplicantTable (full_name, contact_number, highest_education) " +
                    "VALUES (?, ?, ?)";
            int applicantId;

            try (PreparedStatement psApplicant = conn.prepareStatement(insertApplicantSql, Statement.RETURN_GENERATED_KEYS)) {
                psApplicant.setString(1, fullName);
                psApplicant.setString(2, contact);
                psApplicant.setString(3, education);
                psApplicant.executeUpdate();

                try (ResultSet rs = psApplicant.getGeneratedKeys()) {
                    if (rs.next()) {
                        applicantId = rs.getInt(1);
                    } else {
                        conn.rollback();
                        lblMessage.setText("Error: Unable to get applicant ID.");
                        return;
                    }
                }
            }

            // Insert into EmploymentTable
            String insertEmploymentSql = "INSERT INTO EmploymentTable (applicant_id, application_date, expected_salary) " +
                    "VALUES (?, ?, ?)";
            try (PreparedStatement psEmployment = conn.prepareStatement(insertEmploymentSql)) {
                psEmployment.setInt(1, applicantId);
                psEmployment.setDate(2, java.sql.Date.valueOf(appDate));
                psEmployment.setDouble(3, salary);
                psEmployment.executeUpdate();
            }

            conn.commit();
            lblMessage.setText("Application saved successfully!");

            clearForm();

        } catch (Exception ex) {
            ex.printStackTrace();
            lblMessage.setText("Database error: " + ex.getMessage());
        }
    }

    private String validateForm(String fullName,
                                String contact,
                                String education,
                                java.time.LocalDate appDate,
                                String salaryStr) {

        // Full Name
        if (fullName.isEmpty()) {
            return "Full Name is required.";
        }
        if (!fullName.matches("[A-Za-z\\s]{1,50}")) {
            return "Full Name must be letters only (max 50 characters).";
        }

        // Contact
        if (!contact.matches("\\d{10}")) {
            return "Contact Number must be exactly 10 digits.";
        }

        // Education
        if (education == null || education.isEmpty()) {
            return "Please select your highest education.";
        }

        // Date
        if (appDate == null) {
            return "Please select an application date.";
        }

        // Salary
        if (!salaryStr.matches("\\d{1,8}(\\.\\d{1,2})?")) {
            return "Salary must be up to 8 digits and 2 decimals (e.g. 12345678.50).";
        }

        return "";
    }

    private void clearForm() {
        txtFullName.clear();
        txtContactNumber.clear();
        cboEducation.getSelectionModel().clearSelection();
        dpApplicationDate.setValue(null);
        txtSalary.clear();
    }
}
