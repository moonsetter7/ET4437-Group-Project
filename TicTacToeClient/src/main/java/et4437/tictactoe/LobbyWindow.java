package et4437.tictactoe;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;

/**
 * Main game lobby window, shown after a successful login or registration.
 *
 * It displays the logged-in player's name, the action buttons (Create Game,
 * My Scores, Leaderboard, Refresh, Join Game) and a table of open games
 * waiting for an opponent.
 *
 * The window does NOT talk to the web service itself. Everything it needs
 * from the outside world goes through the {@link LobbyActions} interface,
 * so it can be built and tested before the SOAP proxy exists. When the
 * proxy is ready, implement LobbyActions with calls such as
 * proxy.showOpenGames() and proxy.newGame(uid).
 * @author Logan
 */
public class LobbyWindow extends JFrame {

    /**
     * What the lobby needs from the rest of the application.
     */
    public interface LobbyActions {
        /** @return the raw String from proxy.showOpenGames(). May block. */
        String fetchOpenGames();

        /** Create a new game (proxy.newGame) and open the board. */
        void createGame();

        /** Join the game with this id (proxy.joinGame) and open the board. */
        void joinGame(int gameId);

        /** Open the personal score window. */
        void showScores();

        /** Open the leaderboard window. */
        void showLeaderboard();
    }

    /** How often the open games list refreshes by itself (milliseconds). */
    private static final int AUTO_REFRESH_MS = 5000;

    private final LobbyActions actions;
    private final OpenGamesTableModel model = new OpenGamesTableModel();
    private final JTable table = new JTable(model);
    private final JLabel statusLabel = new JLabel(" ");
    private final javax.swing.Timer refreshTimer;

    /**
     * Builds the lobby.
     *
     * @param username the logged-in player's name, shown at the top
     * @param actions  callbacks the lobby uses to reach the web service
     */
    public LobbyWindow(String username, LobbyActions actions) {
        super("Tic Tac Toe - Lobby");
        this.actions = actions;

        // ---- top: welcome text and action buttons ----
        JLabel welcome = new JLabel("Welcome, " + username + "!");
        welcome.setFont(welcome.getFont().deriveFont(java.awt.Font.BOLD, 16f));

        JButton createBtn = new JButton("Create Game");
        JButton scoresBtn = new JButton("My Scores");
        JButton boardBtn = new JButton("Leaderboard");
        JButton refreshBtn = new JButton("Refresh");

        createBtn.addActionListener(e -> actions.createGame());
        scoresBtn.addActionListener(e -> actions.showScores());
        boardBtn.addActionListener(e -> actions.showLeaderboard());
        refreshBtn.addActionListener(e -> refresh());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(createBtn);
        buttons.add(scoresBtn);
        buttons.add(boardBtn);
        buttons.add(refreshBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        top.add(welcome, BorderLayout.NORTH);
        top.add(buttons, BorderLayout.CENTER);

        // ---- centre: open games table ----
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) { // double-click joins
                    joinSelected();
                }
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder("Open games"));

        // ---- bottom: join button and status text ----
        JButton joinBtn = new JButton("Join Selected Game");
        joinBtn.addActionListener(e -> joinSelected());

        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        bottom.add(joinBtn, BorderLayout.WEST);
        bottom.add(statusLabel, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        // ---- auto refresh so new games appear without pressing Refresh ----
        refreshTimer = new javax.swing.Timer(AUTO_REFRESH_MS, e -> refresh());
        refreshTimer.start();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(560, 400);
        setLocationRelativeTo(null);
        refresh(); // first load
    }

    /**
     * Reloads the open games table. The web service call runs on a
     * background thread (SwingWorker) so the window never freezes, and the
     * table is updated back on the Swing thread. The selected game stays
     * selected if it is still in the list.
     */
    public void refresh() {
        final int selectedId = model.getGameId(table.getSelectedRow());

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return actions.fetchOpenGames(); // runs off the Swing thread
            }

            @Override
            protected void done() { // runs on the Swing thread
                try {
                    boolean ok = model.refresh(get());
                    if (!ok) {
                        statusLabel.setText("Could not load games from the server.");
                    } else if (model.getRowCount() == 0) {
                        statusLabel.setText("No open games. Create one!");
                    } else {
                        statusLabel.setText(model.getRowCount() + " open game(s).");
                        reselect(selectedId);
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Could not reach the server.");
                }
            }
        }.execute();
    }

    /** Re-selects the row with the given game id, if it still exists. */
    private void reselect(int gameId) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if (model.getGameId(i) == gameId) {
                table.setRowSelectionInterval(i, i);
                return;
            }
        }
    }

    /** Joins the selected game, or asks the player to select one first. */
    private void joinSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this,
                    "Select a game from the list first.",
                    "No game selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        actions.joinGame(model.getGameId(table.convertRowIndexToModel(row)));
    }

    /** Stops the auto refresh timer when the window is closed. */
    @Override
    public void dispose() {
        refreshTimer.stop();
        super.dispose();
    }
}
