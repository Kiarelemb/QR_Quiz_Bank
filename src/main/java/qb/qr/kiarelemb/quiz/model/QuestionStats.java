package qb.qr.kiarelemb.quiz.model;

import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 题目统计
 * @create 2026-06-20
 **/
public class QuestionStats {
	private long questionId;
	private int totalCount;
	private int correctCount;
	private final Map<String, Integer> optionDistribution = new LinkedHashMap<>();

	public long questionId() {
		return questionId;
	}

	public void setQuestionId(long questionId) {
		this.questionId = questionId;
	}

	public int totalCount() {
		return totalCount;
	}

	public void setTotalCount(int totalCount) {
		this.totalCount = totalCount;
	}

	public int correctCount() {
		return correctCount;
	}

	public void setCorrectCount(int correctCount) {
		this.correctCount = correctCount;
	}

	public Map<String, Integer> optionDistribution() {
		return optionDistribution;
	}

	public double correctRate() {
		if (totalCount == 0) return 0;
		return correctCount * 100.0 / totalCount;
	}

	public String distributionJson() {
		return new JSONObject(optionDistribution).toString();
	}

	public static QuestionStats fromJson(long questionId, int totalCount, int correctCount, String json) {
		QuestionStats stats = new QuestionStats();
		stats.setQuestionId(questionId);
		stats.setTotalCount(totalCount);
		stats.setCorrectCount(correctCount);
		if (json != null && !json.isBlank()) {
			JSONObject object = new JSONObject(json);
			for (String key : object.keySet()) {
				stats.optionDistribution.put(key, object.optInt(key));
			}
		}
		return stats;
	}
}
