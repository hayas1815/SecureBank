/** Unchecked wrapper so SQL problems do not clutter every method signature. */
class DatabaseException extends RuntimeException {
    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
