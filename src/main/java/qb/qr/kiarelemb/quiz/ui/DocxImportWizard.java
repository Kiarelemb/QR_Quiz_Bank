package qb.qr.kiarelemb.quiz.ui;

import method.qr.kiarelemb.utils.QRLoggerUtils;
import qb.qr.kiarelemb.quiz.model.Question;
import qb.qr.kiarelemb.quiz.model.QuestionOption;
import qb.qr.kiarelemb.quiz.service.QuizBankService;
import swing.qr.kiarelemb.basic.QRButton;
import swing.qr.kiarelemb.basic.QRLabel;
import swing.qr.kiarelemb.basic.QRList;
import swing.qr.kiarelemb.basic.QRPanel;
import swing.qr.kiarelemb.basic.QRSplitPane;
import swing.qr.kiarelemb.basic.QRTextPane;
import swing.qr.kiarelemb.window.basic.QRDialog;
import swing.qr.kiarelemb.window.enhance.QROpinionDialog;

import javax.swing.BorderFactory;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author Kiarelemb QR
 * @program QR_Quiz_Bank
 * @description Word 试卷导入引导
 * @create 2026-06-20
 */
public class DocxImportWizard extends QRDialog {
	private static final Logger logger = QRLoggerUtils.getLogger(DocxImportWizard.class);

	private final QuizBankService service = new QuizBankService();
	private final Path file;
	private final Runnable afterImported;
	private final List<Question> questions = new ArrayList<>();

	private final QRList<String> questionList = new QRList<>();
	private final QRTextPane previewPane = new QRTextPane();
	private final QRLabel statusLabel = new QRLabel("正在读取试卷...");
	private QRButton importButton;
	private QRButton editButton;
	private QRButton removeButton;

	public DocxImportWizard(Window parent, Path file, Runnable afterImported) {
		super(parent, true);
		this.file = file;
		this.afterImported = afterImported;
		setTitle("导入试卷");
		setSize(880, 620);
		setResizable(true);
		mainPanel.setLayout(new BorderLayout(10, 10));
		mainPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
		init();
		setLocationRelativeTo(parent);
		loadQuestions();
	}

	private void init() {
		previewPane.setEditable(false);
		previewPane.setLineWrap(true);
		questionList.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
		questionList.addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting()) {
				showSelectedQuestion();
			}
		});

		QRSplitPane splitPane = new QRSplitPane(QRSplitPane.HORIZONTAL_SPLIT);
		splitPane.setLeftComponent(buildListPanel());
		splitPane.setRightComponent(previewPane.addScrollPane());
		splitPane.setResizeWeight(0.34);
		splitPane.setBorder(null);

		mainPanel.add(new QRLabel("请检查解析结果。这里整理出的每一项都会按“新增题目”的格式保存。"), BorderLayout.NORTH);
		mainPanel.add(splitPane, BorderLayout.CENTER);
		mainPanel.add(buildBottomPanel(), BorderLayout.SOUTH);
		setButtonsEnabled(false);
	}

	private QRPanel buildListPanel() {
		QRPanel panel = new QRPanel(false, new BorderLayout(8, 8));
		panel.setPreferredSize(new Dimension(300, 500));
		QRPanel tools = new QRPanel(false, new GridLayout(0, 1, 6, 6));
		editButton = new QRButton("编辑选中题目");
		removeButton = new QRButton("移除选中题目");
		editButton.addClickAction(_ -> editSelectedQuestion());
		removeButton.addClickAction(_ -> removeSelectedQuestion());
		tools.add(editButton);
		tools.add(removeButton);

		panel.add(questionList.addScrollPane(), BorderLayout.CENTER);
		panel.add(tools, BorderLayout.SOUTH);
		return panel;
	}

	private QRPanel buildBottomPanel() {
		QRPanel panel = new QRPanel(false, new BorderLayout(8, 8));
		QRPanel buttons = new QRPanel(false, new FlowLayout(FlowLayout.RIGHT, 8, 0));
		importButton = new QRButton("确认导入");
		QRButton cancelButton = new QRButton("取消");
		importButton.addClickAction(_ -> importQuestions());
		cancelButton.addClickAction(_ -> dispose());
		buttons.add(importButton);
		buttons.add(cancelButton);
		panel.add(statusLabel, BorderLayout.CENTER);
		panel.add(buttons, BorderLayout.EAST);
		return panel;
	}

	private void loadQuestions() {
		new SwingWorker<List<Question>, Void>() {
			@Override
			protected List<Question> doInBackground() throws Exception {
				return service.parseDocx(file);
			}

			@Override
			protected void done() {
				try {
					questions.clear();
					questions.addAll(get());
					refreshQuestionList();
					setButtonsEnabled(!questions.isEmpty());
					statusLabel.setText("已整理出 " + questions.size() + " 道题");
					if (!questions.isEmpty()) {
						questionList.setSelectedIndex(0);
					}
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					loadFailed(e);
				} catch (ExecutionException e) {
					loadFailed(e.getCause() == null ? e : e.getCause());
				}
			}
		}.execute();
	}

	private void refreshQuestionList() {
		questionList.clear();
		for (int i = 0; i < questions.size(); i++) {
			Question question = questions.get(i);
			questionList.addItem((i + 1) + ". " + label(question));
		}
	}

	private void showSelectedQuestion() {
		int index = questionList.getSelectedIndex();
		if (index < 0 || index >= questions.size()) {
			previewPane.setText("");
			return;
		}
		previewPane.setText(formatQuestion(questions.get(index)));
		previewPane.setCaretPosition(0);
	}

	private void editSelectedQuestion() {
		int index = questionList.getSelectedIndex();
		if (index < 0 || index >= questions.size()) {
			QROpinionDialog.messageTellShow(this, "请先选中一道题。");
			return;
		}
		Question question = questions.get(index);
		new QuestionEditPanel(this, question, edited -> {
			questions.set(index, edited);
			refreshQuestionList();
			questionList.setSelectedIndex(index);
			showSelectedQuestion();
		}).setVisible(true);
	}

	private void removeSelectedQuestion() {
		int index = questionList.getSelectedIndex();
		if (index < 0 || index >= questions.size()) {
			return;
		}
		questions.remove(index);
		refreshQuestionList();
		if (!questions.isEmpty()) {
			questionList.setSelectedIndex(Math.min(index, questions.size() - 1));
		} else {
			previewPane.setText("");
		}
		setButtonsEnabled(!questions.isEmpty());
		statusLabel.setText("待导入 " + questions.size() + " 道题");
	}

	private void importQuestions() {
		if (questions.isEmpty()) {
			QROpinionDialog.messageTellShow(this, "没有可导入的题目。");
			return;
		}
		setButtonsEnabled(false);
		statusLabel.setText("正在导入...");
		new SwingWorker<Integer, Void>() {
			@Override
			protected Integer doInBackground() throws Exception {
				return service.saveQuestions(questions, file.toString(), "questions_docx_wizard");
			}

			@Override
			protected void done() {
				try {
					int count = get();
					statusLabel.setText("已导入 " + count + " 道题");
					if (afterImported != null) {
						afterImported.run();
					}
					dispose();
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					importFailed(e);
				} catch (ExecutionException e) {
					importFailed(e.getCause() == null ? e : e.getCause());
				}
			}
		}.execute();
	}

	private void loadFailed(Throwable e) {
		logger.log(Level.WARNING, "读取试卷失败：" + file, e);
		statusLabel.setText("读取失败：" + e.getMessage());
		QROpinionDialog.messageErrShow(this, "读取失败：\n" + e.getMessage());
	}

	private void importFailed(Throwable e) {
		logger.log(Level.WARNING, "导入试卷失败：" + file, e);
		statusLabel.setText("导入失败：" + e.getMessage());
		setButtonsEnabled(!questions.isEmpty());
		QROpinionDialog.messageErrShow(this, "导入失败：\n" + e.getMessage());
	}

	private void setButtonsEnabled(boolean enabled) {
		if (importButton != null) {
			importButton.setEnabled(enabled);
		}
		if (editButton != null) {
			editButton.setEnabled(enabled);
		}
		if (removeButton != null) {
			removeButton.setEnabled(enabled);
		}
	}

	private String label(Question question) {
		String scope = question.scope() == null || question.scope().isBlank() ? "" : question.scope() + " ";
		String stem = question.stem() == null ? "" : question.stem().replace('\n', ' ');
		return scope + (stem.length() > 26 ? stem.substring(0, 26) + "..." : stem);
	}

	private String formatQuestion(Question question) {
		StringBuilder builder = new StringBuilder();
		builder.append("范围：").append(nullText(question.scope())).append('\n');
		builder.append("题型：").append(question.type().title()).append('\n');
		builder.append("考点：").append(nullText(question.knowledgePoint())).append('\n');
		builder.append("答案：").append(nullText(question.answer())).append("\n\n");
		builder.append(question.stem()).append("\n\n");
		for (QuestionOption option : question.options()) {
			builder.append(option.label()).append(". ").append(option.content());
			if (option.correct()) {
				builder.append("  √");
			}
			builder.append('\n');
		}
		if (question.analysis() != null && !question.analysis().isBlank()) {
			builder.append("\n解析：").append(question.analysis());
		}
		return builder.toString();
	}

	private String nullText(String text) {
		return text == null || text.isBlank() ? "未设置" : text;
	}
}
