package com.enterprise.ui;


import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public class ButtonIcon implements Icon {
    public static final int ADD = 1;
    public static final int EDIT = 2;
    public static final int DELETE = 3;
    public static final int PLAY = 4;
    public static final int STOP = 5;
    public static final int SEARCH = 6;
    public static final int DATABASE = 7;
    public static final int REPORT = 8;
    public static final int ALERT = 9;
    public static final int FOLDER = 10;
    public static final int HELP = 11;
    public static final int SAVE = 12;
    public static final int CANCEL = 13;

    private final int type;
    private final Color color;

    public ButtonIcon(int type, Color color) {
        this.type = type;
        this.color = color;
    }

    @Override
    public int getIconWidth() {
        return 14;
    }

    @Override
    public int getIconHeight() {
        return 14;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g, x, y);
        } finally {
            g.dispose();
        }
    }

    private void draw(Graphics2D g, int x, int y) {
        if (type == ADD) {
            g.drawLine(x + 7, y + 2, x + 7, y + 12);
            g.drawLine(x + 2, y + 7, x + 12, y + 7);
        } else if (type == EDIT) {
            g.drawLine(x + 3, y + 11, x + 11, y + 3);
            g.drawLine(x + 9, y + 2, x + 12, y + 5);
            g.drawLine(x + 2, y + 12, x + 5, y + 11);
        } else if (type == DELETE) {
            g.drawLine(x + 4, y + 5, x + 10, y + 11);
            g.drawLine(x + 10, y + 5, x + 4, y + 11);
            g.drawLine(x + 3, y + 3, x + 11, y + 3);
        } else if (type == PLAY) {
            g.fillPolygon(new int[]{x + 4, x + 4, x + 11}, new int[]{y + 3, y + 11, y + 7}, 3);
        } else if (type == STOP) {
            g.fillRect(x + 4, y + 4, 7, 7);
        } else if (type == SEARCH) {
            g.drawOval(x + 2, y + 2, 7, 7);
            g.drawLine(x + 8, y + 8, x + 12, y + 12);
        } else if (type == DATABASE) {
            g.drawOval(x + 2, y + 2, 10, 4);
            g.drawLine(x + 2, y + 4, x + 2, y + 10);
            g.drawLine(x + 12, y + 4, x + 12, y + 10);
            g.drawOval(x + 2, y + 8, 10, 4);
        } else if (type == REPORT) {
            g.drawRect(x + 3, y + 2, 8, 10);
            g.drawLine(x + 5, y + 5, x + 9, y + 5);
            g.drawLine(x + 5, y + 8, x + 9, y + 8);
        } else if (type == ALERT) {
            g.drawLine(x + 7, y + 2, x + 12, y + 11);
            g.drawLine(x + 7, y + 2, x + 2, y + 11);
            g.drawLine(x + 2, y + 11, x + 12, y + 11);
            g.drawLine(x + 7, y + 5, x + 7, y + 8);
        } else if (type == FOLDER) {
            g.drawRect(x + 2, y + 5, 10, 7);
            g.drawLine(x + 2, y + 5, x + 5, y + 3);
            g.drawLine(x + 5, y + 3, x + 8, y + 5);
        } else if (type == HELP) {
            g.drawOval(x + 2, y + 2, 10, 10);
            g.drawString("?", x + 5, y + 11);
        } else if (type == SAVE) {
            g.drawRect(x + 3, y + 2, 8, 10);
            g.drawLine(x + 5, y + 2, x + 5, y + 5);
            g.drawLine(x + 8, y + 2, x + 8, y + 5);
            g.drawLine(x + 5, y + 10, x + 10, y + 10);
        } else if (type == CANCEL) {
            g.drawLine(x + 4, y + 4, x + 10, y + 10);
            g.drawLine(x + 10, y + 4, x + 4, y + 10);
        }
    }
}

