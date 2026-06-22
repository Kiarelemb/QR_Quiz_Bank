package qb.qr.kiarelemb.data;

import method.qr.kiarelemb.utils.QRFileUtils;
import method.qr.kiarelemb.utils.QRStringUtils;
import method.qr.kiarelemb.utils.QRTimeUtils;
import qb.qr.kiarelemb.res.Info;
import swing.qr.kiarelemb.resource.QRSwingInfo;

import java.util.Map;
import java.util.TreeMap;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @apiNote : 各键的存放位置
 * @create 2023-01-22 14:16
 **/
public class Keys {

	//region 读取配置的静态方法

	/**
	 * 读取配置
	 *
	 * @param key 键
	 * @return 值
	 */
	public static int intValue(String key) {
		return QRSwingInfo.intValue(DEFAULT_MAP, key);
	}

	/**
	 * 读取配置
	 *
	 * @param key 键
	 * @return 值
	 */
	public static boolean boolValue(String key) {
		return QRSwingInfo.boolValue(DEFAULT_MAP, key);
	}

	/**
	 * 读取配置
	 *
	 * @param key 键
	 * @return 值
	 */
	public static String strValue(String key) {
		return QRSwingInfo.strValue(DEFAULT_MAP, key);
	}

	/**
	 * 读取配置
	 *
	 * @param key 键
	 * @return 值
	 */
	public static float floatValue(String key) {
		return QRSwingInfo.floatValue(DEFAULT_MAP, key);
	}
	//endregion

	//region int类型
	/**
	 * 记录主窗体分割面板的分割值
	 */
	public static final String WINDOW_SPLIT_WEIGHT = "window.split.weight";
	//endregion int类型

	//region boolean 类型

	/**
	 * 全局的界面字体，{@code false} （默认）不启用，{@code true} 启用
	 */
	public static final String TEXT_FONT_NAME_GLOBAL_ENABLE = "text.font.name.global.enable";
	//endregion boolean 类型

	//region String 类型
	/**
	 * 全局的界面字体，默认为 阿里巴巴普惠体 R
	 */
	public static final String TEXT_FONT_NAME_GLOBAL = "text.font.name.global";
	/**
	 * 今日跟打字数的最后更新日期
	 */
	public static final String TYPE_WORD_TOTAL_LAST_UPDATE = "type.word.total.last.update";

	//region 快捷键设置
	/**
	 * 菜单快捷键之设置，默认为 {@code Ctrl Z}
	 */
	public static final String QUICK_KEY_SETTING_WINDOW = "quick.key.menu.type.setting";
	//endregion 快捷键设置

	//endregion String 类型

	//region float 类型
	//endregion float 类型

	public static final Map<String, String> DEFAULT_MAP = new TreeMap<>() {
		{
			QRFileUtils.fileReaderWithUtf8(Info.RESOURCE_DIRECTORY + "default_settings.properties", (lineText -> {
				String[] split = QRStringUtils.stringSplit(lineText, '=', true);
				put(split[0], split[1]);
			}));
			put(TYPE_WORD_TOTAL_LAST_UPDATE, QRTimeUtils.getDateNow());
		}
	};
}