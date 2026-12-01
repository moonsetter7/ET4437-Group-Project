package et4437.tictactoe;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

/**
 * Mouse handling for the open games table in the lobby.
 *
 * Double-clicking a row joins that game. The same action is available to
 * the "Join Selected Game" button through {@link #joinSelected()}. The
 * listener does not talk to the web service: it finds the selected game id
 * and hands it to the supplied callback (which will call proxy.joinGame
 * and open the board).
 *
 * @author Logan
 */
public class LobbyTableListener extends MouseAdapter {

    private final JTable table;
    private final OpenGamesTableModel model;
    private final IntConsumer onJoin;
    private final String username; 

    /**
     * @param table  the open games table
     * @param model  the model behind the table
     * @param username the username of the player
     * @param onJoin called with the game id when the player joins a game
     */
    public LobbyTableListener(JTable table, OpenGamesTableModel model, String username, IntConsumer onJoin) {
        this.table = table;
        this.model = model;
        this.username = username;
        this.onJoin = onJoin;
    }

    /** Double-click with the left button joins the clicked row's game. */
    @Override
    public void mouseClicked(MouseEvent e) {
        if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
            int row = table.rowAtPoint(e.getPoint());
            if (row >= 0) {
                table.setRowSelectionInterval(row, row);
                joinSelected();
            }
        }
    }

    /** Joins the selected game, or asks the player to select one first. */
    public void joinSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(table,
                    "Select a game from the list first.",
                    "No game selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        // prevent joining your own game
        int modelRow = table.convertRowIndexToModel(row);
        String creator = String.valueOf(model.getValueAt(modelRow, 1));
        if(creator.equals(username)) {
            JOptionPane.showMessageDialog(table,
                    "You can't join your own game",
                    "Join game", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int gameId = model.getGameId(table.convertRowIndexToModel(row));
        if (gameId >= 0) {
            onJoin.accept(gameId);
        }
    }
}
