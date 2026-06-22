package qb.qr.kiarelemb.quiz.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 题目
 * @create 2026-06-20
 **/
public class Question {
	private long id;
	private Long parentId;
	private String externalId;
	private int displayOrder;
	private String scope;
	private QuestionType type = QuestionType.OTHER;
	private String stem;
	private String answer;
	private String analysis;
	private String knowledgePoint;
	private String difficulty;
	private LocalDateTime createdAt;
	private final List<QuestionOption> options = new ArrayList<>();
	private final List<Question> children = new ArrayList<>();
	private QuestionStats stats = new QuestionStats();

	public long id() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
		this.stats.setQuestionId(id);
	}

	public Long parentId() {
		return parentId;
	}

	public void setParentId(Long parentId) {
		this.parentId = parentId;
	}

	public String externalId() {
		return externalId;
	}

	public void setExternalId(String externalId) {
		this.externalId = externalId;
	}

	public int displayOrder() {
		return displayOrder;
	}

	public void setDisplayOrder(int displayOrder) {
		this.displayOrder = displayOrder;
	}

	public String scope() {
		return scope;
	}

	public void setScope(String scope) {
		this.scope = scope;
	}

	public QuestionType type() {
		return type;
	}

	public void setType(QuestionType type) {
		this.type = type == null ? QuestionType.OTHER : type;
	}

	public String stem() {
		return stem;
	}

	public void setStem(String stem) {
		this.stem = stem;
	}

	public String answer() {
		return answer;
	}

	public void setAnswer(String answer) {
		this.answer = answer;
	}

	public String analysis() {
		return analysis;
	}

	public void setAnalysis(String analysis) {
		this.analysis = analysis;
	}

	public String knowledgePoint() {
		return knowledgePoint;
	}

	public void setKnowledgePoint(String knowledgePoint) {
		this.knowledgePoint = knowledgePoint;
	}

	public String difficulty() {
		return difficulty;
	}

	public void setDifficulty(String difficulty) {
		this.difficulty = difficulty;
	}

	public LocalDateTime createdAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public List<QuestionOption> options() {
		return options;
	}

	public List<Question> children() {
		return children;
	}

	public QuestionStats stats() {
		return stats;
	}

	public void setStats(QuestionStats stats) {
		this.stats = stats == null ? new QuestionStats() : stats;
		this.stats.setQuestionId(id);
	}
}
