package et4437.tictactoe;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import javax.swing.SwingUtilities;

/**
 * Background task that deletes a game nobody has joined within 15 minutes
 * (spec requirement 5f).
 *
 * One cleaner is started per created game:
 * <pre>
 *   GameTimeoutCleaner c = new GameTimeoutCleaner(
 *           gameId,
 *           gid -> proxy.deleteGame(gid, uid),   // raw service response
 *           () -> closeBoardAndTellPlayer());    // runs only if deleted
 *   c.start();
 *   // when an opponent joins:  c.cancel();
 * </pre>
 * It sleeps without using the CPU until the timeout is reached, or until
 * cancel() is called. The web service itself refuses to delete a game that
 * has already started (it answers "ERROR-GAMESTARTED"), so even a late
 * cancel can never remove a game in progress.
 *
 * @author Logan
 */
public class GameTimeoutCleaner implements Runnable {

    /** The 15 minute limit from the specification, in milliseconds. */
    public static final long DEFAULT_TIMEOUT_MS = 15L * 60 * 1000;

    private final int gameId;
    private final long createdAt;          // creation timestamp (ms)
    private final long timeoutMs;
    private final IntFunction<String> deleter;
    private final Runnable onDeleted;
    private final CountDownLatch cancelLatch = new CountDownLatch(1);

    /**
     * Cleaner with the standard 15 minute timeout.
     *
     * @param gameId    the game to delete
     * @param deleter   performs proxy.deleteGame(gid, uid) and returns its
     *                  response ("1" on success)
     * @param onDeleted called on the Swing thread if the game was deleted;
     *                  may be null
     */
    public GameTimeoutCleaner(int gameId, IntFunction<String> deleter, Runnable onDeleted) {
        this(gameId, DEFAULT_TIMEOUT_MS, deleter, onDeleted);
    }

    /** Same as above with a custom timeout (use a few seconds for testing). */
    public GameTimeoutCleaner(int gameId, long timeoutMs,
            IntFunction<String> deleter, Runnable onDeleted) {
        this.gameId = gameId;
        this.timeoutMs = timeoutMs;
        this.deleter = deleter;
        this.onDeleted = onDeleted;
        this.createdAt = System.currentTimeMillis(); // start of the countdown
    }

    /** Starts the cleaner on its own daemon thread (won't block app exit). */
    public Thread start() {
        Thread t = new Thread(this, "GameTimeoutCleaner-" + gameId);
        t.setDaemon(true);
        t.start();
        return t;
    }

    /** Stops the countdown, e.g. because an opponent joined the game. */
    public void cancel() {
        cancelLatch.countDown();
    }

    @Override
    public void run() {
        long remaining = timeoutMs - (System.currentTimeMillis() - createdAt);
        try {
            // Returns true if cancel() was called before the time ran out
            if (cancelLatch.await(Math.max(remaining, 0), TimeUnit.MILLISECONDS)) {
                return;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        String result;
        try {
            result = deleter.apply(gameId);
        } catch (RuntimeException e) {
            return; // server unreachable: nothing more we can do
        }
        // "1" = deleted. "ERROR-GAMESTARTED" = someone joined, leave it alone.
        if (result != null && result.trim().equals("1") && onDeleted != null) {
            SwingUtilities.invokeLater(onDeleted);
        }
    }
}
