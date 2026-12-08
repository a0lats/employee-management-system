package dao;

import java.sql.Connection;
import java.sql.SQLException;

/** Abstract parent of every DAO: holds the shared connection and runs transactions. */
public abstract class BaseDAO {
    protected final Connection conn;

    protected BaseDAO(Connection conn) {
        this.conn = conn;
    }

    /** Runs the work as one transaction: commit if it all succeeds, roll back on any error. */
    protected <T> T inTransaction(SqlWork<T> work) throws SQLException {
        boolean oldAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            T result = work.run();
            conn.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(oldAutoCommit);
        }
    }
}
