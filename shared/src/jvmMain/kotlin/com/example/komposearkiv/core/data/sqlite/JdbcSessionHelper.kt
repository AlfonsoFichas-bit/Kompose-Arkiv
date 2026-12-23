package com.example.komposearkiv.core.data.sqlite

import com.example.komposearkiv.core.data.EaSchemaSql
import java.io.Closeable
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Statement
import java.util.UUID

/**
 * Manages the JDBC SQLite `.ark` connection lifecycle, WAL pragmas, schema migrations,
 * re-entrant transactions, WAL checkpoints, and parameterized query execution helpers.
 */
internal class JdbcSessionHelper(val databaseFile: File) : Closeable {
    val conn: Connection
    private var transactionDepth = 0

    init {
        databaseFile.parentFile?.mkdirs()
        conn = DriverManager.getConnection("jdbc:sqlite:${databaseFile.absolutePath}")
        conn.createStatement().use { st ->
            st.execute("PRAGMA journal_mode=WAL;")
            st.execute("PRAGMA synchronous=NORMAL;")
            st.execute("PRAGMA cache_size=-16000;")
            EaSchemaSql.createTableStatements.forEach { st.execute(it) }
            migrateLegacyColumns(st)
            EaSchemaSql.createIndexStatements.forEach { st.execute(it) }
            EaSchemaSql.seedReferenceTablesSql().forEach { st.execute(it) }
        }
    }

    private fun migrateLegacyColumns(st: Statement) {
        val migrations = listOf(
            "ALTER TABLE t_connector ADD COLUMN SourceRole TEXT DEFAULT ''",
            "ALTER TABLE t_connector ADD COLUMN DestRole TEXT DEFAULT ''",
            "ALTER TABLE t_connector ADD COLUMN SourceIsNavigable INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE t_connector ADD COLUMN SourceIsAggregate INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE t_connector ADD COLUMN DestIsAggregate INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE t_connector ADD COLUMN LineColor INTEGER NOT NULL DEFAULT -1",
            "ALTER TABLE t_connector ADD COLUMN SeqNo INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE t_connector ADD COLUMN PtStartX INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE t_connector ADD COLUMN PtStartY INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE t_connector ADD COLUMN PtEndX INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE t_connector ADD COLUMN PtEndY INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE t_connector ADD COLUMN StyleEx TEXT DEFAULT ''",
            "ALTER TABLE t_diagram ADD COLUMN StyleEx TEXT DEFAULT ''",
        )
        migrations.forEach { sql -> runCatching { st.execute(sql) } }
    }

    override fun close() {
        if (!conn.isClosed) {
            runCatching {
                conn.createStatement().use { st ->
                    st.execute("PRAGMA wal_checkpoint(TRUNCATE);")
                }
            }
            runCatching { conn.close() }
        }
    }

    /**
     * Checkpoints SQLite WAL frames directly into the `.ark` file on disk so Ctrl+S / Save .ark
     * guarantees the single `.ark` file is completely up to date and refreshes its modified timestamp.
     */
    fun flushToDisk(): Boolean {
        if (conn.isClosed) return false
        return runCatching {
            if (!conn.autoCommit && transactionDepth == 0) {
                conn.commit()
            }
            conn.createStatement().use { st ->
                st.execute("PRAGMA wal_checkpoint(TRUNCATE);")
            }
            if (databaseFile.exists()) {
                databaseFile.setLastModified(System.currentTimeMillis())
            }
            true
        }.getOrElse {
            runCatching {
                conn.createStatement().use { st ->
                    st.execute("PRAGMA wal_checkpoint(FULL);")
                }
                true
            }.getOrDefault(false)
        }
    }

    fun <T> runInTransaction(block: () -> T): T {
        if (transactionDepth > 0) {
            transactionDepth++
            return try {
                block()
            } finally {
                transactionDepth--
            }
        }
        val prevAutoCommit = conn.autoCommit
        conn.autoCommit = false
        transactionDepth = 1
        return try {
            val result = block()
            conn.commit()
            result
        } catch (t: Throwable) {
            runCatching { conn.rollback() }
            throw t
        } finally {
            transactionDepth = 0
            runCatching { conn.autoCommit = prevAutoCommit }
        }
    }

    fun resetAllModelData() {
        val tables = listOf(
            "t_diagramlinks",
            "t_diagramobjects",
            "t_connector",
            "t_diagram",
            "t_operationparams",
            "t_operation",
            "t_attribute",
            "t_objectproperties",
            "t_xref",
            "t_object",
            "t_package",
        )
        runInTransaction {
            conn.createStatement().use { st ->
                tables.forEach { tbl -> st.execute("DELETE FROM $tbl;") }
            }
        }
    }

    fun <T> queryOne(
        sql: String,
        bind: (PreparedStatement) -> Unit,
        mapper: (ResultSet) -> T,
    ): T? = queryList(sql, bind, mapper).firstOrNull()

    fun <T> queryList(
        sql: String,
        bind: (PreparedStatement) -> Unit,
        mapper: (ResultSet) -> T,
    ): List<T> = conn.prepareStatement(sql).use { ps ->
        bind(ps)
        ps.executeQuery().use { rs ->
            val out = mutableListOf<T>()
            while (rs.next()) out += mapper(rs)
            out
        }
    }

    fun execUpdate(sql: String, bind: (PreparedStatement) -> Unit): Int =
        conn.prepareStatement(sql).use { ps ->
            bind(ps)
            ps.executeUpdate()
        }

    fun insertGeneratingId(sql: String, bind: (PreparedStatement) -> Unit): Int =
        conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { ps ->
            bind(ps)
            ps.executeUpdate()
            readGeneratedId(ps)
        }

    fun readGeneratedId(ps: PreparedStatement): Int =
        ps.generatedKeys.use { rs -> if (rs.next()) rs.getInt(1) else 0 }

    fun newGuid(): String = "{${UUID.randomUUID().toString().uppercase()}}"
}
