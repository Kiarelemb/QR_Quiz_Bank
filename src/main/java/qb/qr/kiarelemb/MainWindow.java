package qb.qr.kiarelemb;

import qb.qr.kiarelemb.component.CenterPanel;
import qb.qr.kiarelemb.menu.about.ExampleItem;
import qb.qr.kiarelemb.menu.quiz.BackupDatabaseItem;
import qb.qr.kiarelemb.menu.quiz.ImportAnswerItem;
import qb.qr.kiarelemb.menu.quiz.ImportDocxItem;
import qb.qr.kiarelemb.menu.type.SettingsItem;
import qb.qr.kiarelemb.res.Info;
import method.qr.kiarelemb.utils.QRLoggerUtils;
import swing.qr.kiarelemb.QRSwing;
import swing.qr.kiarelemb.basic.QRButton;
import swing.qr.kiarelemb.utils.QRComponentUtils;
import swing.qr.kiarelemb.window.basic.QRFrame;

import javax.swing.JComponent;
import java.awt.BorderLayout;
import java.awt.event.WindowEvent;
import java.util.logging.Logger;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description: 主窗口
 * @create 2023-01-12 23:17
 **/
public class MainWindow extends QRFrame {
	private static final Logger logger = QRLoggerUtils.getLogger(MainWindow.class);

	public static final MainWindow INSTANCE = new MainWindow();

	private MainWindow() {
		super("QR_Quiz_Bank " + Info.SOFTWARE_VERSION);
		this.mainPanel.setLayout(new BorderLayout());

		// 添加候选车侧边栏（右侧）

		// 中心面板
		this.mainPanel.add(CenterPanel.CENTER_PANEL, BorderLayout.CENTER);

		setTitlePanel();
		menuInit();
		setTitleCenter();
		setCloseButtonSystemExit();
		quickKeyLoad();
//		QRComponentUtils.componentLoopToSetOpaque((JComponent) getContentPane(), !QRSwing.windowImageSet);
	}

	private void menuInit() {
		this.titleMenuPanel.setAutoExpend(true);
		QRButton quizMenu = this.titleMenuPanel.add("题库");
		QRButton viewMenu = this.titleMenuPanel.add("视图");
		QRButton aboutMenu = this.titleMenuPanel.add("关于");

		// 题库菜单
		quizMenu.add(ImportDocxItem.IMPORT_DOCX_ITEM);
		quizMenu.add(ImportAnswerItem.IMPORT_ANSWER_ITEM);
		quizMenu.add(BackupDatabaseItem.BACKUP_DATABASE_ITEM);

		// 视图菜单
		viewMenu.add(SettingsItem.SETTINGS_ITEM);

		// 关于菜单
		aboutMenu.add(ExampleItem.Example_ITEM);
	}

	/**
	 * 加载快捷键
	 */
	public void quickKeyLoad() {
		addActionBeforeDispose(e -> {
			logger.info("************************************** 您已退出程序 **************************************");
		});
	}

	@Override
	public void windowOpened(WindowEvent e) {
	}

	@Override
	public void componentFresh() {
		super.componentFresh();
		if (MainWindow.INSTANCE.backgroundImageSet() && QRSwing.windowBackgroundImagePath != null) {
			String path = QRSwing.windowBackgroundImagePath;
			MainWindow.INSTANCE.setBackgroundImage(null);
			MainWindow.INSTANCE.setBackgroundImage(path);
		}
		logger.info("全局窗口刷新完成");
	}
}