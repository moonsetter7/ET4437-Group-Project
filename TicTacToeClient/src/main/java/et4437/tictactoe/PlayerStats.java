package et4437.tictactoe;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Win/loss/draw record for one player, plus the logic that works these
 * numbers out from the web service's league table.
 *
 * proxy.leagueTable() returns one line per game that has two players:
 *
 *     gameId,player1Username,player2Username,gamestate,started
 *
 * where gamestate is: -1 waiting, 0 in progress, 1 player 1 won,
 * 2 player 2 won, 3 draw. Only games with state 1, 2 or 3 count towards
 * a record. Used by both ScoreWindow and LeaderboardWindow.
 *
 * @author Logan
 */
public class PlayerStats {

    private final String username;
    private int wins;
    private int losses;
    private int draws;

    /** @param username the player this record belongs to */
    public PlayerStats(String username) {
        this.username = username;
    }

    public String getUsername() { return username; }
    public int getWins()   { return wins; }
    public int getLosses() { return losses; }
    public int getDraws()  { return draws; }

    /** @return the number of finished games */
    public int getPlayed() { return wins + losses + draws; }

    /**
     * True if the response is a real failure (null, empty or an ERROR
     * message). "ERROR-NOGAMES" is NOT treated as a failure because it just
     * means nobody has played yet.
     */
    public static boolean isServiceError(String response) {
        if (response == null || response.isBlank()) {
            return true;
        }
        String r = response.trim();
        return r.startsWith("ERROR") && !r.equals("ERROR-NOGAMES");
    }

    /**
     * Turns the league table text into one PlayerStats per username.
     * Players who only have unfinished games appear with all zeros.
     *
     * @param response the String returned by proxy.leagueTable()
     * @return map of username to record (empty if there are no games or the
     *         response is an error); insertion ordered
     */
    public static Map<String, PlayerStats> fromLeagueTable(String response) {
        Map<String, PlayerStats> stats = new LinkedHashMap<>();
        if (isServiceError(response) || response.trim().equals("ERROR-NOGAMES")) {
            return stats;
        }
        for (String line : response.trim().split("\n")) {
            String[] f = line.trim().split(",");
            if (f.length < 4) {
                continue; // malformed line
            }
            int state;
            try {
                state = Integer.parseInt(f[3].trim());
            } catch (NumberFormatException e) {
                continue;
            }
            PlayerStats p1 = stats.computeIfAbsent(f[1].trim(), PlayerStats::new);
            PlayerStats p2 = stats.computeIfAbsent(f[2].trim(), PlayerStats::new);
            if (state == 1) {
                p1.wins++;
                p2.losses++;
            } else if (state == 2) {
                p2.wins++;
                p1.losses++;
            } else if (state == 3) {
                p1.draws++;
                p2.draws++;
            }
            // states -1 and 0: game not finished, nothing to count
        }
        return stats;
    }
}
