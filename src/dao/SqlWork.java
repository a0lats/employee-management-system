package dao;

import java.sql.SQLException;

/** A unit of database work that runs inside one transaction. */
@FunctionalInterface
public interface SqlWork<T> {
    T run() throws SQLException;
}
