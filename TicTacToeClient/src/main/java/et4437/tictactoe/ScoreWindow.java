package et4437.tictactoe;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

/**
 * Personal score window: the logged-in player's wins, losses and draws.
 *
 * Data source: proxy.leagueTable(), filtered to this player's username.
 * (showAllMyGames does not include the game result, so it cannot be used
 * for scores.) The text is supplied through a Supplier so the window can be
 * tested without the web service; pass () -> proxy.leagueTable() later.
 *
 * @author Logan
 */
public class ScoreWindow extends JFrame {

    private final String username;
    private final Supplier<String> source;

    private final JLabel playedValue = valueLabel();
    private final JLabel winsValue = valueLabel();
    private final JLabel lossesValue = valueLabel();
    private final JLabel drawsValue = valueLabel();
    private final JLabel statusLabel = new JLabel(" ");

    /**
     * @param username          the logged-in player
     * @param leagueTableSource supplies the raw text of proxy.leagueTable()
     */
    public ScoreWindow(String username, Supplier<String> leagueTableSource) {
        BaseWindow.configureFrame(this, "Tic Tac Toe - My Scores");
        // only a few labels, so override the standard size with a smaller one
        setSize(340, 280);
        setLocationRelativeTo(null);
        // frames add components straight to the content pane, so colour it too
        BaseWindow.configurePanel((JPanel) getContentPane());
        this.username = username;
        this.source = leagueTableSource;

        JLabel title = new JLabel("Scores for " + username, SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        title.setBorder(BorderFactory.createEmptyBorder(12, 8, 4, 8));

        JPanel grid = new JPanel(new GridLayout(4, 2, 10, 10));
        BaseWindow.configurePanel(grid);
        grid.setBorder(BorderFactory.createEmptyBorder(8, 40, 8, 40));
        grid.add(new JLabel("Games played:"));
        grid.add(playedValue);
        grid.add(new JLabel("Wins:"));
        grid.add(winsValue);
        grid.add(new JLabel("Losses:"));
        grid.add(lossesValue);
        grid.add(new JLabel("Draws:"));
        grid.add(drawsValue);

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> refresh());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        BaseWindow.configurePanel(bottom);
        bottom.add(refreshBtn);
        bottom.add(statusLabel);

        add(title, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        refresh();
    }

    /** Reloads the player's record (web service call on a background thread). */
    public void refresh() {
        statusLabel.setText("Loading...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return source.get(); // off the Swing thread
            }

            @Override
            protected void done() { // on the Swing thread
                try {
                    show(get());
                } catch (Exception ex) {
                    statusLabel.setText("Could not reach the server.");
                }
            }
        }.execute();
    }

    /** Finds this player's record in the league table and displays it. */
    private void show(String response) {
        if (PlayerStats.isServiceError(response)) {
            statusLabel.setText("Could not load scores from the server.");
            return;
        }
        Map<String, PlayerStats> all = PlayerStats.fromLeagueTable(response);
        PlayerStats me = all.get(username);
        if (me == null) {
            me = new PlayerStats(username); // all zeros
        }
        playedValue.setText(String.valueOf(me.getPlayed()));
        winsValue.setText(String.valueOf(me.getWins()));
        lossesValue.setText(String.valueOf(me.getLosses()));
        drawsValue.setText(String.valueOf(me.getDraws()));
        statusLabel.setText(me.getPlayed() == 0 ? "No finished games yet." : " ");
    }

    private static JLabel valueLabel() {
        JLabel l = new JLabel("-");
        l.setFont(l.getFont().deriveFont(Font.BOLD, 14f));
        return l;
    }
}
