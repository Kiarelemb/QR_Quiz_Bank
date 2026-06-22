package qb.qr.kiarelemb.quiz.ui;

import method.qr.kiarelemb.utils.QRLoggerUtils;
import qb.qr.kiarelemb.quiz.model.Question;
import qb.qr.kiarelemb.quiz.model.QuestionOption;
import qb.qr.kiarelemb.quiz.model.QuestionType;
import qb.qr.kiarelemb.quiz.service.QuizBankService;
import swing.qr.kiarelemb.basic.*;
import swing.qr.kiarelemb.utils.QRComponentUtils;
import swing.qr.kiarelemb.utils.QRLineSeparatorLabel;
import swing.qr.kiarelemb.window.basic.QRDialog;
import swing.qr.kiarelemb.window.enhance.QROpinionDialog;

import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.function.Consumer;

/**
 * @author Kiarelemb QR
 * @program QR_Quiz_Bank
 * @description 题目编辑对话框
 * @create 2026-06-20
 */
public class QuestionEditPanel extends QRDialog {
	private static final Logger logger = QRLoggerUtils.getLogger(QuestionEditPanel.class);

	private static final String[] QUESTION_TYPES = {
			QuestionType.CHOICE.title(),
			QuestionType.SENTENCE_BLANK.title(),
			QuestionType.READING.title(),
			QuestionType.CLOZE.title(),
			QuestionType.PASSAGE_BLANK.title(),
			QuestionType.OTHER.title()
	};

	private final QuizBankService service = new QuizBankService();
	private final Question question;
	private final Runnable afterSaved;
	private final Consumer<Question> draftConsumer;

	private QRTextPane stemPane;
	private QRTextPane analysisPane;
	private QRTextPane passagePane;
	private QRComboBox typeBox;
	private QRComboBox difficultyBox;
	private QRComboBox scopeBox;
	private QRTextField knowledgeField;
	private QRTextField answerField;
	private QRTable optionsTable;
	private QRTable passageTable;
	private DefaultTableModel optionsTableModel;
	private DefaultTableModel passageTableModel;
	private QRPanel editorCardPanel;
	private CardLayout editorCards;
	private QRRoundButton saveButton;
	private QRRoundButton deleteButton;

	public QuestionEditPanel(Window parent, Runnable afterSaved) {
		this(parent, null, afterSaved);
	}

	public QuestionEditPanel(Window parent, Question question, Runnable afterSaved) {
		this(parent, question, afterSaved, null);
	}

	public QuestionEditPanel(Window parent, Question question, Consumer<Question> draftConsumer) {
		this(parent, question, null, draftConsumer);
	}

	private QuestionEditPanel(Window parent, Question question, Runnable afterSaved, Consumer<Question> draftConsumer) {
		super(parent, true);
		setParentWindowNotFollowMove();
		this.question = question;
		this.afterSaved = afterSaved;
		this.draftConsumer = draftConsumer;
		setTitle(question == null ? "新增题目" : "编辑题目");
		setSize(760, 680);
		setResizable(true);
		mainPanel.setLayout(new BorderLayout(10, 10));
		mainPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
		init();
		if (question == null) {
			addDefaultOptions();
		} else {
			fill(question);
		}
		setLocationRelativeTo(parent);
	}

	private void init() {
		mainPanel.add(buildInfoPanel(), BorderLayout.NORTH);
		mainPanel.add(buildEditorPanel(), BorderLayout.CENTER);
		mainPanel.add(buildButtonPanel(), BorderLayout.SOUTH);
	}

	private QRPanel buildInfoPanel() {
		QRPanel panel = new QRPanel(false, new BorderLayout(0, 8));
		panel.setPreferredSize(new Dimension(720, 340));
		typeBox = new QRComboBox(QUESTION_TYPES);
		difficultyBox = new QRComboBox("未设置", "1", "2", "3", "4", "5");
		scopeBox = new QRComboBox("综合练习", "高考", "七年级", "八年级", "九年级", "必修一", "必修二", "必修三", "N2", "N1", "校内小测");
		knowledgeField = new QRTextField();
		answerField = new QRTextField();
		setTopFieldHeight(35, typeBox, difficultyBox, scopeBox, knowledgeField, answerField);
		typeBox.addItemChangeListener(_ -> switchEditorForType());

		panel.add(buildMetaPanel(), BorderLayout.NORTH);
		return panel;
	}

	private QRPanel buildEditorPanel() {
		editorCards = new CardLayout();
		editorCardPanel = new QRPanel(false, editorCards);
		editorCardPanel.add(buildChoiceEditorPanel(), "choice");
		editorCardPanel.add(buildPassageEditorPanel(), "passage");
		SwingUtilities.invokeLater(this::switchEditorForType);
		return editorCardPanel;
	}

	private QRPanel buildChoiceEditorPanel() {
		QRPanel panel = new QRPanel(false, new BorderLayout(8, 8));
		stemPane = new QRTextPane();
		analysisPane = new QRTextPane();
		panel.add(buildTextPanel(), BorderLayout.NORTH);
		panel.add(buildOptionPanel(), BorderLayout.CENTER);
		return panel;
	}

	private QRPanel buildMetaPanel() {
		QRPanel panel = new QRPanel(false, new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(4, 4, 4, 4);
		c.fill = GridBagConstraints.HORIZONTAL;
		c.gridy = 0;
		addFormLabel(panel, c, 0, "题型");
		addFormField(panel, c, 1, 1, typeBox, 0.9);
		addFormLabel(panel, c, 2, "难度");
		addFormField(panel, c, 3, 1, difficultyBox, 0.7);
		addFormLabel(panel, c, 4, "范围");
		addFormField(panel, c, 5, 1, scopeBox, 1.0);

		c.gridy = 1;
		addFormLabel(panel, c, 0, "考点");
		addFormField(panel, c, 1, 1, knowledgeField, 1.0);
		addFormLabel(panel, c, 2, "答案");
		addFormField(panel, c, 3, 3, answerField, 2.4);
		return panel;
	}

	private QRPanel buildTextPanel() {
		QRPanel panel = new QRPanel(false, new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(4, 4, 4, 4);
		c.fill = GridBagConstraints.BOTH;

		JScrollPane stemScrollPane = stemPane.addScrollPane();
		stemScrollPane.setPreferredSize(new Dimension(620, 135));
		c.gridx = 0;
		c.gridy = 0;
		c.gridwidth = 1;
		c.weightx = 0;
		c.weighty = 1;
		panel.add(new QRLabel("题干"), c);
		c.gridx = 1;
		c.gridwidth = 1;
		c.weightx = 1;
		panel.add(stemScrollPane, c);

		c.gridx = 0;
		c.gridy = 1;
		c.gridwidth = 2;
		c.weightx = 1;
		c.weighty = 0;
		c.fill = GridBagConstraints.HORIZONTAL;
		QRLineSeparatorLabel separator = new QRLineSeparatorLabel();
		separator.setPreferredSize(new Dimension(680, 7));
		panel.add(separator, c);

		JScrollPane analysisScrollPane = analysisPane.addScrollPane();
		analysisScrollPane.setPreferredSize(new Dimension(620, 80));
		c.gridx = 0;
		c.gridy = 2;
		c.gridwidth = 1;
		c.weightx = 0;
		c.weighty = 0.6;
		c.fill = GridBagConstraints.BOTH;
		panel.add(new QRLabel("解析"), c);
		c.gridx = 1;
		c.gridwidth = 1;
		c.weightx = 1;
		panel.add(analysisScrollPane, c);
		return panel;
	}

	private QRPanel buildPassageEditorPanel() {
		QRPanel panel = new QRPanel(false, new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(4, 4, 4, 4);
		c.fill = GridBagConstraints.BOTH;
		passagePane = new QRTextPane();
		JScrollPane passageScrollPane = passagePane.addScrollPane();
		passageScrollPane.setPreferredSize(new Dimension(700, 210));

		QRPanel passagePanel = new QRPanel(false, new BorderLayout(8, 8));
		passagePanel.add(new QRLabel("文章"), BorderLayout.WEST);
		passagePanel.add(passageScrollPane, BorderLayout.CENTER);

		QRPanel tools = new QRPanel(false, new FlowLayout(FlowLayout.LEFT, 6, 0));
		QRComponentUtils.addButtonAction(tools, new QRRoundButton("添加小题"), new Dimension(110, 30), _ -> addPassageRow());
		QRComponentUtils.addButtonAction(tools, new QRRoundButton("删除小题"), new Dimension(110, 30), _ -> removeSelectedPassageRow());
		tools.add(new QRLabel("阅读建议5题；完型/语篇建议10空。答案可填 A-D 或具体答案。"));

		passageTableModel = new DefaultTableModel(new String[]{"编号", "题目/空格提示", "答案", "A", "B", "C", "D", "解析"}, 0) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return true;
			}
		};
		passageTable = new QRTable(passageTableModel);
		passageTable.setRowHeight(28);
		passageTable.getColumnModel().getColumn(0).setPreferredWidth(45);
		passageTable.getColumnModel().getColumn(1).setPreferredWidth(230);
		passageTable.getColumnModel().getColumn(2).setPreferredWidth(70);
		for (int i = 3; i <= 6; i++) {
			passageTable.getColumnModel().getColumn(i).setPreferredWidth(120);
		}
		passageTable.getColumnModel().getColumn(7).setPreferredWidth(180);

		c.gridx = 0;
		c.gridy = 0;
		c.weightx = 1;
		c.weighty = 0.46;
		panel.add(passagePanel, c);
		c.gridy = 1;
		c.weighty = 0;
		c.fill = GridBagConstraints.HORIZONTAL;
		panel.add(tools, c);
		c.gridy = 2;
		c.weighty = 0.54;
		c.fill = GridBagConstraints.BOTH;
		panel.add(passageTable.addScrollPane(), c);
		return panel;
	}

	private void setTopFieldHeight(int height, java.awt.Component... fields) {
		for (java.awt.Component field : fields) {
			Dimension size = field.getPreferredSize();
			field.setPreferredSize(new Dimension(Math.max(size.width, 80), height));
			field.setMinimumSize(new Dimension(Math.max(size.width, 80), height));
		}
	}

	private void addFormLabel(QRPanel panel, GridBagConstraints c, int x, String label) {
		c.gridx = x;
		c.gridwidth = 1;
		c.weightx = 0;
		c.fill = GridBagConstraints.NONE;
		panel.add(new QRLabel(label), c);
	}

	private void addFormField(QRPanel panel, GridBagConstraints c, int x, int width, java.awt.Component field, double weight) {
		c.gridx = x;
		c.gridwidth = width;
		c.weightx = weight;
		c.fill = GridBagConstraints.HORIZONTAL;
		panel.add(field, c);
	}

	private QRPanel buildOptionPanel() {
		QRPanel panel = new QRPanel(false, new BorderLayout(8, 8));
		QRPanel tools = new QRPanel(false, new FlowLayout(FlowLayout.LEFT, 6, 0));

		QRComponentUtils.addButtonAction(tools, new QRRoundButton("添加选项"), new Dimension(110, 30), _ -> addOptionRow());
		QRComponentUtils.addButtonAction(tools, new QRRoundButton("删除选项"), new Dimension(110, 30), _ -> removeSelectedOption());
		tools.add(new QRLabel("选择题可勾选正确答案；填空/阅读题可留空。"));

		optionsTableModel = new DefaultTableModel(new String[]{"标号", "选项内容", "正确"}, 0) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return true;
			}

			@Override
			public Class<?> getColumnClass(int columnIndex) {
				return columnIndex == 2 ? Boolean.class : String.class;
			}
		};
		optionsTable = new QRTable(optionsTableModel);
		optionsTable.setRowHeight(28);
		optionsTable.getColumnModel().getColumn(0).setPreferredWidth(60);
		optionsTable.getColumnModel().getColumn(1).setPreferredWidth(520);
		optionsTable.getColumnModel().getColumn(2).setPreferredWidth(70);
		optionsTable.getTableHeader().setReorderingAllowed(false);

		panel.add(tools, BorderLayout.NORTH);
		panel.add(optionsTable.addScrollPane(), BorderLayout.CENTER);
		return panel;
	}

	private QRPanel buildButtonPanel() {
		QRPanel panel = new QRPanel(false, new FlowLayout(FlowLayout.RIGHT, 8, 0));
		if (question != null && question.id() > 0 && draftConsumer == null) {
			deleteButton = new QRRoundButton("删除题目");
			QRComponentUtils.addButtonAction(panel, deleteButton, new Dimension(100, 35), _ -> deleteQuestion());
		}
		saveButton = new QRRoundButton("保存");
		QRComponentUtils.addButtonAction(panel, new QRRoundButton("取消"), new Dimension(100, 35), _ -> dispose());
		QRComponentUtils.addButtonAction(panel, saveButton, new Dimension(100, 35), _ -> save());
		return panel;
	}


	private void fill(Question question) {
		typeBox.setText(question.type().title());
		difficultyBox.setText(blankToDefault(question.difficulty(), "未设置"));
		scopeBox.setText(blankToDefault(question.scope(), "综合练习"));
		knowledgeField.setText(blankToDefault(question.knowledgePoint(), ""));
		answerField.setText(blankToDefault(question.answer(), ""));
		if (isPassageType(question.type())) {
			passagePane.setText(blankToDefault(question.stem(), ""));
			fillPassageRows(question);
		} else {
			stemPane.setText(blankToDefault(question.stem(), ""));
			analysisPane.setText(blankToDefault(question.analysis(), ""));
			optionsTableModel.setRowCount(0);
			for (QuestionOption option : question.options()) {
				optionsTableModel.addRow(new Object[]{option.label(), option.content(), option.correct()});
			}
		}
		switchEditorForType();
	}

	private void addDefaultOptions() {
		for (String label : List.of("A", "B", "C", "D")) {
			optionsTableModel.addRow(new Object[]{label, "", false});
		}
	}

	private void addDefaultPassageRows() {
		int target = defaultPassageRowCount();
		while (passageTableModel.getRowCount() < target) {
			addPassageRow();
		}
	}

	private void addOptionRow() {
		int rowCount = optionsTableModel.getRowCount();
		String label = String.valueOf((char) ('A' + rowCount));
		optionsTableModel.addRow(new Object[]{label, "", false});
	}

	private void removeSelectedOption() {
		int row = optionsTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		optionsTableModel.removeRow(row);
		for (int i = 0; i < optionsTableModel.getRowCount(); i++) {
			if (valueAt(i, 0).isBlank()) {
				optionsTableModel.setValueAt(String.valueOf((char) ('A' + i)), i, 0);
			}
		}
	}

	private void addPassageRow() {
		int row = passageTableModel.getRowCount() + 1;
		passageTableModel.addRow(new Object[]{String.valueOf(row), "", "", "", "", "", "", ""});
	}

	private void removeSelectedPassageRow() {
		int row = passageTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		passageTableModel.removeRow(row);
		for (int i = 0; i < passageTableModel.getRowCount(); i++) {
			if (passageValueAt(i, 0).isBlank()) {
				passageTableModel.setValueAt(String.valueOf(i + 1), i, 0);
			}
		}
	}

	private void save() {
		Question edited = readQuestion();
		if (edited == null) {
			return;
		}
		if (draftConsumer != null) {
			draftConsumer.accept(edited);
			dispose();
			return;
		}
		setButtonsEnabled(false);
		new SwingWorker<Long, Void>() {
			@Override
			protected Long doInBackground() throws Exception {
				return service.saveQuestion(edited);
			}

			@Override
			protected void done() {
				setButtonsEnabled(true);
				try {
					long id = get();
					logger.info((question == null ? "题目新增成功，ID: " : "题目更新成功，ID: ") + id);
					if (afterSaved != null) {
						afterSaved.run();
					}
					dispose();
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					logger.log(Level.WARNING, "保存题目中断", e);
					QROpinionDialog.messageErrShow(QuestionEditPanel.this, "保存已中断。");
				} catch (ExecutionException e) {
					Throwable cause = e.getCause() == null ? e : e.getCause();
					logger.log(Level.WARNING, "保存题目失败", cause);
					QROpinionDialog.messageErrShow(QuestionEditPanel.this, "保存失败：\n" + cause.getMessage());
				}
			}
		}.execute();
	}

	private void deleteQuestion() {
		if (question == null || question.id() <= 0) {
			return;
		}
		int result = QROpinionDialog.messageInfoShow(this, "确定删除这道题吗？相关选项、作答记录和统计也会一起删除。");
		if (result != QROpinionDialog.OK) {
			return;
		}
		setButtonsEnabled(false);
		new SwingWorker<Void, Void>() {
			@Override
			protected Void doInBackground() throws Exception {
				service.deleteQuestion(question.id());
				return null;
			}

			@Override
			protected void done() {
				setButtonsEnabled(true);
				try {
					get();
					logger.info("题目删除成功，ID: " + question.id());
					if (afterSaved != null) {
						afterSaved.run();
					}
					dispose();
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					logger.log(Level.WARNING, "删除题目中断", e);
					QROpinionDialog.messageErrShow(QuestionEditPanel.this, "删除已中断。");
				} catch (ExecutionException e) {
					Throwable cause = e.getCause() == null ? e : e.getCause();
					logger.log(Level.WARNING, "删除题目失败", cause);
					QROpinionDialog.messageErrShow(QuestionEditPanel.this, "删除失败：\n" + cause.getMessage());
				}
			}
		}.execute();
	}

	private void setButtonsEnabled(boolean enabled) {
		if (saveButton != null) {
			saveButton.setEnabled(enabled);
		}
		if (deleteButton != null) {
			deleteButton.setEnabled(enabled);
		}
	}

	private Question readQuestion() {
		QuestionType type = QuestionType.fromTitle(typeBox.getText());
		String stem = isPassageType(type) ? passagePane.getText().trim() : stemPane.getText().trim();
		if (stem.isBlank()) {
			QROpinionDialog.messageErrShow(this, isPassageType(type) ? "文章不能为空。" : "题干不能为空。");
			return null;
		}
		Question edited = question == null ? new Question() : question;
		edited.options().clear();
		edited.children().clear();
		edited.setStem(stem);
		edited.setType(type);
		edited.setDifficulty(emptyToNull(difficultyBox.getText().equals("未设置") ? "" : difficultyBox.getText()));
		edited.setScope(emptyToNull(scopeBox.getText()));
		edited.setKnowledgePoint(emptyToNull(knowledgeField.getText()));
		if (isPassageType(type)) {
			edited.setAnswer(null);
			edited.setAnalysis(null);
			edited.children().addAll(readPassageChildren());
		} else {
			edited.setAnswer(emptyToNull(answerField.getText()));
			edited.setAnalysis(emptyToNull(analysisPane.getText()));
			edited.options().addAll(readOptions());
		}
		return edited;
	}

	private List<QuestionOption> readOptions() {
		List<QuestionOption> options = new ArrayList<>();
		for (int i = 0; i < optionsTableModel.getRowCount(); i++) {
			String label = valueAt(i, 0);
			String content = valueAt(i, 1);
			boolean correct = Boolean.TRUE.equals(optionsTableModel.getValueAt(i, 2));
			if (content.isBlank()) {
				continue;
			}
			options.add(new QuestionOption(label.isBlank() ? String.valueOf((char) ('A' + options.size())) : label, content, correct));
		}
		return options;
	}

	private String valueAt(int row, int column) {
		Object value = optionsTableModel.getValueAt(row, column);
		return value == null ? "" : value.toString().trim();
	}

	private String passageValueAt(int row, int column) {
		Object value = passageTableModel.getValueAt(row, column);
		return value == null ? "" : value.toString().trim();
	}

	private List<Question> readPassageChildren() {
		List<Question> children = new ArrayList<>();
		for (int i = 0; i < passageTableModel.getRowCount(); i++) {
			String prompt = passageValueAt(i, 1);
			String answer = passageValueAt(i, 2);
			if (prompt.isBlank() && answer.isBlank() && passageChoicesText(i).isBlank()) {
				continue;
			}
			Question child = new Question();
			child.setType(QuestionType.CHOICE);
			child.setDisplayOrder(i + 1);
			child.setStem(prompt.isBlank() ? "第" + (i + 1) + "题" : prompt);
			child.setAnswer(emptyToNull(answer));
			child.setAnalysis(emptyToNull(passageValueAt(i, 7)));
			child.setKnowledgePoint(emptyToNull(knowledgeField.getText()));
			child.setDifficulty(emptyToNull(difficultyBox.getText().equals("未设置") ? "" : difficultyBox.getText()));
			addChildOption(child, "A", passageValueAt(i, 3), answer);
			addChildOption(child, "B", passageValueAt(i, 4), answer);
			addChildOption(child, "C", passageValueAt(i, 5), answer);
			addChildOption(child, "D", passageValueAt(i, 6), answer);
			children.add(child);
		}
		return children;
	}

	private String passageChoicesText(int row) {
		StringBuilder builder = new StringBuilder();
		for (int column = 3; column <= 6; column++) {
			String value = passageValueAt(row, column);
			if (!value.isBlank()) {
				if (!builder.isEmpty()) {
					builder.append('\n');
				}
				builder.append((char) ('A' + column - 3)).append(". ").append(value);
			}
		}
		return builder.toString();
	}

	private void addChildOption(Question child, String label, String content, String answer) {
		if (content.isBlank()) {
			return;
		}
		child.options().add(new QuestionOption(label, content, label.equalsIgnoreCase(answer.trim())));
	}

	private void fillPassageRows(Question question) {
		passageTableModel.setRowCount(0);
		if (question.children().isEmpty()) {
			addDefaultPassageRows();
			return;
		}
		for (Question child : question.children()) {
			passageTableModel.addRow(new Object[]{
					String.valueOf(child.displayOrder() <= 0 ? passageTableModel.getRowCount() + 1 : child.displayOrder()),
					child.stem(),
					blankToDefault(child.answer(), ""),
					optionContent(child, "A"),
					optionContent(child, "B"),
					optionContent(child, "C"),
					optionContent(child, "D"),
					blankToDefault(child.analysis(), "")
			});
		}
	}

	private String optionContent(Question question, String label) {
		for (QuestionOption option : question.options()) {
			if (label.equalsIgnoreCase(option.label())) {
				return option.content();
			}
		}
		return "";
	}

	private void switchEditorForType() {
		if (editorCards == null || editorCardPanel == null) {
			return;
		}
		QuestionType type = QuestionType.fromTitle(typeBox.getText());
		if (isPassageType(type)) {
			editorCards.show(editorCardPanel, "passage");
			if (passageTableModel.getRowCount() == 0) {
				addDefaultPassageRows();
			}
		} else {
			editorCards.show(editorCardPanel, "choice");
			if (optionsTableModel.getRowCount() == 0) {
				addDefaultOptions();
			}
		}
	}

	private boolean isPassageType(QuestionType type) {
		return type == QuestionType.READING || type == QuestionType.CLOZE || type == QuestionType.PASSAGE_BLANK;
	}

	private int defaultPassageRowCount() {
		QuestionType type = QuestionType.fromTitle(typeBox.getText());
		return type == QuestionType.READING ? 5 : 10;
	}

	private String emptyToNull(String text) {
		if (text == null || text.trim().isBlank()) {
			return null;
		}
		return text.trim();
	}

	private String blankToDefault(String text, String defaultValue) {
		return text == null || text.isBlank() ? defaultValue : text;
	}
}
