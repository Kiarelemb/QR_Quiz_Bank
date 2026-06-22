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
import java.util.Map;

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
				saveChildren(conn, id, question.children());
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
					saveChildren(conn, id, question.children());
					question.setId(id);
				}
				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	public void update(Question question) throws SQLException {
		try (Connection conn = Database.connection()) {
			conn.setAutoCommit(false);
			try {
					try (PreparedStatement ps = conn.prepareStatement("""
							UPDATE questions SET
							parent_id = ?, external_id = ?, display_order = ?, scope = ?, type = ?, stem = ?, answer = ?, analysis = ?,
							knowledge_point = ?, difficulty = ?
							WHERE id = ?
							""")) {
					if (question.parentId() == null) {
						ps.setObject(1, null);
					} else {
						ps.setLong(1, question.parentId());
					}
					ps.setString(2, question.externalId());
					ps.setInt(3, question.displayOrder());
					ps.setString(4, question.scope());
					ps.setString(5, question.type().name());
					ps.setString(6, question.stem());
					ps.setString(7, question.answer());
					ps.setString(8, question.analysis());
					ps.setString(9, question.knowledgePoint());
					ps.setString(10, question.difficulty());
					ps.setLong(11, question.id());
					ps.executeUpdate();
				}
				try (PreparedStatement ps = conn.prepareStatement("DELETE FROM options WHERE question_id = ?")) {
					ps.setLong(1, question.id());
					ps.executeUpdate();
				}
				insertOptions(conn, question.id(), question.options());
				ensureStats(conn, question.id());
				try (PreparedStatement ps = conn.prepareStatement("DELETE FROM questions WHERE parent_id = ?")) {
					ps.setLong(1, question.id());
					ps.executeUpdate();
				}
				saveChildren(conn, question.id(), question.children());
				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	public void delete(long questionId) throws SQLException {
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement("DELETE FROM questions WHERE id = ?")) {
			ps.setLong(1, questionId);
			ps.executeUpdate();
		}
	}

	public List<Question> search(String keyword, SearchField field, boolean exact) throws SQLException {
		String text = keyword == null ? "" : keyword.trim();
		if (text.isEmpty()) {
			return latest(10);
		}
		String op = exact ? " = ? " : " LIKE ? ";
		String value = exact ? text : "%" + text + "%";
		String sql = switch (field) {
			case STEM -> "SELECT DISTINCT q.* FROM questions q WHERE q.parent_id IS NULL AND q.stem " + op + " ORDER BY q.id DESC LIMIT 200";
			case OPTIONS -> """
					SELECT DISTINCT q.* FROM questions q
					LEFT JOIN questions child ON child.parent_id = q.id
					JOIN options o ON o.question_id = q.id OR o.question_id = child.id
					WHERE q.parent_id IS NULL AND o.content %s ORDER BY q.id DESC LIMIT 200
					""".formatted(op);
			case KNOWLEDGE_POINT -> "SELECT DISTINCT q.* FROM questions q WHERE q.parent_id IS NULL AND q.knowledge_point " + op + " ORDER BY q.id DESC LIMIT 200";
			case ALL -> """
					SELECT DISTINCT q.* FROM questions q
					LEFT JOIN options o ON o.question_id = q.id
					LEFT JOIN questions child ON child.parent_id = q.id
					LEFT JOIN options child_o ON child_o.question_id = child.id
					WHERE q.parent_id IS NULL AND (q.stem %1$s OR o.content %1$s OR q.knowledge_point %1$s OR child.stem %1$s OR child_o.content %1$s)
					ORDER BY q.id DESC LIMIT 200
					""".formatted(op);
		};
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement(sql)) {
			if (field == SearchField.ALL) {
				ps.setString(1, value);
				ps.setString(2, value);
				ps.setString(3, value);
				ps.setString(4, value);
				ps.setString(5, value);
			} else {
				ps.setString(1, value);
			}
			return fillChildren(conn, mapQuestions(ps.executeQuery()));
		}
	}

	public List<Question> latest(int limit) throws SQLException {
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement("SELECT * FROM questions WHERE parent_id IS NULL ORDER BY id DESC LIMIT ?")) {
			ps.setInt(1, limit);
			return fillChildren(conn, mapQuestions(ps.executeQuery()));
		}
	}

	public int countTopLevel() throws SQLException {
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM questions WHERE parent_id IS NULL")) {
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getInt(1) : 0;
			}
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

	public void recordAnswer(long questionId, String selectedOption, String examSessionId) throws SQLException {
		try (Connection conn = Database.connection()) {
			conn.setAutoCommit(false);
			try {
				String answerValue = selectedOption == null ? "" : selectedOption.trim();
				boolean correct = isCorrect(conn, questionId, answerValue);
				try (PreparedStatement ps = conn.prepareStatement("""
						INSERT INTO user_answers(question_id, answer_value, answer_kind, selected_option, is_correct, exam_session_id)
						VALUES (?, ?, ?, ?, ?, ?)
						""")) {
					ps.setLong(1, questionId);
					ps.setString(2, answerValue);
					ps.setString(3, answerKind(conn, questionId, answerValue));
					ps.setString(4, answerValue);
					ps.setInt(5, correct ? 1 : 0);
					ps.setString(6, examSessionId);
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

	public Long findIdByExternalId(String externalId) throws SQLException {
		if (externalId == null || externalId.isBlank()) {
			return null;
		}
		try (Connection conn = Database.connection(); PreparedStatement ps = conn.prepareStatement("SELECT id FROM questions WHERE external_id = ?")) {
			ps.setString(1, externalId.trim());
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					return rs.getLong("id");
				}
			}
		}
		return null;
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
				INSERT INTO questions(parent_id, external_id, display_order, scope, type, stem, answer, analysis, knowledge_point, difficulty)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				""", Statement.RETURN_GENERATED_KEYS)) {
			if (question.parentId() == null) {
				ps.setObject(1, null);
			} else {
				ps.setLong(1, question.parentId());
			}
			ps.setString(2, question.externalId());
			ps.setInt(3, question.displayOrder());
			ps.setString(4, question.scope());
			ps.setString(5, question.type().name());
			ps.setString(6, question.stem());
			ps.setString(7, question.answer());
			ps.setString(8, question.analysis());
			ps.setString(9, question.knowledgePoint());
			ps.setString(10, question.difficulty());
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

	private void saveChildren(Connection conn, long parentId, List<Question> children) throws SQLException {
		int order = 1;
		for (Question child : children) {
			child.setParentId(parentId);
			if (child.displayOrder() <= 0) {
				child.setDisplayOrder(order);
			}
			long childId = insertQuestion(conn, child);
			insertOptions(conn, childId, child.options());
			ensureStats(conn, childId);
			child.setId(childId);
			order++;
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
				SELECT answer_value, COUNT(*) count, SUM(is_correct) correct_count
				FROM user_answers WHERE question_id = ? GROUP BY answer_value
				""")) {
			ps.setLong(1, questionId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					String selected = rs.getString("answer_value");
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
				if (rs.next() && rs.getInt(1) > 0) {
					return true;
				}
			}
		}
		try (PreparedStatement ps = conn.prepareStatement("SELECT answer FROM questions WHERE id = ?")) {
			ps.setLong(1, questionId);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					String answer = rs.getString("answer");
					return normalizeAnswer(answer).equals(normalizeAnswer(selectedOption));
				}
			}
		}
		return false;
	}

	private String answerKind(Connection conn, long questionId, String answerValue) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM options WHERE question_id = ? AND label = ?")) {
			ps.setLong(1, questionId);
			ps.setString(2, answerValue);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next() && rs.getInt(1) > 0) {
					return "OPTION";
				}
			}
		}
		return "TEXT";
	}

	private String normalizeAnswer(String answer) {
		return answer == null ? "" : answer.trim().replaceAll("\\s+", "").toUpperCase();
	}

	private List<Question> fillChildren(Connection conn, List<Question> questions) throws SQLException {
		for (Question question : questions) {
			fillQuestionDetails(conn, question);
			try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM questions WHERE parent_id = ? ORDER BY display_order, id")) {
				ps.setLong(1, question.id());
				try (ResultSet rs = ps.executeQuery()) {
					List<Question> children = mapQuestions(rs);
					for (Question child : children) {
						fillQuestionDetails(conn, child);
						question.children().add(child);
					}
				}
			}
			if (!question.children().isEmpty() && question.stats().totalCount() == 0) {
				question.setStats(aggregateChildStats(question));
			}
		}
		return questions;
	}

	private QuestionStats aggregateChildStats(Question question) {
		QuestionStats stats = new QuestionStats();
		stats.setQuestionId(question.id());
		for (Question child : question.children()) {
			QuestionStats childStats = child.stats();
			stats.setTotalCount(stats.totalCount() + childStats.totalCount());
			stats.setCorrectCount(stats.correctCount() + childStats.correctCount());
			for (Map.Entry<String, Integer> entry : childStats.optionDistribution().entrySet()) {
				String key = child.displayOrder() + ":" + entry.getKey();
				stats.optionDistribution().put(key, entry.getValue());
			}
		}
		return stats;
	}

	private void fillQuestionDetails(Connection conn, Question question) throws SQLException {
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

	private List<Question> mapQuestions(ResultSet rs) throws SQLException {
		List<Question> questions = new ArrayList<>();
		while (rs.next()) {
			Question question = new Question();
			question.setId(rs.getLong("id"));
			long parentId = rs.getLong("parent_id");
			if (!rs.wasNull()) {
				question.setParentId(parentId);
			}
			question.setExternalId(rs.getString("external_id"));
			question.setDisplayOrder(rs.getInt("display_order"));
			question.setScope(rs.getString("scope"));
			question.setType(QuestionType.fromTitle(rs.getString("type")));
			question.setStem(rs.getString("stem"));
			question.setAnswer(rs.getString("answer"));
			question.setAnalysis(rs.getString("analysis"));
			question.setKnowledgePoint(rs.getString("knowledge_point"));
			question.setDifficulty(rs.getString("difficulty"));
			String createdAt = rs.getString("created_at");
			if (createdAt != null && !createdAt.isBlank()) {
				question.setCreatedAt(LocalDateTime.parse(createdAt.replace(' ', 'T')));
			}
			questions.add(question);
		}
		return questions;
	}
}
