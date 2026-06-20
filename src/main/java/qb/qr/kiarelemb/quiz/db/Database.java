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
		return DriverManager.getConnection(URL);
	}

	public static void init() {
		try {
			Files.createDirectories(DB_PATH.getParent());
			try (Connection conn = connection(); Statement statement = conn.createStatement()) {
				statement.executeUpdate("PRAGMA foreign_keys = ON");
				statement.executeUpdate("""
						CREATE TABLE IF NOT EXISTS questions (
							id INTEGER PRIMARY KEY AUTOINCREMENT,
							source_id TEXT,
							type TEXT NOT NULL,
							stem TEXT NOT NULL,
							answer TEXT,
							analysis TEXT,
							knowledge_point TEXT,
							difficulty TEXT,
							source_name TEXT,
							created_at TEXT DEFAULT CURRENT_TIMESTAMP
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
							selected_option TEXT NOT NULL,
							is_correct INTEGER NOT NULL DEFAULT 0,
							exam_session_id TEXT NOT NULL,
							student_id TEXT,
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
				ensureColumn(conn, "questions", "source_id", "TEXT");
				ensureColumn(conn, "questions", "type", "TEXT NOT NULL DEFAULT 'OTHER'");
				ensureColumn(conn, "questions", "stem", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "questions", "answer", "TEXT");
				ensureColumn(conn, "questions", "analysis", "TEXT");
				ensureColumn(conn, "questions", "knowledge_point", "TEXT");
				ensureColumn(conn, "questions", "difficulty", "TEXT");
				ensureColumn(conn, "questions", "source_name", "TEXT");
				ensureColumn(conn, "questions", "created_at", "TEXT");
				ensureColumn(conn, "options", "question_id", "INTEGER");
				ensureColumn(conn, "options", "label", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "options", "content", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "options", "is_correct", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "user_answers", "question_id", "INTEGER");
				ensureColumn(conn, "user_answers", "selected_option", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "user_answers", "is_correct", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "user_answers", "exam_session_id", "TEXT NOT NULL DEFAULT ''");
				ensureColumn(conn, "user_answers", "student_id", "TEXT");
				ensureColumn(conn, "user_answers", "answered_at", "TEXT");
				ensureColumn(conn, "question_stats", "question_id", "INTEGER");
				ensureColumn(conn, "question_stats", "total_count", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "question_stats", "correct_count", "INTEGER NOT NULL DEFAULT 0");
				ensureColumn(conn, "question_stats", "option_distribution", "TEXT NOT NULL DEFAULT '{}'");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_questions_type ON questions(type)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_questions_difficulty ON questions(difficulty)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_questions_source_id ON questions(source_id)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_user_answers_question ON user_answers(question_id)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_user_answers_session ON user_answers(exam_session_id)");
				statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_options_question ON options(question_id)");
			}
		} catch (Exception e) {
			throw new IllegalStateException("初始化题库数据库失败：" + e.getMessage(), e);
		}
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
}
