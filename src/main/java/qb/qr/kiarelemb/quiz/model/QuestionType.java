package qb.qr.kiarelemb.quiz.model;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 题型
 * @create 2026-06-20
 **/
public enum QuestionType {
	CHOICE("选择题"),
	SENTENCE_BLANK("单句填空题"),
	READING("阅读题"),
	PASSAGE_BLANK("语篇填空题"),
	CLOZE("完型填空题"),
	OTHER("其他");

	private final String title;

	QuestionType(String title) {
		this.title = title;
	}

	public String title() {
		return title;
	}

	public static QuestionType fromTitle(String title) {
		if (title == null || title.isBlank()) {
			return OTHER;
		}
		for (QuestionType type : values()) {
			if (type.name().equalsIgnoreCase(title.trim()) || type.title.equals(title.trim())) {
				return type;
			}
		}
		if (title.contains("阅读")) return READING;
		if (title.contains("完型") || title.contains("完形")) return CLOZE;
		if (title.contains("语篇")) return PASSAGE_BLANK;
		if (title.contains("填空")) return SENTENCE_BLANK;
		if (title.contains("选择")) return CHOICE;
		return OTHER;
	}
}
