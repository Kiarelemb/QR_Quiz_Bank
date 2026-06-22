package qb.qr.kiarelemb.quiz.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: SQLite 数据库入口
 * @create 2026-06-20
 **/
public final class Database {
	public static final Path DB_PATH = Path.of("res", "quiz_bank.db");
	private static final String URL = "jdbc:sqlite:" + DB_PATH;

	private Database() {
	}

	public static Connection connection() throws SQLException {
		Connection conn = DriverManager.getConnection(URL);
		try (Statement statement = conn.createStatement()) {
			statement.executeUpdate("PRAGMA foreign_keys = ON");
		}
		return conn;
	}

	public static void init() {
		try {
			Files.createDirectories(DB_PATH.getParent());
			try (Connection conn = connection(); Statement statement = conn.createStatement()) {
				statement.executeUpdate("PRAGMA foreign_keys = ON");
				resetEmptyIncompatibleSchema(conn);
				statement.executeUpdate("""
						CREATE TABLE IF NOT EXISTS questions (
							id INTEGER PRIMARY KEY AUTOINCREMENT,
							parent_id INTEGER,
							external_id TEXT,
							display_order INTEGER NOT NULL DEFAULT 0,
							scope TEXT,
							type TEXT NOT NULL,
							stem TEXT NOT NULL,
							answer TEXT,
							analysis TEXT,
							knowledge_point TEXT,
							difficulty TEXT,
							created_at TEXT DEFAULT CURRENT_TIMESTAMP,
							FOREIGN KEY(parent_id) REFERENCES questions(id) ON DELETE CASCADE
						)
						""");
				statement.executeUpdate("""
						CREATE TABLE IF NOT EXISTS options (
							id INTEGER PRIMARY KEY AUTOINCREMENT,
							question_id INTEGER NOT NULL,
							label TEXT NOT NULL,
							content TEXT NOT NULL,
							is_correct INTEGER NOT NULL DEFAULT 0,
							FOREIGN KEY(question_id) REFERENCES questions(id) ON DELETE CASCADE
						)
						""");
				statement.executeUpdate("""
						CREATE TABLE IF NOT EXISTS user_answers (
							id INTEGER PRIMARY KEY AUTOINCREMENT,
							question_id INTEGER NOT NULL,
							answer_value TEXT NOT NULL,
							answer_kind TEXT NOT NULL DEFAULT 'RAW',
							selected_option TEXT NOT NULL,
							is_correct INTEGER NOT NULL DEFAULT 0,
							exam_session_id TEXT NOT NULL,
							answered_at TEXT DEFAULT CURRENT_TIMESTAMP,
							FOREIGN KEY(question_id) REFERENCES questions(id) ON DELETE CASCADE
						)
						""");
				statement.executeUpdate("""
						CREATE TABLE IF NOT EXISTS question_stats (
							question_id INTEGER PRIMARY KEY,
							total_count INTEGER NOT NULL DEFAULT 0,
							correct_count INTEGER NOT NULL DEFAULT 0,
							option_distribution TEXT NOT NULL DEFAULT '{}',
							FOREIGN KEY(question_id) REFERENCES questions(id) ON DELETE CASCADE
						)
						""");
				statement.executeUpdate("""
						CREATE TABLE IF NOT EXISTS import_sessions (
							id INTEGER PRIMARY KEY AUTOINCREMENT,
							source_file TEXT NOT NULL,
							import_type TEXT NOT NULL,
							imported_count INTEGER NOT NULL DEFAULT 0,
							created_at TEXT DEFAULT CURRENT_TIMESTAMP
						)
						""");
				ensureColumn(conn, "questions", "scope", "TEXT");
				ensureColumn(conn, "questions", "parent_id", "INTEGER");
				ensureColumn(conn, "questions", "external_id", "TEXT");
				ensureColumn(conn, "questions", "display_order", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "questions", "type", "TEXT NOT NULL DEFAULT 'OTHER'");
				ensureColumn(conn, "questions", "stem", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "questions", "answer", "TEXT");
				ensureColumn(conn, "questions", "analysis", "TEXT");
				ensureColumn(conn, "questions", "knowledge_point", "TEXT");
				ensureColumn(conn, "questions", "difficulty", "TEXT");
				ensureColumn(conn, "questions", "created_at", "TEXT");
				ensureColumn(conn, "options", "question_id", "INTEGER");
				ensureColumn(conn, "options", "label", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "options", "content", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "options", "is_correct", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "user_answers", "question_id", "INTEGER");
				ensureColumn(conn, "user_answers", "answer_value", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "user_answers", "answer_kind", "TEXT NOT NULL DEFAULT 'RAW'");
				ensureColumn(conn, "user_answers", "selected_option", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "user_answers", "is_correct", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "user_answers", "exam_session_id", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "user_answers", "answered_at", "TEXT");
				ensureColumn(conn, "question_stats", "question_id", "INTEGER");
				ensureColumn(conn, "question_stats", "total_count", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "question_stats", "correct_count", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "question_stats", "option_distribution", "TEXT NOT NULL DEFAULT '{}'");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_questions_type ON questions(type)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_questions_parent ON questions(parent_id)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_questions_external ON questions(external_id)");
				statement.executeUpdate("CREATE UNIQUE INDEX IF NOT EXISTS idx_questions_external_unique ON questions(external_id) WHERE external_id IS NOT NULL AND external_id <> ''");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_questions_difficulty ON questions(difficulty)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_questions_scope ON questions(scope)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_user_answers_question ON user_answers(question_id)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_user_answers_value ON user_answers(answer_value)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_user_answers_session ON user_answers(exam_session_id)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_options_question ON options(question_id)");
			}
		} catch (Exception e) {
			throw new IllegalStateException("初始化题库数据库失败：" + e.getMessage(), e);
		}
	}

	private static void resetEmptyIncompatibleSchema(Connection conn) throws SQLException {
		if (!tableExists(conn, "questions") || compatibleSchema(conn)) {
			return;
		}
		if (tableCount(conn, "questions") > 0 || tableCount(conn, "options") > 0 || tableCount(conn, "user_answers") > 0 || tableCount(conn, "question_stats") > 0) {
			throw new SQLException("当前数据库结构过旧且已有数据，无法自动重建。请先备份后手动迁移。");
		}
		try (Statement statement = conn.createStatement()) {
			statement.executeUpdate("DROP TABLE IF EXISTS question_stats");
			statement.executeUpdate("DROP TABLE IF EXISTS user_answers");
			statement.executeUpdate("DROP TABLE IF EXISTS options");
			statement.executeUpdate("DROP TABLE IF EXISTS questions");
		}
	}

	private static boolean compatibleSchema(Connection conn) throws SQLException {
		String sql = null;
		try (Statement statement = conn.createStatement(); ResultSet rs = statement.executeQuery("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'questions'")) {
			if (rs.next()) {
				sql = rs.getString("sql");
			}
		}
		if (sql == null || !sql.contains("parent_id") || !sql.contains("display_order") || !sql.contains("FOREIGN KEY(parent_id)")) {
			return false;
		}
		return hasColumn(conn, "questions", "parent_id")
				&& hasColumn(conn, "questions", "display_order")
				&& hasColumn(conn, "questions", "scope")
				&& hasColumn(conn, "user_answers", "answer_value")
				&& hasColumn(conn, "user_answers", "answer_kind");
	}

	private static boolean tableExists(Connection conn, String table) throws SQLException {
		try (PreparedStatementHolder holder = new PreparedStatementHolder(conn, "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = ?")) {
			holder.statement.setString(1, table);
			try (ResultSet rs = holder.statement.executeQuery()) {
				return rs.next() && rs.getInt(1) > 0;
			}
		}
	}

	private static int tableCount(Connection conn, String table) throws SQLException {
		if (!tableExists(conn, table)) {
			return 0;
		}
		try (Statement statement = conn.createStatement(); ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM " + table)) {
			return rs.next() ? rs.getInt(1) : 0;
		}
	}

	private static boolean hasColumn(Connection conn, String table, String column) throws SQLException {
		try (Statement statement = conn.createStatement(); ResultSet rs = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
			while (rs.next()) {
				if (column.equalsIgnoreCase(rs.getString("name"))) {
					return true;
				}
			}
		}
		return false;
	}

	private static void ensureColumn(Connection conn, String table, String column, String definition) throws SQLException {
		try (Statement statement = conn.createStatement(); ResultSet rs = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
			while (rs.next()) {
				if (column.equalsIgnoreCase(rs.getString("name"))) {
					return;
				}
			}
		}
		try (Statement statement = conn.createStatement()) {
			statement.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
		}
	}

	private static class PreparedStatementHolder implements AutoCloseable {
		private final java.sql.PreparedStatement statement;

		private PreparedStatementHolder(Connection conn, String sql) throws SQLException {
			this.statement = conn.prepareStatement(sql);
		}

		@Override
		public void close() throws SQLException {
			statement.close();
		}
	}
}
