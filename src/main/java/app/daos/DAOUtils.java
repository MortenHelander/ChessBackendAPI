package app.daos;

import jakarta.persistence.OptimisticLockException;

public class DAOUtils {

    public static OptimisticLockException findOptimisticLock(Throwable e) {
        Throwable current = e;
        while (current != null) {
            if (current instanceof OptimisticLockException lockException) {
                return lockException;
            }
            current = current.getCause();
        }
        return null;
    }
}
