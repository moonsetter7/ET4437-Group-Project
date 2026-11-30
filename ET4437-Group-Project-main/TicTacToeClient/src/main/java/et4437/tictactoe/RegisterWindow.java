package et4437.tictactoe;

import com.tttws.TicTacToeWS;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingUtilities;


/**
 * Register window
 * Player with no credentials enters a username and password with
 * proxy.register(username,password,name,surname).
 * 
 * register returns a string: a new user id when successful, or else 
 * error-repeat (username taken), error-insert, error-retrieve, or error-db.
 * the player is sent to the login window with the username filled in on success
 * @author Ivan
 */
public class RegisterWindow extends JFrame {
    // define all instance variables as private
    private final TicTacToeWS proxy;
    private final JFrame startWindow;
    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JTextField nameField;
    private final JTextField surnameField;
    private final JLabel userLabel;
    private final JLabel passLabel;
    private final JLabel nameLabel;
    private final JLabel surnameLabel;
    private final JButton registerBtn;
    private final JButton cancelBtn;


    public RegisterWindow(TicTacToeWS proxy, JFrame startWindow) {
        this.proxy = proxy;
        this.startWindow = startWindow;

        BaseWindow.configureFrame(this, "Tic Tac Toe - Register");

        JPanel panel = new JPanel();
        BaseWindow.configurePanel(panel);
        // Use spring layout this time since many fields and buttons in use
        SpringLayout layout = new SpringLayout();
        panel.setLayout(layout);

        // create a username label
        userLabel = new JLabel("Username:");
        panel.add(userLabel);
        // create a new text field for username
        usernameField = new JTextField(15);
        panel.add(usernameField);
        // create a password label
        passLabel = new JLabel("Password:");
        panel.add(passLabel);
        // create a new password field for password
        passwordField = new JPasswordField(15);
        panel.add(passwordField);
        // create a name label
        nameLabel = new JLabel("Name:");
        panel.add(nameLabel);
        // create a new text field for name
        nameField = new JTextField(15);
        panel.add(nameField);
        // create a surname label
        surnameLabel = new JLabel("Surname:");
        panel.add(surnameLabel);
        // create a new text field for surname
        surnameField = new JTextField(15);
        surnameField.addActionListener(e -> attemptRegister()); // Enter on last field registers
        panel.add(surnameField);
        // create push button for register
        registerBtn = new JButton("Register");
        registerBtn.addActionListener(e -> attemptRegister());
        panel.add(registerBtn);
        // create push button for cancel
        cancelBtn = new JButton("Cancel");
        cancelBtn.addActionListener(e -> dispose()); // close when cancel pressed
        panel.add(cancelBtn);

        // row 1 - username label and field
        layout.putConstraint(SpringLayout.WEST, userLabel, 6, SpringLayout.WEST, panel);
        layout.putConstraint(SpringLayout.NORTH, userLabel, 8, SpringLayout.NORTH, panel);
        layout.putConstraint(SpringLayout.WEST, usernameField, 80, SpringLayout.WEST, userLabel);
        layout.putConstraint(SpringLayout.NORTH, usernameField, 0, SpringLayout.NORTH, userLabel);

        // row 2 - password label and field
        layout.putConstraint(SpringLayout.WEST, passLabel, 6, SpringLayout.WEST, panel);
        layout.putConstraint(SpringLayout.NORTH, passLabel, 8 + 30, SpringLayout.NORTH, panel);
        layout.putConstraint(SpringLayout.WEST, passwordField, 80, SpringLayout.WEST, passLabel);
        layout.putConstraint(SpringLayout.NORTH, passwordField, 0, SpringLayout.NORTH, passLabel);

        // row 3 - name label and field
        layout.putConstraint(SpringLayout.WEST, nameLabel, 6, SpringLayout.WEST, panel);
        layout.putConstraint(SpringLayout.NORTH, nameLabel, 8 + 60, SpringLayout.NORTH, panel);
        layout.putConstraint(SpringLayout.WEST, nameField, 80, SpringLayout.WEST, nameLabel);
        layout.putConstraint(SpringLayout.NORTH, nameField, 0, SpringLayout.NORTH, nameLabel);

        // row 4 - surname label and field
        layout.putConstraint(SpringLayout.WEST, surnameLabel, 6, SpringLayout.WEST, panel);
        layout.putConstraint(SpringLayout.NORTH, surnameLabel, 8 + 90, SpringLayout.NORTH, panel);
        layout.putConstraint(SpringLayout.WEST, surnameField, 80, SpringLayout.WEST, surnameLabel);
        layout.putConstraint(SpringLayout.NORTH, surnameField, 0, SpringLayout.NORTH, surnameLabel);

        // row 5 - buttons
        layout.putConstraint(SpringLayout.WEST, registerBtn, 0, SpringLayout.WEST, surnameField);
        layout.putConstraint(SpringLayout.NORTH, registerBtn, 8 + 130, SpringLayout.NORTH, panel);
        layout.putConstraint(SpringLayout.WEST, cancelBtn, 8, SpringLayout.EAST, registerBtn);
        layout.putConstraint(SpringLayout.NORTH, cancelBtn, 0, SpringLayout.NORTH, registerBtn);

        add(panel);
    }

    /** Validates the input and calls proxy.register on a background thread. */
    private void attemptRegister() {
        final String username = usernameField.getText().trim();
        final String password = new String(passwordField.getPassword());
        final String name = nameField.getText().trim();
        final String surname = surnameField.getText().trim();

        if (username.isEmpty() || password.isEmpty() || name.isEmpty() || surname.isEmpty()) {
            showError("Fill in all four fields.");
            return;
        }
        // sql cant use '
        if ((username + password + name + surname).contains("'")) {
            showError("Fields cannot contain the ' character.");
            return;
        }

        registerBtn.setEnabled(false); // prevent double submission

        new Thread(new Runnable() {
            @Override
            public void run() {
                String result;
                try {
                    result = proxy.register(username, password, name, surname); // try to register credentials with wsdl proxy
                } catch (Exception ex) { 
                    result = "ERROR-CONNECTION " + ex.getMessage();
                }
                final String response = result;
                // callback goes on queue and thread exits
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        handleRegisterResult(response, username); // handles login updates ui
                    }
                });
            }
        }).start();
    }

    /** runs on the main thread with the string  proxy.register returned. */
    private void handleRegisterResult(String response, String username) {
        registerBtn.setEnabled(true);

        String r = (response == null) ? "" : response.trim();
        if (r.equals("ERROR-REPEAT")) {
            showError("That username is already taken.");
            return;
        }
        if (r.isEmpty() || r.startsWith("ERROR")) {
            showError("Registration failed: " + (r.isEmpty() ? "no response from server" : r));
            return;
        }
        try {
            Integer.parseInt(r); // success: the new user id
        } catch (NumberFormatException ex) {
            showError("Unexpected server response: " + r);
            return;
        }

        JOptionPane.showMessageDialog(this,
                "Account created. Hello " + username + ".",
                "Registration successful", JOptionPane.INFORMATION_MESSAGE);
        dispose();

        LoginWindow login = new LoginWindow(proxy, startWindow);
        login.setUsername(username);
        login.setVisible(true);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message);
    }
}
