package et4437.tictactoe;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Leaderboard window: wins, losses and draws for every player who has
 * played a game, best player first (most wins, then fewest losses).
 *
 * Data source: the String from proxy.leagueTable(), supplied through a
 * Supplier so this window can be tested without the web service. Pass
 * () -> proxy.leagueTable() once the proxy exists. The call runs on a
 * background thread so the window never freezes.
 *
 * Note: leagueTable only contains games with two players, so a registered
 * user who has never played a game will not appear in the list.
 *
 * @author Logan
 */
public class LeaderboardWindow extends JFrame {

    private static final String[] COLUMNS =
            {"Rank", "Player", "Played", "Wins", "Losses", "Draws"};

    private final Supplier<String> source;
    private final JLabel statusLabel = new JLabel(" ");

    /** Read-only table model; every column except Player holds Integers. */
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 1 ? String.class : Integer.class;
        }
    };

    /**
     * @param leagueTableSource supplies the raw text of proxy.leagueTable()
     */
    public LeaderboardWindow(Supplier<String> leagueTableSource) {
        BaseWindow.configureFrame(this, "Tic Tac Toe - Leaderboard");
        // frames add components straight to the content pane, so colour it too
        BaseWindow.configurePanel((JPanel) getContentPane());
        this.source = leagueTableSource;

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true); // click a header to re-sort
        DefaultTableCellRenderer centre = new DefaultTableCellRenderer();
        centre.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(Integer.class, centre);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> refresh());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        BaseWindow.configurePanel(bottom);
        bottom.add(refreshBtn);
        bottom.add(statusLabel);

        add(scroll, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        refresh();
    }

    /** Reloads the table from the web service (on a background thread). */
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
                    model.setRowCount(0);
                    statusLabel.setText("Could not reach the server.");
                }
            }
        }.execute();
    }

    /** Fills the table from a league table response. */
    private void show(String response) {
        model.setRowCount(0);
        if (PlayerStats.isServiceError(response)) {
            statusLabel.setText("Could not load the leaderboard from the server.");
            return;
        }
        List<PlayerStats> players =
                new ArrayList<>(PlayerStats.fromLeagueTable(response).values());
        players.sort(Comparator.comparingInt(PlayerStats::getWins).reversed()
                .thenComparingInt(PlayerStats::getLosses)
                .thenComparing(PlayerStats::getUsername));

        int rank = 1;
        for (PlayerStats p : players) {
            model.addRow(new Object[]{rank++, p.getUsername(), p.getPlayed(),
                p.getWins(), p.getLosses(), p.getDraws()});
        }
        statusLabel.setText(players.isEmpty()
                ? "No games played yet." : players.size() + " player(s).");
    }
}
