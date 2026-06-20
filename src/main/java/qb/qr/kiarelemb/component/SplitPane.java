package qb.qr.kiarelemb.component;

import qb.qr.kiarelemb.data.Keys;
import swing.qr.kiarelemb.QRSwing;
import swing.qr.kiarelemb.basic.QRPanel;
import swing.qr.kiarelemb.combination.QRTransparentSplitPane;
import swing.qr.kiarelemb.theme.QRColorsAndFonts;

import java.awt.*;

/**
 * @author Kiarelemb QR
 * @program: QR_Quiz_Bank
 * @description:
 * @create 2023-01-27 22:33
 **/
public class SplitPane extends QRTransparentSplitPane {
    public static final SplitPane SPLIT_PANE = new SplitPane();
    public final QRPanel topPanel;
    public final QRPanel bottomPanel;

    private SplitPane() {
        super();

        int value;
        try {
            value = Keys.intValue(Keys.WINDOW_SPLIT_WEIGHT);
        } catch (Exception e) {
            value = 300;
            QRSwing.setGlobalSetting(Keys.WINDOW_SPLIT_WEIGHT, value);
        }
        setDividerLocation(value);

        topPanel = new QRPanel(false, new BorderLayout());
        bottomPanel = new QRPanel(false, new BorderLayout());
        topPanel.setPreferredSize(new Dimension(100, value));

        setTopComponent(topPanel);
        setBottomComponent(bottomPanel);

    }

    private boolean notSwitched = true;

    public void switchTipPanel() {
        if (notSwitched) {
            notSwitched = false;
            int location = getDividerLocation();
            topPanel.setPreferredSize(100, location);
            topPanel.setSize(100, location);
            setTopComponent(topPanel);
            revalidate();
            repaint();
        }
    }


    @Override
    protected void paintDivider(Graphics2D g) {
        super.paintDivider(g);
        g.setColor(QRColorsAndFonts.LINE_COLOR);
        Dimension size = divider.getSize();
        g.fillRect(0, 0, size.width, size.height);
    }

    @Override
    public void componentFresh() {
        super.componentFresh();
    }
}