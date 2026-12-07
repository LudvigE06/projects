package se.lu.ics.data;

/**
 * Thrown by the data access layer when something goes wrong with the database.
 * Controllers catch this and show the message to the user.
 */
public class DaoException extends Exception {

    public DaoException(String message) {
        super(message);
    }

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
