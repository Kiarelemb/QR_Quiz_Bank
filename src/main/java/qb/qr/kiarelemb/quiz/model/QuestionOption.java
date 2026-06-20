package qb.qr.kiarelemb.quiz.model;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 题目选项
 * @create 2026-06-20
 **/
public class QuestionOption {
	private long id;
	private long questionId;
	private String label;
	private String content;
	private boolean correct;

	public QuestionOption() {
	}

	public QuestionOption(String label, String content, boolean correct) {
		this.label = label;
		this.content = content;
		this.correct = correct;
	}

	public long id() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public long questionId() {
		return questionId;
	}

	public void setQuestionId(long questionId) {
		this.questionId = questionId;
	}

	public String label() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public String content() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public boolean correct() {
		return correct;
	}

	public void setCorrect(boolean correct) {
		this.correct = correct;
	}
}
