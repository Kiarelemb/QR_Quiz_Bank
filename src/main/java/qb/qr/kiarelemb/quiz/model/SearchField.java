package qb.qr.kiarelemb.quiz.model;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 搜索维度
 * @create 2026-06-20
 **/
public enum SearchField {
	ALL("全部"),
	STEM("题干"),
	OPTIONS("选项"),
	KNOWLEDGE_POINT("考点");

	private final String title;

	SearchField(String title) {
		this.title = title;
	}

	public String title() {
		return title;
	}

	@Override
	public String toString() {
		return title;
	}
}
