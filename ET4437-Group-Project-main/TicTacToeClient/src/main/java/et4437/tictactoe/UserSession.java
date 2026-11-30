package et4437.tictactoe;

/**
 * holds the player's credentials for the application runtime
 * created by LoginWindow when login is successful
 * @author Ivan
 */
public class UserSession {

    private final int uid;
    private final String username;

    /**
     * @param uid      the user id provided by the proxy.login
     * @param username username the layer logged in with
     */
    public UserSession(int uid, String username) {
        this.uid = uid;
        this.username = username;
    }

    /** @return the logged-in player's user id */
    public int getUid() {
        return uid;
    }

    /** @return the logged-in player's username */
    public String getUsername() {
        return username;
    }
}
