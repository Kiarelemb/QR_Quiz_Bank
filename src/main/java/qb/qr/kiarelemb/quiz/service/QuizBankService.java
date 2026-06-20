package qb.qr.kiarelemb.quiz.service;

import qb.qr.kiarelemb.quiz.db.Database;
import qb.qr.kiarelemb.quiz.db.QuestionRepository;
import qb.qr.kiarelemb.quiz.exporter.QuestionExporter;
import qb.qr.kiarelemb.quiz.importer.AnswerCsvImporter;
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
	private final QuestionExporter exporter = new QuestionExporter();

	public QuizBankService() {
		Database.init();
	}

	public List<Question> search(String keyword, SearchField field, boolean exact) throws SQLException {
		return repository.search(keyword, field, exact);
	}

	public List<Question> byIds(Collection<Long> ids) throws SQLException {
		return repository.byIds(ids);
	}

	public int importDocx(Path file) throws Exception {
		List<Question> questions = docxImporter.parse(file);
		repository.saveAll(questions);
		repository.recordImportSession(file.toString(), "questions_docx", questions.size());
		return questions.size();
	}

	public int importAnswerCsv(Path file) throws Exception {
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
