package et4437.tictactoe;

import javax.swing.table.DefaultTableModel;

/**
 * Table model for the "open games" JTable in the lobby.
 *
 * Columns: Game ID, Creator, Start Time.
 *
 * It is fed directly with the String returned by the web service operation
 * proxy.showOpenGames(). That String has one game per line (separated by
 * "\n") and the fields of a game separated by commas:
 *
 *     gameId,creatorUsername,startTime
 *
 * On failure the service returns "ERROR-NOGAMES" (no open games) or
 * "ERROR-DB" (database problem) instead.
 *
 * @author Logan
 */
public class OpenGamesTableModel extends DefaultTableModel {

    /** Column headings shown in the JTable. */
    private static final String[] COLUMNS = {"Game ID", "Creator", "Start Time"};

    /** Creates an empty model with the three columns. */
    public OpenGamesTableModel() {
        super(COLUMNS, 0);
    }

    /** Cells are read-only: the user selects a row, they never edit it. */
    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    /** Game ID column holds Integers so it sorts numerically. */
    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 0 ? Integer.class : String.class;
    }

    /**
     * Replaces the table contents with the games in the web service response.
     *
     * @param response the String returned by proxy.showOpenGames()
     * @return true if the response was valid (an empty list of games counts
     *         as valid); false if the service reported ERROR-DB or the text
     *         could not be understood. The table is cleared in every case.
     */
    public boolean refresh(String response) {
        setRowCount(0); // remove old rows

        if (response == null || response.isBlank()) {
            return false;
        }
        String trimmed = response.trim();
        if (trimmed.equals("ERROR-NOGAMES")) {
            return true;  // not a failure, just nothing to show
        }
        if (trimmed.startsWith("ERROR")) {
            return false; // ERROR-DB or other service error
        }

        for (String line : trimmed.split("\n")) {
            String[] f = line.trim().split(",");
            if (f.length < 3) {
                continue; // skip malformed line
            }
            try {
                int gameId = Integer.parseInt(f[0].trim());
                addRow(new Object[]{gameId, f[1].trim(), f[2].trim()});
            } catch (NumberFormatException e) {
                // skip lines whose first field is not a number
            }
        }
        return true;
    }

    /**
     * Returns the game ID stored in a table row, used when the player joins.
     *
     * @param row the selected row index (convert with
     *            table.convertRowIndexToModel first if sorting is enabled)
     * @return the game ID, or -1 if the row is invalid
     */
    public int getGameId(int row) {
        if (row < 0 || row >= getRowCount()) {
            return -1;
        }
        return (Integer) getValueAt(row, 0);
    }
}
