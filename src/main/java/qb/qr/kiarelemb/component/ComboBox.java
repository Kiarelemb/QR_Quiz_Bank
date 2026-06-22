package qb.qr.kiarelemb.component;

import method.qr.kiarelemb.utils.QRArrayUtils;
import method.qr.kiarelemb.utils.QRLoggerUtils;
import qb.qr.kiarelemb.data.Keys;
import swing.qr.kiarelemb.QRSwing;
import swing.qr.kiarelemb.basic.QRComboBox;

import java.util.logging.Logger;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description:
 * @create 2023-02-01 14:35
 **/
public class ComboBox extends QRComboBox {

	protected final Logger logger = QRLoggerUtils.getLogger(ComboBox.class);

	/**
	 * 在设置中使用的
	 *
	 * @param key   {@code int} 键值
	 * @param array 数组
	 */
	public ComboBox(String key, String... array) {
		this(Keys.intValue(key), key, array);
	}

	public ComboBox(int i, String key, String... array) {
		super(array);
		addItemChangeListener(e -> {
			int index = QRArrayUtils.objectIndexOf(array, e.after());
			QRSwing.setGlobalSetting(key, String.valueOf(index));
		});
		if (i >= array.length) {
			setSelectedIndex(Integer.parseInt(Keys.DEFAULT_MAP.get(key)));
		} else {
			setSelectedIndex(i);
		}
	}
}