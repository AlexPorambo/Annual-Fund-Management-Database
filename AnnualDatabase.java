import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.math.BigDecimal;
import java.sql.*;
import javax.swing.*;

@SuppressWarnings("serial")
public class AnnualDatabase extends JFrame {

    private static final String[] TAB_TITLES = {
            "Donor Information", "Donor Circle ID", "Donor Giving History", "Pledge Payment Amount",
            "Annual Donor Report", "Monthly Fundraising Report", "Payments Due Report", "Event Report",
            "Event Attendance", "Class Representative Contact List", "Phonothon Volunteer Contact List",
            "Matching Gift Information", "Annual Fund Gift Entry Form", "Corporation", "Contact"
    };

    private JTextArea textArea;
    private final JTextArea[] views = new JTextArea[2];
    private final JTabbedPane[] viewTabs = new JTabbedPane[2];
    private final JCheckBox splitView = new JCheckBox("Split view");
    private final JComboBox<String> activeView = new JComboBox<>(new String[]{"Left", "Right"});
    private final JButton selectButton, insertButton, updateButton, deleteButton, exportButton, newEventButton;
    private String currentSection = "DONOR INFORMATION";

    // Oracle database connection information
    private static final String DB_URL = "jdbc:oracle:thin:@localhost:1521:XE";
    private static final String DB_USER = "annualfund_project";
    private String dbPassword = null;

    // Creating the main window of our application
    /**
     * @Param None.
     * @Task Build the application window, tabs, split view, and button handlers.
     * @Output No return value; performs the described operation.
     */
    public AnnualDatabase() {

        // get content pane and set its layout
        Container container = getContentPane();
        container.setLayout(new BorderLayout());

        JPanel center = new JPanel(new BorderLayout());
        JPanel controls = new JPanel();
        controls.add(splitView);
        controls.add(new JLabel("Operate on:"));
        controls.add(activeView);
        activeView.setEnabled(false);
        container.add(controls, BorderLayout.NORTH);
        for (int i = 0; i < 2; i++) {
            views[i] = new JTextArea("Choose a tab or click SELECT to get started.");
            views[i].setFont(new Font("Monospaced", Font.PLAIN, 13));
            views[i].setEditable(false);
            views[i].setLineWrap(true);
            views[i].setWrapStyleWord(true);
            viewTabs[i] = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.WRAP_TAB_LAYOUT);
            for (String title : TAB_TITLES) viewTabs[i].addTab(title, new JPanel(new BorderLayout()));
            ((JPanel) viewTabs[i].getComponentAt(0)).add(new JScrollPane(views[i]));
        }
        textArea = views[0];
        center.add(viewTabs[0]);
        container.add(center, BorderLayout.CENTER);

        //-------------------------------//
        // BOTTOM BUTTON PANEL           //
        //-------------------------------//

        // Create bottom panel with buttons for database operations
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 15, 10));

        selectButton = new JButton("SELECT");
        insertButton = new JButton("INSERT");
        updateButton = new JButton("UPDATE");
        deleteButton = new JButton("DELETE");
        exportButton = new JButton("EXPORT");
        newEventButton = new JButton("New Event");

        Dimension functionButtonSize = new Dimension(120, 35);

        JButton[] functionButtons = {
                selectButton, insertButton, updateButton,
                deleteButton, exportButton, newEventButton

        };

        for (JButton button : functionButtons) {
            button.setPreferredSize(functionButtonSize);
            bottomPanel.add(button);
        }

        // Add panel to bottom of window
        container.add(bottomPanel, BorderLayout.SOUTH);

        //-------------------------------------//
        // EVENT HANDLERS                      //
        //-------------------------------------//

        newEventButton.setVisible(false);
        newEventButton.addActionListener(e -> editRecord(false, "FUNDRAISING_EVENT", eventFields()));
        for (int i = 0; i < 2; i++) {
            final int pane = i;
            viewTabs[i].addChangeListener(e -> {
                JPanel page = (JPanel) viewTabs[pane].getSelectedComponent();
                JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, views[pane]);
                page.add(scroll, BorderLayout.CENTER);
                page.revalidate();
                activateView(pane);
                refreshSection();
            });
        }
        activeView.addActionListener(e -> activateView(activeView.getSelectedIndex()));
        splitView.addActionListener(e -> {
            center.removeAll();
            if (splitView.isSelected()) {
                JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, viewTabs[0], viewTabs[1]);
                split.setResizeWeight(0.5);
                center.add(split);
                SwingUtilities.invokeLater(() -> split.setDividerLocation(0.5));
                activeView.setEnabled(true);
                activateView(1);
                refreshSection();
            } else {
                center.add(viewTabs[0]);
                activeView.setEnabled(false);
                activateView(0);
            }
            center.revalidate();
            center.repaint();
        });
        activateView(0);

        // Bottom button actions
        selectButton.addActionListener(e -> performAction("SELECT"));
        insertButton.addActionListener(e -> performAction("INSERT"));
        updateButton.addActionListener(e -> performAction("UPDATE"));
        deleteButton.addActionListener(e -> performAction("DELETE"));
        exportButton.addActionListener(e -> exportReport());
    }

    /**
     * @Param pane - Index of the active pane (0 for left, 1 for right).
     * @Task Set the active results pane and enable its supported operations.
     * @Output No return value; performs the described operation.
     */
    private void activateView(int pane) {
        if (activeView.getSelectedIndex() != pane) activeView.setSelectedIndex(pane);
        textArea = views[pane];
        currentSection = TAB_TITLES[viewTabs[pane].getSelectedIndex()].toUpperCase(java.util.Locale.ROOT);
        newEventButton.setVisible(currentSection.equals("EVENT ATTENDANCE"));
        insertButton.setEnabled(supportsModification() || currentSection.equals("ANNUAL FUND GIFT ENTRY FORM"));
        updateButton.setEnabled(supportsModification());
        deleteButton.setEnabled(supportsModification());
    }

    //-------------------------------------//
    // DATABASE CONNECTION                 //
    //-------------------------------------//

    // Connect to the Oracle database
    /**
     * @Param None.
     * @Task Connect to Oracle and retry invalid credentials.
     * @Output Open JDBC Connection; throws SQLException on failure.
     */
    private Connection connect() throws SQLException {

        // Load the Oracle JDBC driver
        try {
            Class.forName("oracle.jdbc.OracleDriver");

        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "Oracle JDBC driver not found. Check ojdbc8.jar.", e
            );
        }

        // Continue until the connection succeeds or is canceled
        while (true) {

            // Ask for the password if one has not been provided
            if (dbPassword == null) {

                JPasswordField passwordField = new JPasswordField();

                int result = JOptionPane.showConfirmDialog(
                        this,
                        passwordField,
                        "Oracle Password",
                        JOptionPane.OK_CANCEL_OPTION
                );

                // Allow the user to cancel the connection
                if (result != JOptionPane.OK_OPTION) {
                    throw new SQLException("Connection canceled.");
                }

                dbPassword = new String(passwordField.getPassword());
            }

            // Attempt to connect to the database
            try {
                return DriverManager.getConnection(DB_URL, DB_USER, dbPassword);

            } catch (SQLException e) {

                // ORA-01017: Invalid username or password
                if (e.getErrorCode() == 1017) {

                    // Reset the incorrect password
                    dbPassword = null;

                    JOptionPane.showMessageDialog(
                            this,
                            "Incorrect password. Please try again.",
                            "Login Failed",
                            JOptionPane.ERROR_MESSAGE
                    );

                } else {

                    // Display other database connection errors
                    throw e;
                }
            }
        }
    }

    // Display errors in a message box
    /**
     * @Param e - Exception to display.
     * @Task Display an error message.
     * @Output No return value; performs the described operation.
     */
    private void showError(Exception e) {
        JOptionPane.showMessageDialog(
                this,
                e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    //-------------------------------------//
    // HANDLE ACTIONS FOR BOTTOM BUTTONS   //
    //-------------------------------------//

    /**
     * @Param action - Database operation requested by the user.
     * @Task Dispatch the selected database operation.
     * @Output No return value; performs the described operation.
     */
    private void performAction(String action) {

        // SELECT opens query options for the selected section
        if (action.equals("SELECT")) {
            selectRecords();
            return;
        }

        if (currentSection.equals("ANNUAL FUND GIFT ENTRY FORM") && action.equals("INSERT")) {
            insertGift();
            return;
        }

        // Check whether modifications are supported
        if (!supportsModification()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Use the record entry section to make this change."
            );
            return;
        }

        // Handle INSERT, UPDATE, and DELETE
        switch (action) {

            case "INSERT":
                editRecord(false);
                break;

            case "UPDATE":
                editRecord(true);
                break;

            case "DELETE":
                deleteRecord();
                break;
        }
    }

    // Check if the selected section supports modifications
    /**
     * @Param None.
     * @Task Determine whether the active section supports record modifications.
     * @Output True if the section maps to an editable table.
     */
    private boolean supportsModification() {

        return !getTableName().isEmpty();
    }

    //-------------------------------------//
    // SELECT OPERATION                    //
    //-------------------------------------//

    // Open the query menu for the selected section
    /**
     * @Param None.
     * @Task Open the query menu for the active section.
     * @Output No return value; performs the described operation.
     */
    private void selectRecords() {
        switch (currentSection) {
            case "DONOR INFORMATION":
                selectDonorInfo();
                break;
            case "DONOR GIVING HISTORY":
                selectDonorGivingHistory();
                break;
            case "PAYMENTS DUE REPORT":
                selectPaymentsDue();
                break;
            case "EVENT REPORT":
                selectEventReport();
                break;
            case "PHONOTHON VOLUNTEER CONTACT LIST":
                selectPhonothonVolunteers();
                break;
            case "ANNUAL FUND GIFT ENTRY FORM":
                displayQuery("PLEDGES IN DATABASE",
                        "SELECT p.*, d.DonorName FROM PLEDGE p JOIN DONOR d "
                        + "ON p.DonorID = d.DonorID ORDER BY p.PledgeID");
                break;
            default:
                selectAdditional();
                break;
        }
    }

    /**
     * @Param None.
     * @Task Offer queries for additional tables and summary reports.
     * @Output No return value; performs the described operation.
     */
    private void selectAdditional() {
        String table = getTableName();
        if (table.isEmpty()) {
            String choice = chooseQuery("Display All Records", "Filter by Fiscal Year", "Total Pledged");
            if ("Display All Records".equals(choice)) refreshSection();
            if ("Filter by Fiscal Year".equals(choice)) filterQuery(choice,
                "SELECT PledgeFiscalYear, COUNT(*) AS PledgeCount, SUM(AmountPledged) AS TotalPledged FROM PLEDGE WHERE PledgeFiscalYear = ? GROUP BY PledgeFiscalYear", "Fiscal year:", "int");
            if ("Total Pledged".equals(choice)) displayQuery(choice, "SELECT NVL(SUM(AmountPledged),0) AS TotalPledged FROM PLEDGE");
            return;
        }
        String choice = chooseQuery("Display All Records", "Search by ID", "Count Records");
        if ("Display All Records".equals(choice)) refreshSection();
        if ("Search by ID".equals(choice)) filterQuery(choice, "SELECT * FROM " + table + " WHERE " + getFields()[0] + " = ?", "Enter " + getFields()[0] + ":", "int");
        if ("Count Records".equals(choice)) displayQuery(choice, "SELECT COUNT(*) AS RecordCount FROM " + table);
    }

    // Display the available SELECT operations
    /**
     * @Param options - Available query choices.
     * @Task Prompt the user to choose a query operation.
     * @Output Selected option, or null if canceled.
     */
    private String chooseQuery(String... options) {
        return (String) JOptionPane.showInputDialog(this,
                "Choose a SELECT operation:", currentSection,
                JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
    }

    // Read and validate a filter value before running the query
    /**
     * @Param title - Title of the query results.
     * @Param sql - SQL statement to execute.
     * @Param prompt - Message requesting a filter value.
     * @Param type - Expected filter data type.
     * @Task Validate a filter and execute a parameterized query.
     * @Output No return value; performs the described operation.
     */
    private void filterQuery(String title, String sql, String prompt, String type) {
        String input;
        if (prompt.equals("Enter circle ID:")) {
            try { JComponent box = inputFor("DonorCircleID", true);
                if (JOptionPane.showConfirmDialog(this, box, prompt, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
                input = inputValue(box);
            } catch (SQLException e) { showError(e); return; }
        } else input = JOptionPane.showInputDialog(this, prompt);
        if (input == null || input.trim().isEmpty()) {
            return;
        }
        try {
            input = input.trim();
            Object value;
            switch (type) {
                case "int": value = Integer.parseInt(input); break;
                case "decimal": value = new BigDecimal(input); break;
                case "date": value = Date.valueOf(java.time.LocalDate.parse(input)); break;
                default: value = "%" + input + "%"; break;
            }
            displayQuery(title, sql, value);
        } catch (IllegalArgumentException | java.time.format.DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Invalid filter value.");
        }
    }

    // SELECT options for donor information
    /**
     * @Param None.
     * @Task Offer SELECT operations for the donor info.
     * @Output No return value; performs the described operation.
     */
    private void selectDonorInfo() {
        String choice = chooseQuery(
            "Display All Records",
            "Search by Donor ID",
            "Search by Name",
            "Filter by Graduation Year",
            "Filter by Donor Circle",
            "Count All Donors",
            "Count Donors by Circle"
        );
        if (choice == null) return;

        switch (choice) {
            case "Display All Records":
                refreshSection();
                break;
            case "Search by Donor ID":
                filterQuery(choice, "SELECT * FROM DONOR WHERE DonorID = ?",
                        "Enter Donor ID:", "int");
                break;
            case "Search by Name":
                filterQuery(choice, "SELECT * FROM DONOR WHERE UPPER(DonorName) LIKE UPPER(?)",
                        "Enter donor name:", "like");
                break;
            case "Filter by Graduation Year":
                filterQuery(choice, "SELECT * FROM DONOR WHERE DonorGraduationYear = ?",
                        "Enter graduation year:", "int");
                break;
            case "Filter by Donor Circle":
                filterQuery(choice, "SELECT * FROM DONOR WHERE DonorCircleID = ?",
                        "Enter circle ID:", "int");
                break;
            case "Count All Donors":
                displayQuery(choice, "SELECT COUNT(*) AS DonorCount FROM DONOR");
                break;
            case "Count Donors by Circle":
                displayQuery(choice, "SELECT c.CircleName, COUNT(d.DonorID) AS DonorCount FROM DONOR_CIRCLE c LEFT JOIN DONOR d ON c.DonorCircleID = d.DonorCircleID GROUP BY c.DonorCircleID, c.CircleName ORDER BY DonorCount DESC");
                break;
        }
    }

    // SELECT options for donor giving history
    /**
     * @Param None.
     * @Task Offer SELECT operations for the donor giving history.
     * @Output No return value; performs the described operation.
     */
    private void selectDonorGivingHistory() {
        String choice = chooseQuery(
            "Display All Records",
            "Search by Donor ID",
            "Filter by Fiscal Year",
            "Filter by Minimum Pledge",
            "Total Amount Pledged",
            "Average Pledge Amount",
            "Maximum Pledge Amount",
            "Minimum Pledge Amount",
            "Count Pledges",
            "Total Pledged by Donor",
            "Total Pledged by Fiscal Year",
            "Donors Above Total Pledge Amount"
        );
        if (choice == null) return;

        switch (choice) {
            case "Display All Records":
                refreshSection();
                break;
            case "Search by Donor ID":
                filterQuery(choice, "SELECT * FROM PLEDGE WHERE DonorID = ?",
                        "Enter donor ID:", "int");
                break;
            case "Filter by Fiscal Year":
                filterQuery(choice, "SELECT * FROM PLEDGE WHERE PledgeFiscalYear = ?",
                        "Enter fiscal year:", "int");
                break;
            case "Filter by Minimum Pledge":
                filterQuery(choice, "SELECT * FROM PLEDGE WHERE AmountPledged >= ?",
                        "Enter minimum amount:", "decimal");
                break;
            case "Total Amount Pledged":
                displayQuery(choice, "SELECT NVL(SUM(AmountPledged), 0) AS TotalPledged FROM PLEDGE");
                break;
            case "Average Pledge Amount":
                displayQuery(choice, "SELECT ROUND(AVG(AmountPledged), 2) AS AveragePledge FROM PLEDGE");
                break;
            case "Maximum Pledge Amount":
                displayQuery(choice, "SELECT MAX(AmountPledged) AS MaximumPledge FROM PLEDGE");
                break;
            case "Minimum Pledge Amount":
                displayQuery(choice, "SELECT MIN(AmountPledged) AS MinimumPledge FROM PLEDGE");
                break;
            case "Count Pledges":
                displayQuery(choice, "SELECT COUNT(*) AS PledgeCount FROM PLEDGE");
                break;
            case "Total Pledged by Donor":
                displayQuery(choice, "SELECT d.DonorID, d.DonorName, SUM(p.AmountPledged) AS TotalPledged FROM DONOR d JOIN PLEDGE p ON d.DonorID = p.DonorID GROUP BY d.DonorID, d.DonorName ORDER BY TotalPledged DESC");
                break;
            case "Total Pledged by Fiscal Year":
                displayQuery(choice, "SELECT PledgeFiscalYear, SUM(AmountPledged) AS TotalPledged FROM PLEDGE GROUP BY PledgeFiscalYear ORDER BY PledgeFiscalYear");
                break;
            case "Donors Above Total Pledge Amount":
                filterQuery(choice, "SELECT d.DonorID, d.DonorName, SUM(p.AmountPledged) AS TotalPledged FROM DONOR d JOIN PLEDGE p ON d.DonorID = p.DonorID GROUP BY d.DonorID, d.DonorName HAVING SUM(p.AmountPledged) >= ? ORDER BY TotalPledged DESC",
                        "Enter minimum total pledged:", "decimal");
                break;
        }
    }

    // SELECT options for payments due report
    /**
     * @Param None.
     * @Task Offer SELECT operations for the payments due.
     * @Output No return value; performs the described operation.
     */
    private void selectPaymentsDue() {
        String choice = chooseQuery(
            "Display All Records",
            "Filter by Donor ID",
            "Overdue Payments (More Than 30 Days)",
            "Payments Due Before Date",
            "Total Outstanding Payments",
            "Average Outstanding Payment",
            "Count Outstanding Payments"
        );
        if (choice == null) return;

        switch (choice) {
            case "Display All Records":
                refreshSection();
                break;
            case "Filter by Donor ID":
                filterQuery(choice, "SELECT p.*, d.DonorName FROM PAYMENT p JOIN PLEDGE g ON p.PledgeID = g.PledgeID JOIN DONOR d ON g.DonorID = d.DonorID WHERE p.PaymentDue > 0 AND d.DonorID = ?",
                        "Enter donor ID:", "int");
                break;
            case "Overdue Payments (More Than 30 Days)":
                displayQuery(choice, "SELECT * FROM PAYMENT WHERE PaymentDue > 0 AND PaymentDueDate < TRUNC(SYSDATE) - 30 ORDER BY PaymentDueDate");
                break;
            case "Payments Due Before Date":
                filterQuery(choice, "SELECT * FROM PAYMENT WHERE PaymentDue > 0 AND PaymentDueDate < ? ORDER BY PaymentDueDate",
                        "Enter date (YYYY-MM-DD):", "date");
                break;
            case "Total Outstanding Payments":
                displayQuery(choice, "SELECT NVL(SUM(PaymentDue), 0) AS TotalOutstanding FROM PAYMENT WHERE PaymentDue > 0");
                break;
            case "Average Outstanding Payment":
                displayQuery(choice, "SELECT ROUND(AVG(PaymentDue), 2) AS AverageOutstanding FROM PAYMENT WHERE PaymentDue > 0");
                break;
            case "Count Outstanding Payments":
                displayQuery(choice, "SELECT COUNT(*) AS OutstandingCount FROM PAYMENT WHERE PaymentDue > 0");
                break;
        }
    }

    // SELECT options for event report
    /**
     * @Param None.
     * @Task Offer SELECT operations for the event report.
     * @Output No return value; performs the described operation.
     */
    private void selectEventReport() {
        String choice = chooseQuery(
            "Display All Records",
            "Search by Event ID",
            "Search by Event Name",
            "Events On or After Date",
            "Count Attendees by Event",
            "Count Events"
        );
        if (choice == null) return;

        switch (choice) {
            case "Display All Records":
                refreshSection();
                break;
            case "Search by Event ID":
                filterQuery(choice, "SELECT f.*, d.DonorID, d.DonorName FROM FUNDRAISING_EVENT f LEFT JOIN EVENT_ATTENDANCE a ON f.EventID = a.EventID LEFT JOIN DONOR d ON a.DonorID = d.DonorID WHERE f.EventID = ?",
                        "Enter event ID:", "int");
                break;
            case "Search by Event Name":
                filterQuery(choice, "SELECT * FROM FUNDRAISING_EVENT WHERE UPPER(EventName) LIKE UPPER(?)",
                        "Enter event name:", "like");
                break;
            case "Events On or After Date":
                filterQuery(choice, "SELECT * FROM FUNDRAISING_EVENT WHERE EventDate >= ? ORDER BY EventDate",
                        "Enter date (YYYY-MM-DD):", "date");
                break;
            case "Count Attendees by Event":
                displayQuery(choice, "SELECT f.EventID, f.EventName, COUNT(a.DonorID) AS AttendeeCount FROM FUNDRAISING_EVENT f LEFT JOIN EVENT_ATTENDANCE a ON f.EventID = a.EventID GROUP BY f.EventID, f.EventName ORDER BY AttendeeCount DESC");
                break;
            case "Count Events":
                displayQuery(choice, "SELECT COUNT(*) AS EventCount FROM FUNDRAISING_EVENT");
                break;
        }
    }

    // SELECT options for phonothon volunteer contact list
    /**
     * @Param None.
     * @Task Offer SELECT operations for the phonothon volunteers.
     * @Output No return value; performs the described operation.
     */
    private void selectPhonothonVolunteers() {
        String choice = chooseQuery(
            "Display All Records",
            "Search by Volunteer ID",
            "Search by Volunteer Name",
            "Count Volunteers"
        );
        if (choice == null) return;

        switch (choice) {
            case "Display All Records":
                refreshSection();
                break;
            case "Search by Volunteer ID":
                filterQuery(choice, "SELECT * FROM PHONOTHON_VOLUNTEER WHERE VolunteerID = ?",
                        "Enter volunteer ID:", "int");
                break;
            case "Search by Volunteer Name":
                filterQuery(choice, "SELECT * FROM PHONOTHON_VOLUNTEER WHERE UPPER(VolunteerName) LIKE UPPER(?)",
                        "Enter volunteer name:", "like");
                break;
            case "Count Volunteers":
                displayQuery(choice, "SELECT COUNT(*) AS VolunteerCount FROM PHONOTHON_VOLUNTEER");
                break;
        }
    }

    // Refresh the selected section after a database operation
    /**
     * @Param None.
     * @Task Reload the active section.
     * @Output No return value; performs the described operation.
     */
    private void refreshSection() {

        switch (currentSection) {
            case "CORPORATION": case "CONTACT":
                displayQuery(currentSection, "SELECT * FROM " + getTableName() + " ORDER BY " + getFields()[0]);
                break;


            case "DONOR CIRCLE ID":
                displayQuery("DONOR CIRCLE ID",
                        "SELECT c.DonorCircleID, c.CircleName, c.CircleMinimumAmount, c.CircleMaxAmount "
                        + "FROM DONOR_CIRCLE c "
                        + "ORDER BY c.DonorCircleID");
                break;

            case "PLEDGE PAYMENT AMOUNT":
                displayQuery("PLEDGE PAYMENT AMOUNT",
                        "SELECT p.PledgeID, d.DonorID, d.DonorName, p.AmountPledged, "
                        + "x.PaymentID, x.PaymentAmount, x.PaymentDue, x.PaymentDueDate "
                        + "FROM PLEDGE p JOIN DONOR d ON p.DonorID = d.DonorID "
                        + "LEFT JOIN PAYMENT x ON p.PledgeID = x.PledgeID ORDER BY p.PledgeID, x.PaymentID");
                break;

            case "EVENT ATTENDANCE":
                displayQuery("EVENT ATTENDANCE",
                        "SELECT e.EventID, a.DonorID, e.EventName, e.EventDate, d.DonorName "
                        + "FROM FUNDRAISING_EVENT e LEFT JOIN EVENT_ATTENDANCE a ON e.EventID = a.EventID "
                        + "LEFT JOIN DONOR d ON a.DonorID = d.DonorID ORDER BY e.EventID, a.DonorID");
                break;

            case "DONOR INFORMATION":
                showDonorInfo();
                break;

            case "DONOR GIVING HISTORY":
                showDonorGivingHistory();
                break;

            case "PAYMENTS DUE REPORT":
                showPaymentsDueReport();
                break;

            case "EVENT REPORT":
                showEventReport();
                break;

            case "PHONOTHON VOLUNTEER CONTACT LIST":
                showPhonothonVolunteerContactList();
                break;

            case "ANNUAL DONOR REPORT":
                showAnnualDonorReport();
                break;

            case "MONTHLY FUNDRAISING REPORT":
                showMonthlyFundraisingReport();
                break;

            case "CLASS REPRESENTATIVE CONTACT LIST":
                showClassRepContactList();
                break;

            case "MATCHING GIFT INFORMATION":
                showMatchingGiftInfo();
                break;

            case "ANNUAL FUND GIFT ENTRY FORM":
                showAnnualFundGiftEntryForm();
                break;
        }
    }

    // Find the database table for the selected section
    /**
     * @Param None.
     * @Task Identify the underlying table for the active section.
     * @Output Table name, or an empty string for read-only sections.
     */
    private String getTableName() {

        switch (currentSection) {
            case "DONOR CIRCLE ID": return "DONOR_CIRCLE";

            case "CLASS REPRESENTATIVE CONTACT LIST": return "CLASS_REPRESENTATIVE";

            case "MATCHING GIFT INFORMATION": return "MATCHING_GIFT";


            case "CORPORATION": return "CORPORATION";

            case "CONTACT": return "CONTACT";


            case "DONOR INFORMATION":
                return "DONOR";

            case "DONOR GIVING HISTORY":
                return "PLEDGE";

            case "PAYMENTS DUE REPORT":
            case "PLEDGE PAYMENT AMOUNT":
                return "PAYMENT";

            case "EVENT REPORT":
                return "FUNDRAISING_EVENT";
            case "EVENT ATTENDANCE":
                return "EVENT_ATTENDANCE";

            case "PHONOTHON VOLUNTEER CONTACT LIST":
                return "PHONOTHON_VOLUNTEER";

            default:
                return "";
        }
    }

    // Return the columns needed for each database operation
    /**
     * @Param None.
     * @Task Identify editable columns for the active section.
     * @Output Array of column names.
     */
    private String[] getFields() {

        switch (currentSection) {
            case "DONOR CIRCLE ID": return new String[] {"DonorCircleID", "CircleName", "CircleMinimumAmount", "CircleMaxAmount"};

            case "CLASS REPRESENTATIVE CONTACT LIST": return new String[] {"RepresentativeID", "RepresentativeName", "RepGraduationYear", "RepContactInformation"};

            case "MATCHING GIFT INFORMATION": return new String[] {"MatchingGiftID", "PledgeID", "CorporationID", "MatchingAmount", "MatchingPaymentDate"};


            case "CORPORATION": return new String[] {"CorporationID", "CorporationName", "CorporationContactInformation", "CorporationAddress"};

            case "CONTACT": return new String[] {"ContactID", "DonorID", "Contact_Date", "Contact_Method", "Contact_Outcome"};


            case "DONOR INFORMATION":
                return new String[] {
                        "DonorID",
                        "DonorName",
                        "DonorAddress",
                        "DonorPhoneNumber",
                        "DonorGraduationYear",
                        "DonorCircleID"
                };

            case "DONOR GIVING HISTORY":
                return new String[] {
                        "PledgeID",
                        "DonorID",
                        "PledgeDate",
                        "AmountPledged",
                        "PledgePaymentMethod",
                        "NumOfPayments",
                        "PledgeFiscalYear"
                };

            case "PAYMENTS DUE REPORT":
            case "PLEDGE PAYMENT AMOUNT":
                return new String[] {
                        "PaymentID",
                        "PledgeID",
                        "PaymentAmount",
                        "PaymentDue",
                        "PaymentDueDate"
                };

            case "EVENT REPORT":
                return eventFields();

            case "EVENT ATTENDANCE":
                return new String[] {
                        "EventID",
                        "DonorID"
                };

            case "PHONOTHON VOLUNTEER CONTACT LIST":
                return new String[] {
                        "VolunteerID",
                        "VolunteerName",
                        "VolunteerContactInformation"
                };

            default:
                return new String[0];
        }
    }

    //-------------------------------------//
    // INSERT AND UPDATE OPERATIONS        //
    //-------------------------------------//

    /**
     * @Param None.
     * @Task Provide the fundraising event columns.
     * @Output Array of event column names.
     */
    private String[] eventFields() {
        return new String[] {"EventID", "EventName", "EventDate", "EventLocation"};
    }

    /**
     * @Param table - Database table name.
     * @Param field - Database column name.
     * @Task Determine whether a form field is required.
     * @Output True if the field is required.
     */
    private boolean isRequired(String table, String field) {
        switch (table) {
            case "DONOR": return field.equals("DonorName");
            case "DONOR_CIRCLE": return true;
            case "CORPORATION": return field.equals("CorporationName");
            case "CONTACT": return !field.equals("Contact_Outcome");
            case "CLASS_REPRESENTATIVE": return !field.equals("RepContactInformation");
            case "MATCHING_GIFT": return !field.equals("MatchingPaymentDate");
            case "PLEDGE": return !field.equals("PledgeID");
            case "PAYMENT": return field.equals("PledgeID") || field.equals("PaymentAmount")
                    || field.equals("PaymentDue");
            case "FUNDRAISING_EVENT": return !field.equals("EventID");
            case "EVENT_ATTENDANCE": return true;
            case "PHONOTHON_VOLUNTEER": return field.equals("VolunteerName");
            default: return false;
        }
    }

    private static class Choice {
        final String value, label;
        /**
         * @Param value - Stored or displayed field value.
         * @Param label - Human-readable dropdown label.
         * @Task Store a dropdown value and its display label.
         * @Output No return value; performs the described operation.
         */
        Choice(String value, String label) { this.value = value; this.label = label; }
        /**
         * @Param None.
         * @Task Provide the dropdown display label.
         * @Output Dropdown label.
         */
        public String toString() { return label; }
    }

    /**
     * @Param field - Database column name.
     * @Param lookup - Whether to load foreign-key choices.
     * @Task Create a text field or populate a dropdown from Oracle.
     * @Output Swing input component.
     */
    private JComponent inputFor(String field, boolean lookup) throws SQLException {
        String sql = null;
        if (lookup) switch (field) {
            case "DonorCircleID": sql = "SELECT DonorCircleID, CircleName FROM DONOR_CIRCLE ORDER BY CircleName"; break;
            case "DonorID": sql = "SELECT DonorID, DonorName FROM DONOR ORDER BY DonorName"; break;
            case "PledgeID": sql = "SELECT PledgeID, DonorID FROM PLEDGE ORDER BY PledgeID"; break;
            case "EventID": sql = "SELECT EventID, EventName FROM FUNDRAISING_EVENT ORDER BY EventName"; break;
            case "CorporationID": sql = "SELECT CorporationID, CorporationName FROM CORPORATION ORDER BY CorporationName"; break;
        }
        if (sql != null) {
            JComboBox<Choice> box = new JComboBox<>();
            box.addItem(new Choice("", "-- Select --"));
            try (Connection c = connect(); Statement st = c.createStatement(); ResultSet r = st.executeQuery(sql)) {
                while (r.next()) box.addItem(new Choice(r.getString(1), r.getString(1) + " - " + r.getString(2)));
            }
            return box;
        }
        if (field.equals("PledgePaymentMethod") || field.equals("Contact_Method")) {
            JComboBox<String> box = new JComboBox<>(field.equals("PledgePaymentMethod") ?
                new String[]{"", "Credit Card", "Check", "Cash", "Bank Transfer"} : new String[]{"", "Phone", "Email", "Mail", "In Person"});
            box.setEditable(true);
            return box;
        }
        return new JTextField(18);
    }

    /**
     * @Param input - Form control or raw input value.
     * @Task Read the selected or typed form value.
     * @Output Selected or entered string.
     */
    private String inputValue(JComponent input) {
        if (input instanceof JTextField) return ((JTextField) input).getText();
        JComboBox<?> box = (JComboBox<?>) input;
        Object value = box.isEditable() ? box.getEditor().getItem() : box.getSelectedItem();
        return value instanceof Choice ? ((Choice) value).value : value == null ? "" : value.toString();
    }

    /**
     * @Param input - Form control or raw input value.
     * @Param value - Stored or displayed field value.
     * @Task Populate a form control with an existing value.
     * @Output No return value; performs the described operation.
     */
    private void setInput(JComponent input, String value) {
        if (input instanceof JTextField) { ((JTextField) input).setText(value); return; }
        JComboBox<?> box = (JComboBox<?>) input;
        for (int i = 0; i < box.getItemCount(); i++) {
            Object item = box.getItemAt(i);
            if (item instanceof Choice && ((Choice) item).value.equals(value)) { box.setSelectedIndex(i); return; }
        }
        box.setSelectedItem(value);
    }

    /**
     * @Param updating - True for UPDATE; false for INSERT.
     * @Task Open a record form and execute an INSERT or UPDATE.
     * @Output No return value; performs the described operation.
     */
    private void editRecord(boolean updating) {
        try (Connection c = connect()) { /* Detect optional schema columns before building the form. */ } catch (SQLException e) { showError(e); return; }
        editRecord(updating, getTableName(), getFields());
    }

    /**
     * @Param updating - True for UPDATE; false for INSERT.
     * @Param table - Database table name.
     * @Param fields - Columns included in the record form.
     * @Task Open a record form and execute an INSERT or UPDATE.
     * @Output No return value; performs the described operation.
     */
    private void editRecord(boolean updating, String table, String[] fields) {
        boolean attendance = table.equals("EVENT_ATTENDANCE");
        String where = " WHERE " + fields[0] + " = ?" + (attendance ? " AND DonorID = ?" : "");
        int keyCount = attendance ? 2 : 1;
        int start = updating && !attendance ? 1 : 0;

        JComponent[] inputs = new JComponent[fields.length];
        JPanel form = new JPanel(new GridLayout(fields.length, 2, 8, 8));
        for (int i = 0; i < fields.length; i++) {
            String label = fields[i];
            if ((label.toLowerCase(java.util.Locale.ROOT).contains("date") || label.equals("RepGraduationYear"))) {
                label += " (YYYY-MM-DD)";
            }
            if (isRequired(table, fields[i])) {
                label += " *";
            } else if (i == 0 && !updating) {
                label += " * (unique ID)";
            }

            form.add(new JLabel(label));
            try { inputs[i] = inputFor(fields[i], i > 0 || attendance); } catch (SQLException e) { showError(e); return; }
            form.add(inputs[i]);
        }
        if (table.equals("PLEDGE")) {
            setInput(inputs[3], "0.00");
            setInput(inputs[5], "1");
        } else if (table.equals("PAYMENT")) {
            setInput(inputs[2], "0.00");
            setInput(inputs[3], "0.00");
        } else if (table.equals("PHONOTHON_VOLUNTEER")) {
            setInput(inputs[1], "Jane Doe");
        }

        int[] originalKeys = new int[keyCount];
        if (updating) {
            try {
                for (int i = 0; i < keyCount; i++) {
                    String value = JOptionPane.showInputDialog(this, "Enter current " + fields[i] + ":");
                    if (value == null || value.trim().isEmpty()) {
                        return;
                    }
                    originalKeys[i] = Integer.parseInt(value.trim());
                }

                try (Connection connection = connect();
                     PreparedStatement statement = connection.prepareStatement("SELECT * FROM " + table + where)) {
                    for (int i = 0; i < keyCount; i++) {
                        statement.setInt(i + 1, originalKeys[i]);
                    }

                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next()) {
                            JOptionPane.showMessageDialog(this, "Record not found.");
                            return;
                        }
                        for (int i = 0; i < fields.length; i++) {
                            setInput(inputs[i], displayValue(results, results.findColumn(fields[i])));
                        }
                    }
                }
                if (!attendance) {
                    inputs[0].setEnabled(false);
                }
            } catch (Exception e) {
                showError(e);
                return;
            }
        }

        StringBuilder sql = new StringBuilder();
        if (updating) {
            sql.append("UPDATE ").append(table).append(" SET ");
            for (int i = start; i < fields.length; i++) {
                if (i > start) {
                    sql.append(", ");
                }
                sql.append(fields[i]).append(" = ?");
            }
            sql.append(where);
        } else {
            sql.append("INSERT INTO ").append(table).append(" (")
                    .append(String.join(", ", fields)).append(") VALUES (")
                    .append(String.join(", ", java.util.Collections.nCopies(fields.length, "?")))
                    .append(")");
        }

        String title = (updating ? "Update " : "Add ") + table.replace('_', ' ');
        while (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                for (int i = start; i < fields.length; i++) {
                    if ((i == 0 || isRequired(table, fields[i])) && inputValue(inputs[i]).trim().isEmpty()) {
                        throw new IllegalArgumentException(fields[i] + " is required.");
                    }
                }
                try (Connection connection = connect();
                     PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                    for (int i = start; i < fields.length; i++) {
                        setField(statement, i - start + 1, fields[i], inputValue(inputs[i]));
                    }
                    if (updating) {
                        for (int i = 0; i < keyCount; i++) {
                            statement.setInt(fields.length - start + i + 1, originalKeys[i]);
                        }
                    }
                    int rows = statement.executeUpdate();
                    JOptionPane.showMessageDialog(this, rows + " record(s) saved.");
                }
                refreshSection();
                return;
            } catch (IllegalArgumentException | java.time.format.DateTimeParseException e) {
                showError(e);
            } catch (SQLException e) {
                showError(e);
                if ("Connection canceled.".equals(e.getMessage())) return;
            }
        }
    }

    //-------------------------------------//
    // DELETE OPERATION                    //
    //-------------------------------------//

    // Delete an existing database record
    /**
     * @Param None.
     * @Task Confirm and delete the selected record.
     * @Output No return value; performs the described operation.
     */
    private void deleteRecord() {

        String table = getTableName();
        String[] fields = getFields();

        // Ask the user which record to delete
        String id = JOptionPane.showInputDialog(
                this,
                "Enter " + fields[0] + " to delete:"
        );

        if (id == null || id.trim().isEmpty()) {
            return;
        }

        String secondID = null;

        // Event attendance uses two columns as its primary key
        if (table.equals("EVENT_ATTENDANCE")) {

            secondID = JOptionPane.showInputDialog(
                    this,
                    "Enter DonorID:"
            );

            if (secondID == null || secondID.trim().isEmpty()) {
                return;
            }
        }

        // Confirm before deleting
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this record?",
                "Confirm DELETE",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        // Build DELETE statement
        String sql = "DELETE FROM " + table +
                " WHERE " + fields[0] + " = ?";

        if (secondID != null) {
            sql += " AND DonorID = ?";
        }

        // Execute DELETE command
        try (Connection connection = connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, Integer.parseInt(id.trim()));

            if (secondID != null) {
                statement.setInt(2, Integer.parseInt(secondID.trim()));
            }

            int rows = statement.executeUpdate();

            JOptionPane.showMessageDialog(
                    this,
                    rows + " record(s) deleted."
            );

            refreshSection();

        } catch (Exception e) {
            showError(e);
        }
    }

    //-------------------------------------//
    // SQL FIELD HANDLING                  //
    //-------------------------------------//

    // Convert user input into the proper SQL data type
    /**
     * @Param statement - Prepared statement receiving the value.
     * @Param position - One-based JDBC parameter index.
     * @Param field - Database column name.
     * @Param input - Form control or raw input value.
     * @Task Convert form input to the appropriate JDBC parameter type.
     * @Output No return value; performs the described operation.
     */
    private void setField(
            PreparedStatement statement,
            int position,
            String field,
            String input) throws SQLException {

        String value = input.trim();

        // Empty fields are stored as NULL
        if (value.isEmpty()) {

            statement.setNull(position, Types.NULL);

        } else if ((field.toLowerCase().contains("date") || field.equals("RepGraduationYear"))) {

            // Date values must follow YYYY-MM-DD
            statement.setDate(
                    position,
                    Date.valueOf(java.time.LocalDate.parse(value))
            );

        } else if (field.endsWith("ID")
                || field.equals("DonorGraduationYear")
                || field.equals("NumOfPayments")
                || field.equals("PledgeFiscalYear")) {

            // Whole numbers
            statement.setInt(position, Integer.parseInt(value));

        } else if (field.equals("AmountPledged")
                || field.equals("PaymentAmount")
                || field.equals("PaymentDue") || field.equals("MatchingAmount") || field.equals("CircleMinimumAmount") || field.equals("CircleMaxAmount")) {

            // Monetary values
            statement.setBigDecimal(
                    position,
                    new BigDecimal(value)
            );

        } else {

            // Text values
            statement.setString(position, value);
        }
    }

    //-------------------------------------//
    // DISPLAY DATABASE RECORDS            //
    //-------------------------------------//

    /**
     * @Param results - ResultSet containing the current row.
     * @Param column - One-based result column index.
     * @Task Format a database result value for display.
     * @Output Formatted column value.
     */
    private String displayValue(ResultSet results, int column) throws SQLException {
        int type = results.getMetaData().getColumnType(column);
        if (type == Types.DATE || type == Types.TIMESTAMP || type == Types.TIMESTAMP_WITH_TIMEZONE) {
            Date date = results.getDate(column);
            return date == null ? "" : date.toLocalDate().toString();
        }
        String value = results.getString(column);
        return value == null ? "" : value;
    }

    // Execute a SELECT query and display its results
    /**
     * @Param title - Title of the query results.
     * @Param sql - SQL statement to execute.
     * @Param parameters - Optional bound SQL parameter values.
     * @Task Execute a parameterized SELECT and display its ResultSet.
     * @Output No return value; performs the described operation.
     */
    private void displayQuery(String title, String sql, Object... parameters) {

        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            // Bind filter values before executing the query
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }

            try (ResultSet results = statement.executeQuery()) {

            ResultSetMetaData columns = results.getMetaData();
            int columnCount = columns.getColumnCount();

            StringBuilder output = new StringBuilder();
            output.append(title).append("\n\n");

            int recordCount = 0;

            // Display each returned record
            while (results.next()) {

                recordCount++;

                output.append("Record ")
                        .append(recordCount)
                        .append("\n");

                for (int i = 1; i <= columnCount; i++) {

                    String name = columns.getColumnLabel(i);
                    String value = displayValue(results, i);

                    output.append(name)
                            .append(": ")
                            .append(value)
                            .append("\n");
                }

                output.append(
                        "----------------------------------------\n"
                );
            }

            if (recordCount == 0) {
                output.append("No records found.\n");
            }

            textArea.setText(output.toString());
            textArea.setCaretPosition(0);
            }

        } catch (Exception e) {
            showError(e);
        }
    }

    //-------------------------------------//
    // EXPORT REPORT                       //
    //-------------------------------------//

    // Export displayed report to a text file
    /**
     * @Param None.
     * @Task Save the active results pane to a text file.
     * @Output No return value; performs the described operation.
     */
    private void exportReport() {

        String fileExportName = currentSection.replaceAll(" ", "_") + "_Report.txt";

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File(fileExportName));

        int result = fileChooser.showSaveDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {

            try {
                FileWriter writer = new FileWriter(
                        fileChooser.getSelectedFile()
                );

                writer.write(textArea.getText());
                writer.close();

                JOptionPane.showMessageDialog(
                        this,
                        "Report exported successfully!"
                );

            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                        this,
                        "Error exporting report."
                );
            }
        }
    }

    /* Beginning of Alex's Functions */

    //-------------------------------------//
    // DONOR INFORMATION                   //
    //-------------------------------------//

    /**
     * @Param None.
     * @Task Display the donor info.
     * @Output No return value; performs the described operation.
     */
    private void showDonorInfo() {

        // Display donors and their donor circles
        String sql =
                "SELECT d.DonorID, d.DonorName, d.DonorAddress, " +
                "d.DonorPhoneNumber, d.DonorGraduationYear, " +
                "d.DonorCircleID, c.CircleName " +
                "FROM DONOR d " +
                "LEFT JOIN DONOR_CIRCLE c " +
                "ON d.DonorCircleID = c.DonorCircleID " +
                "ORDER BY d.DonorID";

        displayQuery("DONOR INFORMATION", sql);
    }

    //-------------------------------------//
    // DONOR GIVING HISTORY                //
    //-------------------------------------//

    /**
     * @Param None.
     * @Task Display the donor giving history.
     * @Output No return value; performs the described operation.
     */
    private void showDonorGivingHistory() {

        // Display pledges and the recorded payments for each donor
        String sql =
                "SELECT p.PledgeID, d.DonorID, d.DonorName, " +
                "p.PledgeDate, p.PledgeFiscalYear, " +
                "p.AmountPledged, p.PledgePaymentMethod, " +
                "p.NumOfPayments, " +
                "NVL((SELECT SUM(x.PaymentAmount) " +
                "FROM PAYMENT x WHERE x.PledgeID = p.PledgeID), 0) " +
                "AS TotalRecordedPayments " +
                "FROM PLEDGE p " +
                "JOIN DONOR d ON p.DonorID = d.DonorID " +
                "ORDER BY d.DonorID, p.PledgeDate";

        displayQuery("DONOR GIVING HISTORY", sql);
    }

    //-------------------------------------//
    // PAYMENTS DUE REPORT                 //
    //-------------------------------------//

    /**
     * @Param None.
     * @Task Display the payments due report.
     * @Output No return value; performs the described operation.
     */
    private void showPaymentsDueReport() {

        // Display outstanding payments and overdue status
        String sql =
                "SELECT p.PaymentID, d.DonorName, d.DonorAddress, " +
                "p.PledgeID, g.AmountPledged, " +
                "p.PaymentAmount, p.PaymentDue, p.PaymentDueDate, " +
                "CASE " +
                "WHEN p.PaymentDueDate < TRUNC(SYSDATE) - 30 " +
                "THEN 'OVERDUE' " +
                "ELSE 'NOT OVER 30 DAYS' END AS Status " +
                "FROM PAYMENT p " +
                "JOIN PLEDGE g ON p.PledgeID = g.PledgeID " +
                "JOIN DONOR d ON g.DonorID = d.DonorID " +
                "WHERE p.PaymentDue > 0 " +
                "ORDER BY p.PaymentDueDate";

        displayQuery("PAYMENTS DUE REPORT", sql);
    }

    //-------------------------------------//
    // EVENT REPORT                        //
    //-------------------------------------//

    /**
     * @Param None.
     * @Task Display the event report.
     * @Output No return value; performs the described operation.
     */
    private void showEventReport() {

        // Display fundraising events and their attendees
        String sql =
                "SELECT f.EventID, f.EventName, f.EventDate, " +
                "f.EventLocation, COUNT(a.DonorID) AS AttendeeCount " +
                "FROM FUNDRAISING_EVENT f " +
                "LEFT JOIN EVENT_ATTENDANCE a " +
                "ON f.EventID = a.EventID " +
                "LEFT JOIN DONOR d ON a.DonorID = d.DonorID " +
                "GROUP BY f.EventID, f.EventName, f.EventDate, f.EventLocation " +
                "ORDER BY f.EventDate DESC, f.EventName";

        displayQuery("EVENT REPORT", sql);
    }

    //-------------------------------------//
    // PHONOTHON VOLUNTEER CONTACT LIST    //
    //-------------------------------------//

    /**
     * @Param None.
     * @Task Display the phonothon volunteer contact list.
     * @Output No return value; performs the described operation.
     */
    private void showPhonothonVolunteerContactList() {

        // Display all volunteers and their contact information
        String sql =
                "SELECT VolunteerID, VolunteerName, " +
                "VolunteerContactInformation " +
                "FROM PHONOTHON_VOLUNTEER " +
                "ORDER BY VolunteerID";

        displayQuery("PHONOTHON VOLUNTEER CONTACT LIST", sql);
    }

    /* End of Alex's Functions       */
    /*-------------------------------*/
    /* Beginning of Liam's Functions */

    /**
     * @Param None.
     * @Task Display the annual donor report.
     * @Output No return value; performs the described operation.
     */
    private void showAnnualDonorReport() {
        // Group by the fiscal year stored on each pledge.
        String sql = "SELECT p.PledgeFiscalYear, d.DonorID, d.DonorName, c.CircleName, "
                + "COUNT(*) AS PledgeCount, SUM(p.AmountPledged) AS TotalPledged, "
                + "SUM(NVL(x.TotalPaid, 0)) AS TotalPaid "
                + "FROM PLEDGE p JOIN DONOR d ON p.DonorID = d.DonorID "
                + "LEFT JOIN DONOR_CIRCLE c ON d.DonorCircleID = c.DonorCircleID "
                + "LEFT JOIN (SELECT PledgeID, SUM(PaymentAmount) AS TotalPaid "
                + "FROM PAYMENT GROUP BY PledgeID) x ON p.PledgeID = x.PledgeID "
                + "GROUP BY p.PledgeFiscalYear, d.DonorID, d.DonorName, c.CircleName "
                + "ORDER BY p.PledgeFiscalYear DESC, d.DonorName, d.DonorID";
        displayQuery("ANNUAL DONOR REPORT", sql);
    }

    /**
     * @Param None.
     * @Task Display the monthly fundraising report.
     * @Output No return value; performs the described operation.
     */
    private void showMonthlyFundraisingReport() {
        // PAYMENT has no received date, so paid amounts are grouped by pledge month.
        String sql = "SELECT TO_CHAR(TRUNC(p.PledgeDate, 'MM'), 'YYYY-MM') AS PledgeMonth, "
                + "COUNT(*) AS PledgeCount, COUNT(DISTINCT p.DonorID) AS DonorCount, "
                + "SUM(p.AmountPledged) AS TotalPledged, SUM(NVL(x.TotalPaid, 0)) AS PaidOnPledges "
                + "FROM PLEDGE p LEFT JOIN (SELECT PledgeID, SUM(PaymentAmount) AS TotalPaid "
                + "FROM PAYMENT GROUP BY PledgeID) x ON p.PledgeID = x.PledgeID "
                + "GROUP BY TRUNC(p.PledgeDate, 'MM') ORDER BY PledgeMonth DESC";
        displayQuery("MONTHLY FUNDRAISING REPORT BY PLEDGE MONTH", sql);
    }

    /**
     * @Param None.
     * @Task Display the class rep contact list.
     * @Output No return value; performs the described operation.
     */
    private void showClassRepContactList() {
        displayQuery("CLASS REPRESENTATIVE CONTACT LIST",
                "SELECT RepresentativeID, RepresentativeName, "
                + "EXTRACT(YEAR FROM RepGraduationYear) AS GraduationYear, RepContactInformation "
                + "FROM CLASS_REPRESENTATIVE ORDER BY GraduationYear, RepresentativeName, RepresentativeID");
    }

    /**
     * @Param None.
     * @Task Display the matching gift info.
     * @Output No return value; performs the described operation.
     */
    private void showMatchingGiftInfo() {
        displayQuery("MATCHING GIFT INFORMATION",
                "SELECT m.MatchingGiftID, p.PledgeID, d.DonorID, d.DonorName, p.AmountPledged, "
                + "c.CorporationName, c.CorporationContactInformation, c.CorporationAddress, "
                + "m.MatchingAmount, m.MatchingPaymentDate "
                + "FROM MATCHING_GIFT m JOIN CORPORATION c ON m.CorporationID = c.CorporationID "
                + "JOIN PLEDGE p ON m.PledgeID = p.PledgeID "
                + "JOIN DONOR d ON p.DonorID = d.DonorID ORDER BY m.MatchingGiftID");
    }

    /**
     * @Param None.
     * @Task Display the annual fund gift entry form.
     * @Output No return value; performs the described operation.
     */
    private void showAnnualFundGiftEntryForm() {
        textArea.setText("ANNUAL FUND GIFT ENTRY FORM\n\n"
                + "Use INSERT to record a pledge with an optional payment and matching gift.\n"
                + "Use SELECT to list recorded pledges.\n"
                + "Enter dates as YYYY-MM-DD and use existing donor and corporation IDs.");
        textArea.setCaretPosition(0);
    }

    /**
     * @Param None.
     * @Task Record a pledge and optional payment and matching gift in one transaction.
     * @Output No return value; performs the described operation.
     */
    private void insertGift() {
        String[] fields = {"Donor ID *", "Pledge date (YYYY-MM-DD) *", "Pledge amount *",
                "Payment method *", "Number of payments *", "Fiscal year *",
                "Payment amount (optional)", "Amount still due (optional)",
                "Payment due date (YYYY-MM-DD, optional)", "Matching corporation ID * (if matching)",
                "Matching amount * (if matching)", "Matching payment date (YYYY-MM-DD, optional)", "New pledge ID *", "New payment ID (if payment)", "New matching gift ID (if matching)"};
        JComponent[] inputs = new JComponent[fields.length];
        JPanel form = new JPanel(new GridLayout(fields.length, 2, 8, 8));
        for (int i = 0; i < fields.length; i++) {
            form.add(new JLabel(fields[i]));
            try { inputs[i] = inputFor(i == 0 ? "DonorID" : i == 9 ? "CorporationID" : i == 3 ? "PledgePaymentMethod" : fields[i], true); } catch (SQLException e) { showError(e); return; }
            form.add(inputs[i]);
        }
        setInput(inputs[4], "1");

        while (JOptionPane.showConfirmDialog(this, form, "Record Annual Fund Gift",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                String[] values = new String[inputs.length];
                for (int i = 0; i < values.length; i++) {
                    values[i] = inputValue(inputs[i]).trim();
                }

                int donorId = Integer.parseInt(values[0]);
                Date pledgeDate = Date.valueOf(java.time.LocalDate.parse(values[1]));
                BigDecimal amount = new BigDecimal(values[2]);
                int numberOfPayments = Integer.parseInt(values[4]);
                int fiscalYear = Integer.parseInt(values[5]);
                if (donorId < 1 || donorId > 999999 || amount.signum() < 0 || values[3].isEmpty()
                        || numberOfPayments < 1 || numberOfPayments > 999
                        || fiscalYear < 1900 || fiscalYear > 2100) {
                    throw new IllegalArgumentException("Check the required pledge fields.");
                }

                boolean hasPayment = !values[6].isEmpty() || !values[7].isEmpty() || !values[8].isEmpty();
                BigDecimal paid = values[6].isEmpty() ? BigDecimal.ZERO : new BigDecimal(values[6]);
                BigDecimal due = values[7].isEmpty() ? BigDecimal.ZERO : new BigDecimal(values[7]);
                Date dueDate = values[8].isEmpty() ? null : Date.valueOf(java.time.LocalDate.parse(values[8]));
                boolean hasMatch = !values[9].isEmpty() || !values[10].isEmpty() || !values[11].isEmpty();
                int corporationId = hasMatch ? Integer.parseInt(values[9]) : 0;
                BigDecimal match = hasMatch ? new BigDecimal(values[10]) : BigDecimal.ZERO;
                Date matchDate = values[11].isEmpty() ? null : Date.valueOf(java.time.LocalDate.parse(values[11]));
                if (paid.signum() < 0 || due.signum() < 0 || match.signum() < 0
                        || (hasMatch && (corporationId < 1 || corporationId > 999999))) {
                    throw new IllegalArgumentException("Check the payment amounts and corporation ID.");
                }

                int pledgeId = Integer.parseInt(values[12]);
                if (hasPayment) Integer.parseInt(values[13]);
                if (hasMatch) Integer.parseInt(values[14]);
                try (Connection connection = connect()) {
                    connection.setAutoCommit(false);
                    try {
                        String sql = "INSERT INTO PLEDGE (PledgeID, DonorID, PledgeDate, AmountPledged, "
                                + "PledgePaymentMethod, NumOfPayments, PledgeFiscalYear) VALUES (?, ?, ?, ?, ?, ?, ?)";
                        try (PreparedStatement statement = connection.prepareStatement(sql)) {
                            statement.setInt(1, pledgeId);
                            statement.setInt(2, donorId);
                            statement.setDate(3, pledgeDate);
                            statement.setBigDecimal(4, amount);
                            statement.setString(5, values[3]);
                            statement.setInt(6, numberOfPayments);
                            statement.setInt(7, fiscalYear);
                            statement.executeUpdate();
                        }
                        if (hasPayment) {
                            try (PreparedStatement statement = connection.prepareStatement(
                                    "INSERT INTO PAYMENT (PaymentID, PledgeID, PaymentAmount, PaymentDue, PaymentDueDate) "
                                    + "VALUES (?, ?, ?, ?, ?)")) {
                                statement.setInt(1, Integer.parseInt(values[13]));
                                statement.setInt(2, pledgeId);
                                statement.setBigDecimal(3, paid);
                                statement.setBigDecimal(4, due);
                                statement.setDate(5, dueDate);
                                statement.executeUpdate();
                            }
                        }
                        if (hasMatch) {
                            try (PreparedStatement statement = connection.prepareStatement(
                                    "INSERT INTO MATCHING_GIFT "
                                    + "(MatchingGiftID, PledgeID, CorporationID, MatchingAmount, MatchingPaymentDate) "
                                    + "VALUES (?, ?, ?, ?, ?)")) {
                                statement.setInt(1, Integer.parseInt(values[14]));
                                statement.setInt(2, pledgeId);
                                statement.setInt(3, corporationId);
                                statement.setBigDecimal(4, match);
                                statement.setDate(5, matchDate);
                                statement.executeUpdate();
                            }
                        }
                        connection.commit();
                    } catch (SQLException e) {
                        try {
                            connection.rollback();
                        } catch (SQLException rollbackError) {
                            e.addSuppressed(rollbackError);
                        }
                        throw e;
                    }
                }
                textArea.setText("Gift saved. Pledge ID: " + pledgeId);
                return;
            } catch (NumberFormatException | java.time.format.DateTimeParseException e) {
                showError(new IllegalArgumentException("Enter valid numbers and dates (YYYY-MM-DD)."));
            } catch (IllegalArgumentException e) {
                showError(e);
            } catch (SQLException e) {
                showError(e);
                if ("Connection canceled.".equals(e.getMessage())) return;
            }
        }
    }

    /* End of Liam's Functions       */

    //-------------------------------------//
    // MAIN METHOD                         //
    //-------------------------------------//

    /**
     * @Param args - Command-line arguments.
     * @Task Launch the Swing application on the event dispatch thread.
     * @Output No return value; performs the described operation.
     */
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            AnnualDatabase window = new AnnualDatabase();

            window.setTitle("Beta University Annual Fund");
            window.setSize(1000, 650);
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
