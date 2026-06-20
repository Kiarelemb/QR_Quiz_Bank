package qb.qr.kiarelemb.quiz.db;

import qb.qr.kiarelemb.quiz.model.Question;
import qb.qr.kiarelemb.quiz.model.QuestionOption;
import qb.qr.kiarelemb.quiz.model.QuestionStats;
import qb.qr.kiarelemb.quiz.model.QuestionType;
import qb.qr.kiarelemb.quiz.model.SearchField;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 题目数据访问
 * @create 2026-06-20
 **/
public class QuestionRepository {
	public long save(Question question) throws SQLException {
		try (Connection conn = Database.connection()) {
			conn.setAutoCommit(false);
			try {
				long id = insertQuestion(conn, question);
				insertOptions(conn, id, question.options());
				ensureStats(conn, id);
				conn.commit();
				question.setId(id);
				return id;
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	public void saveAll(Collection<Question> questions) throws SQLException {
		try (Connection conn = Database.connection()) {
			conn.setAutoCommit(false);
			try {
				for (Question question : questions) {
					long id = insertQuestion(conn, question);
					insertOptions(conn, id, question.options());
					ensureStats(conn, id);
					question.setId(id);
				}
				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	public List<Question> search(String keyword, SearchField field, boolean exact) throws SQLException {
		String text = keyword == null ? "" : keyword.trim();
		if (text.isEmpty()) {
			return latest(80);
		}
		String op = exact ? " = ? " : " LIKE ? ";
		String value = exact ? text : "%" + text + "%";
		String sql = switch (field) {
			case STEM -> "SELECT DISTINCT q.* FROM questions q WHERE q.stem " + op + " ORDER BY q.id DESC LIMIT 200";
			case OPTIONS -> """
					SELECT DISTINCT q.* FROM questions q
					JOIN options o ON o.question_id = q.id
					WHERE o.content %s ORDER BY q.id DESC LIMIT 200
					""".formatted(op);
			case KNOWLEDGE_POINT -> "SELECT DISTINCT q.* FROM questions q WHERE q.knowledge_point " + op + " ORDER BY q.id DESC LIMIT 200";
			case ALL -> """
					SELECT DISTINCT q.* FROM questions q
					LEFT JOIN options o ON o.question_id = q.id
					WHERE q.stem %1$s OR o.content %1$s OR q.knowledge_point %1$s
					ORDER BY q.id DESC LIMIT 200
					""".formatted(op);
		};
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement(sql)) {
			if (field == SearchField.ALL) {
				ps.setString(1, value);
				ps.setString(2, value);
				ps.setString(3, value);
			} else {
				ps.setString(1, value);
			}
			return fillChildren(conn, mapQuestions(ps.executeQuery()));
		}
	}

	public List<Question> latest(int limit) throws SQLException {
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM questions ORDER BY id DESC LIMIT ?")) {
			ps.setInt(1, limit);
			return fillChildren(conn, mapQuestions(ps.executeQuery()));
		}
	}

	public List<Question> byIds(Collection<Long> ids) throws SQLException {
		if (ids.isEmpty()) return List.of();
		String marks = String.join(",", ids.stream().map(id -> "?").toList());
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM questions WHERE id IN (" + marks + ") ORDER BY id")) {
			int i = 1;
			for (Long id : ids) {
				ps.setLong(i++, id);
			}
			return fillChildren(conn, mapQuestions(ps.executeQuery()));
		}
	}

	public void recordAnswer(long questionId, String selectedOption, String examSessionId, String studentId) throws SQLException {
		try (Connection conn = Database.connection()) {
			conn.setAutoCommit(false);
			try {
				boolean correct = isCorrect(conn, questionId, selectedOption);
				try (PreparedStatement ps = conn.prepareStatement("""
						INSERT INTO user_answers(question_id, selected_option, is_correct, exam_session_id, student_id)
						VALUES (?, ?, ?, ?, ?)
						""")) {
					ps.setLong(1, questionId);
					ps.setString(2, selectedOption);
					ps.setInt(3, correct ? 1 : 0);
					ps.setString(4, examSessionId);
					ps.setString(5, studentId);
					ps.executeUpdate();
				}
				rebuildStats(conn, questionId);
				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	public void recordImportSession(String sourceFile, String importType, int importedCount) throws SQLException {
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement("""
				INSERT INTO import_sessions(source_file, import_type, imported_count) VALUES (?, ?, ?)
				""")) {
			ps.setString(1, sourceFile);
			ps.setString(2, importType);
			ps.setInt(3, importedCount);
			ps.executeUpdate();
		}
	}

	private long insertQuestion(Connection conn, Question question) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement("""
				INSERT INTO questions(source_id, type, stem, answer, analysis, knowledge_point, difficulty, source_name)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?)
				""", Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, question.sourceId());
			ps.setString(2, question.type().name());
			ps.setString(3, question.stem());
			ps.setString(4, question.answer());
			ps.setString(5, question.analysis());
			ps.setString(6, question.knowledgePoint());
			ps.setString(7, question.difficulty());
			ps.setString(8, question.sourceName());
			ps.executeUpdate();
			try (ResultSet rs = ps.getGeneratedKeys()) {
				if (rs.next()) return rs.getLong(1);
			}
		}
		throw new SQLException("题目保存失败，未获取到自增 ID");
	}

	private void insertOptions(Connection conn, long questionId, List<QuestionOption> options) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement("""
				INSERT INTO options(question_id, label, content, is_correct) VALUES (?, ?, ?, ?)
				""")) {
			for (QuestionOption option : options) {
				ps.setLong(1, questionId);
				ps.setString(2, option.label());
				ps.setString(3, option.content());
				ps.setInt(4, option.correct() ? 1 : 0);
				ps.addBatch();
			}
			ps.executeBatch();
		}
	}

	private void ensureStats(Connection conn, long questionId) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement("""
				INSERT OR IGNORE INTO question_stats(question_id, total_count, correct_count, option_distribution)
				VALUES (?, 0, 0, '{}')
				""")) {
			ps.setLong(1, questionId);
			ps.executeUpdate();
		}
	}

	private void rebuildStats(Connection conn, long questionId) throws SQLException {
		QuestionStats stats = new QuestionStats();
		stats.setQuestionId(questionId);
		try (PreparedStatement ps = conn.prepareStatement("""
				SELECT selected_option, COUNT(*) count, SUM(is_correct) correct_count
				FROM user_answers WHERE question_id = ? GROUP BY selected_option
				""")) {
			ps.setLong(1, questionId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					String selected = rs.getString("selected_option");
					int count = rs.getInt("count");
					stats.optionDistribution().put(selected, count);
					stats.setTotalCount(stats.totalCount() + count);
					stats.setCorrectCount(stats.correctCount() + rs.getInt("correct_count"));
				}
			}
		}
		try (PreparedStatement ps = conn.prepareStatement("""
				INSERT INTO question_stats(question_id, total_count, correct_count, option_distribution)
				VALUES (?, ?, ?, ?)
				ON CONFLICT(question_id) DO UPDATE SET
				total_count = excluded.total_count,
				correct_count = excluded.correct_count,
				option_distribution = excluded.option_distribution
				""")) {
			ps.setLong(1, questionId);
			ps.setInt(2, stats.totalCount());
			ps.setInt(3, stats.correctCount());
			ps.setString(4, stats.distributionJson());
			ps.executeUpdate();
		}
	}

	private boolean isCorrect(Connection conn, long questionId, String selectedOption) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement("""
				SELECT COUNT(*) FROM options WHERE question_id = ? AND label = ? AND is_correct = 1
				""")) {
			ps.setLong(1, questionId);
			ps.setString(2, selectedOption);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() && rs.getInt(1) > 0;
			}
		}
	}

	private List<Question> fillChildren(Connection conn, List<Question> questions) throws SQLException {
		for (Question question : questions) {
			try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM options WHERE question_id = ? ORDER BY label")) {
				ps.setLong(1, question.id());
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						QuestionOption option = new QuestionOption();
						option.setId(rs.getLong("id"));
						option.setQuestionId(rs.getLong("question_id"));
						option.setLabel(rs.getString("label"));
						option.setContent(rs.getString("content"));
						option.setCorrect(rs.getInt("is_correct") == 1);
						question.options().add(option);
					}
				}
			}
			try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM question_stats WHERE question_id = ?")) {
				ps.setLong(1, question.id());
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						question.setStats(QuestionStats.fromJson(
								rs.getLong("question_id"),
								rs.getInt("total_count"),
								rs.getInt("correct_count"),
								rs.getString("option_distribution")
						));
					}
				}
			}
		}
		return questions;
	}

	private List<Question> mapQuestions(ResultSet rs) throws SQLException {
		List<Question> questions = new ArrayList<>();
		while (rs.next()) {
			Question question = new Question();
			question.setId(rs.getLong("id"));
			question.setSourceId(rs.getString("source_id"));
			question.setType(QuestionType.valueOf(rs.getString("type")));
			question.setStem(rs.getString("stem"));
			question.setAnswer(rs.getString("answer"));
			question.setAnalysis(rs.getString("analysis"));
			question.setKnowledgePoint(rs.getString("knowledge_point"));
			question.setDifficulty(rs.getString("difficulty"));
			question.setSourceName(rs.getString("source_name"));
			String createdAt = rs.getString("created_at");
			if (createdAt != null && !createdAt.isBlank()) {
				question.setCreatedAt(LocalDateTime.parse(createdAt.replace(' ', 'T')));
			}
			questions.add(question);
		}
		return questions;
	}
}
