package qb.qr.kiarelemb.quiz.service;

import qb.qr.kiarelemb.quiz.db.Database;
import qb.qr.kiarelemb.quiz.db.QuestionRepository;
import qb.qr.kiarelemb.quiz.exporter.QuestionExporter;
import qb.qr.kiarelemb.quiz.importer.AnswerCsvImporter;
import qb.qr.kiarelemb.quiz.importer.AnswerExcelImporter;
import qb.qr.kiarelemb.quiz.importer.DocxQuestionImporter;
import qb.qr.kiarelemb.quiz.model.Question;
import qb.qr.kiarelemb.quiz.model.SearchField;

import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 题库业务服务
 * @create 2026-06-20
 **/
public class QuizBankService {
	private final QuestionRepository repository = new QuestionRepository();
	private final DocxQuestionImporter docxImporter = new DocxQuestionImporter();
	private final AnswerCsvImporter answerCsvImporter = new AnswerCsvImporter(repository);
	private final AnswerExcelImporter answerExcelImporter = new AnswerExcelImporter(repository);
	private final QuestionExporter exporter = new QuestionExporter();

	public QuizBankService() {
		Database.init();
	}

	public List<Question> search(String keyword, SearchField field, boolean exact) throws SQLException {
		return repository.search(keyword, field, exact);
	}

	public int countQuestions() throws SQLException {
		return repository.countTopLevel();
	}

	public List<Question> byIds(Collection<Long> ids) throws SQLException {
		return repository.byIds(ids);
	}

	public long saveQuestion(Question question) throws SQLException {
		if (question.id() > 0) {
			repository.update(question);
			return question.id();
		}
		return repository.save(question);
	}

	public void deleteQuestion(long questionId) throws SQLException {
		repository.delete(questionId);
	}

	public List<Question> parseDocx(Path file) throws Exception {
		return docxImporter.parse(file);
	}

	public int saveQuestions(Collection<Question> questions, String sourceFile, String importType) throws SQLException {
		int count = 0;
		for (Question question : questions) {
			saveQuestion(question);
			count++;
		}
		repository.recordImportSession(sourceFile, importType, count);
		return count;
	}

	public int importDocx(Path file) throws Exception {
		List<Question> questions = docxImporter.parse(file);
		return saveQuestions(questions, file.toString(), "questions_docx");
	}

	public int importAnswerCsv(Path file) throws Exception {
		return answerCsvImporter.importFile(file);
	}

	public int importAnswerFile(Path file) throws Exception {
		String name = file.getFileName().toString().toLowerCase();
		if (name.endsWith(".xlsx") || name.endsWith(".xls")) {
			return answerExcelImporter.importFile(file);
		}
		return answerCsvImporter.importFile(file);
	}

	public void exportCsv(List<Question> questions, Path file) throws Exception {
		exporter.exportCsv(questions, file);
	}

	public void exportDocx(List<Question> questions, Path file) throws Exception {
		exporter.exportDocx(questions, file);
	}

	public void backupDatabase(Path file) throws Exception {
		Files.createDirectories(file.toAbsolutePath().getParent());
		Files.copy(Database.DB_PATH, file, StandardCopyOption.REPLACE_EXISTING);
	}
}
