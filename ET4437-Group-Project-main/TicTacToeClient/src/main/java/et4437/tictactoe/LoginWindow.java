package et4437.tictactoe;

import com.tttws.TicTacToeWS;
import javax.swing.JFrame;
import javax.swing.*;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
// Importing JOptionPane for ShowMessageDialog prompts
import javax.swing.JOptionPane;

/**
 * Login window
 * Player enters a username and password, and credentials are checked with
 * proxy.login(username, password). 
 * 
 * the login returns an int, where its a uid if above 0, 0 for a wrong username
 * or wrong password, or -1 for a web service error
 * 
 * the web service call runs on a separate thread so that the window doesn't
 * freeze while the main loop is executing, and then the result is handed
 * back to the thread with invokeLater
 * 
 * @author Ivan
 */

public class LoginWindow extends JFrame {
    // define all instance variables as private
    private final TicTacToeWS proxy;
    private final JFrame startWindow;
    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JLabel userLabel;
    private final JLabel passLabel;
    private final JButton loginBtn;
    private final JButton cancelBtn;
    
    
    public LoginWindow(TicTacToeWS proxy, JFrame startWindow) {
        this.proxy = proxy;
        this.startWindow = startWindow;
        
        BaseWindow.configureFrame(this, "Tic Tac Toe - Login");
        
        JPanel panel = new JPanel();
        BaseWindow.configurePanel(panel);
        // Use spring layout this time; many fields and buttons in use
        SpringLayout layout = new SpringLayout();
        panel.setLayout(layout);
        
        // create a username label
        userLabel = new JLabel("Username:");
        panel.add(userLabel);
        // create a new text field for username
        usernameField = new JTextField(15);
        panel.add(usernameField);
        usernameField.addActionListener(e-> attemptLogin());
        // create a password label
        passLabel = new JLabel("Password: ");
        panel.add(passLabel);
        // create a new password field for password
        passwordField = new JPasswordField(15);
        passwordField.addActionListener(e-> attemptLogin());
        panel.add(passwordField);
        // create push button for login
        loginBtn = new JButton("Login");
        loginBtn.addActionListener(e -> attemptLogin());
        panel.add(loginBtn);
        // create push button for cancel
        cancelBtn = new JButton("Cancel");
        cancelBtn.addActionListener(e->dispose()); // close when cancel pressed
        panel.add(cancelBtn);
        
        // row 1 - username label and field
        layout.putConstraint(SpringLayout.WEST, userLabel, 6, SpringLayout.WEST, panel);
        layout.putConstraint(SpringLayout.NORTH, userLabel, 8, SpringLayout.NORTH, panel);
        layout.putConstraint(SpringLayout.WEST, usernameField, 80, SpringLayout.WEST, userLabel);
        layout.putConstraint(SpringLayout.NORTH, usernameField, 0, SpringLayout.NORTH, userLabel);
        
        // row2 - password label and field
        layout.putConstraint(SpringLayout.WEST, passLabel, 6, SpringLayout.WEST, panel);
        layout.putConstraint(SpringLayout.NORTH, passLabel, 8 + 30, SpringLayout.NORTH, panel);
        layout.putConstraint(SpringLayout.WEST, passwordField, 80, SpringLayout.WEST, passLabel);
        layout.putConstraint(SpringLayout.NORTH, passwordField, 0, SpringLayout.NORTH, passLabel);
        
        // Row 3: buttonss
        layout.putConstraint(SpringLayout.WEST, loginBtn, 0, SpringLayout.WEST, passwordField);
        layout.putConstraint(SpringLayout.NORTH, loginBtn, 8 + 70, SpringLayout.NORTH, panel);
        layout.putConstraint(SpringLayout.WEST, cancelBtn, 8, SpringLayout.EAST, loginBtn);
        layout.putConstraint(SpringLayout.NORTH, cancelBtn, 0, SpringLayout.NORTH, loginBtn);
        
        add(panel);
   
        
    }
    
    /**
     * fills username and focuses password textfield: used after registering
     */
    public void setUsername(String username){
        usernameField.setText(username);
        passwordField.requestFocusInWindow(); // autmatically focuses password 
        // text field
    }
    
    /**
     * validates credential input and calls proxy.login(user,pass) on backgrpound
     * thread
     */
    private void attemptLogin(){
        String username = usernameField.getText().trim();
        // probably not secure
        String password = new String(passwordField.getPassword());
        
        if(username.isEmpty() || password.isEmpty()){
            showError("Please enter your credentials.");
            return;
        }
        
        loginBtn.setEnabled(false); // once handled prevent double submission
        
        // run the soap call of proxy.login off of the edt so that the ui
        // doesnt freeze
        new Thread(new Runnable() {
            @Override
            public void run() {
                int result;
                String errorText = null;
                try {
                    result = proxy.login(username, password); // try to login with WSDL via proxy
                } catch (Exception ex){
                    result = -1;
                    ex.printStackTrace();
                }
                final int uid = result;
                // callback goes on queue and thread exits
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        handleLoginResult(uid, username); // handles login and 
                        // updates ui
                    }
                });
            }
        }).start();
    }
    
    /** runs on the main thread with the value proxy.login returned. */
    private void handleLoginResult(int uid, String username) {
        loginBtn.setEnabled(true);
        if (uid > 0) {
            onLoginSuccess(new UserSession(uid, username));
        } else if (uid == 0) { // 
            showError("Wrong username or password.");
            passwordField.setText("");
        } else {
            showError("Server error. Could not log in.");
        }
    }
    
    /**
     * called when player is login, closing the login and start windows
     * TODO (Code Changes row H): open the lobby here, e.g.
     * WindowNavigation.openLobby(proxy, session); until then this only
     * confirms the login.
     */
    private void onLoginSuccess(UserSession session) {
        JOptionPane.showMessageDialog(this,
                "Logged in as " + session.getUsername() + " (user id " + session.getUid() + ").",
                "Login successful", JOptionPane.INFORMATION_MESSAGE);
        // basically closes window
        WindowNavigation.openLobbyWindow(proxy, session);
        dispose();
        if (startWindow != null) {
            startWindow.dispose();
        }
    }
    
    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message);
    }
}