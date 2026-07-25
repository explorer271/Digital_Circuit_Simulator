import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.io.*;

class Pin implements Serializable {
    final VisualComponent parent;
    final int             number;
    final boolean         isInput;
    final int             rx, ry;

    Pin(VisualComponent parent, int number, boolean isInput, int rx, int ry) {
        this.parent = parent; this.number = number;
        this.isInput = isInput; this.rx = rx; this.ry = ry;
    }

    Point getAbsLocation() { return new Point(parent.x + rx, parent.y + ry); }

    boolean contains(int mx, int my) {
        Point p = getAbsLocation();
        return Math.abs(mx - p.x) <= 9 && Math.abs(my - p.y) <= 9;
    }

    void draw(Graphics2D g2, boolean highlighted) {
        Point p = getAbsLocation();
        Color inner = isInput ? new Color(255, 215, 50) : new Color(0, 210, 230);
        Color outer = inner.darker();
        g2.setColor(outer); g2.fillOval(p.x-7, p.y-7, 14, 14);
        g2.setColor(highlighted ? Color.WHITE : inner); g2.fillOval(p.x-5, p.y-5, 10, 10);
        g2.setColor(new Color(180, 180, 200));
        g2.setFont(new Font("Monospaced", Font.PLAIN, 10));
        String n = !isInput ? "out" : String.valueOf(number);
        int tw = g2.getFontMetrics().stringWidth(n);
        int nx = isInput ? p.x - tw - 10 : p.x + 10;
        g2.drawString(n, nx, p.y + 4);
    }
}