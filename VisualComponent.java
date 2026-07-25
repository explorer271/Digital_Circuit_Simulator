import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.io.*;

class VisualComponent implements Serializable{
    final String type, label;
    int x, y;
    final int W = 110, H = 70;
    List<Pin> pins = new ArrayList<>();
    boolean switchOn    = false;
    boolean lit         = false;
    boolean signalValue = false;  // computed by LogicEngine

    private static final Font GATE_FONT  = new Font("Monospaced", Font.BOLD,  14);
    private static final Font LABEL_FONT = new Font("Monospaced", Font.PLAIN, 10);

    VisualComponent(String type, int x, int y, int serial) {
        this.type  = type; this.x = x; this.y = y;
        this.label = prefix(type) + serial;

        boolean two = type.equals("AND") || type.equals("OR") || type.equals("XOR")
                || type.equals("NAND") || type.equals("NOR");
        if (two) {
            pins.add(new Pin(this, 1, true,  0, H / 3));
            pins.add(new Pin(this, 2, true,  0, H * 2 / 3));
        } else {
            pins.add(new Pin(this, 1, true,  0, H / 2));
        }
        if (!type.equals("LED"))
            pins.add(new Pin(this, 3, false, W, H / 2));
    }

    private static String prefix(String t) {
        switch (t) {
            case "AND": return "A"; case "OR":  return "O";
            case "NOT": return "N"; case "XOR": return "X";
            case "NAND": return "D"; case "NOR": return "R";
            case "SWITCH": return "S"; case "LED": return "L";
            default: return "?";
        }
    }

    Pin outputPin() {
        for (Pin p : pins) if (!p.isInput) return p;
        return null;
    }

    List<Pin> inputPins() {
        List<Pin> r = new ArrayList<>();
        for (Pin p : pins) if (p.isInput) r.add(p);
        return r;
    }

    boolean hitBody(int mx, int my) {
        return mx >= x && mx <= x+W && my >= y && my <= y+H;
    }

    Color accent() {
        switch (type) {
            case "AND":    return CircuitUI.COL_AND;
            case "OR":     return CircuitUI.COL_OR;
            case "NOT":    return CircuitUI.COL_NOT;
            case "XOR":    return CircuitUI.COL_XOR;
            case "NAND":   return CircuitUI.COL_NAND;
            case "NOR":    return CircuitUI.COL_NOR;
            case "SWITCH": return CircuitUI.COL_SWITCH;
            case "LED":    return CircuitUI.COL_LED;
            default:       return Color.WHITE;
        }
    }

    void draw(Graphics2D g2, Pin selectedPin) {
        switch (type) {
            case "AND":    drawAND(g2);    break;
            case "OR":     drawOR(g2);     break;
            case "NOT":    drawNOT(g2);    break;
            case "XOR":    drawXOR(g2);    break;
            case "NAND":   drawNAND(g2);   break;
            case "NOR":    drawNOR(g2);    break;
            case "SWITCH": drawSWITCH(g2); break;
            case "LED":    drawLED(g2);    break;
        }
        g2.setFont(LABEL_FONT);
        g2.setColor(new Color(150, 150, 175));
        g2.drawString(label, x+4, y-5);
        for (Pin p : pins) p.draw(g2, p == selectedPin);
    }

    // ── AND ──────────────────────────────────────────────────────────────────
    private void drawAND(Graphics2D g2) {
        Path2D p = new Path2D.Double();
        p.moveTo(x, y); p.lineTo(x+W/2, y);
        p.curveTo(x+W+12, y, x+W+12, y+H, x+W/2, y+H);
        p.lineTo(x, y+H); p.closePath();
        fillAndStroke(g2, p, accent()); centreText(g2, "AND", accent());
    }

    // ── OR ───────────────────────────────────────────────────────────────────
    private void drawOR(Graphics2D g2) {
        Path2D p = new Path2D.Double();
        p.moveTo(x, y);
        p.curveTo(x+W*0.4, y, x+W*0.9, y, x+W, y+H/2.0);
        p.curveTo(x+W*0.9, y+H, x+W*0.4, y+H, x, y+H);
        p.curveTo(x+W*0.2, y+H*0.75, x+W*0.2, y+H*0.25, x, y);
        p.closePath();
        fillAndStroke(g2, p, accent()); centreText(g2, "OR", accent());
    }

    // ── NOT ──────────────────────────────────────────────────────────────────
    private void drawNOT(Graphics2D g2) {
        Path2D p = new Path2D.Double();
        p.moveTo(x, y); p.lineTo(x+W-16, y+H/2.0); p.lineTo(x, y+H); p.closePath();
        fillAndStroke(g2, p, accent());
        int bx = x+W-16, by = y+H/2-8;
        g2.setColor(new Color(30,30,42)); g2.fillOval(bx, by, 16, 16);
        g2.setColor(accent()); g2.setStroke(new BasicStroke(2f)); g2.drawOval(bx, by, 16, 16);
        g2.setFont(GATE_FONT); g2.setColor(accent()); g2.drawString("NOT", x+6, y+H/2+5);
    }

    // ── XOR ──────────────────────────────────────────────────────────────────
    private void drawXOR(Graphics2D g2) {
        drawOR(g2);
        Path2D extra = new Path2D.Double();
        extra.moveTo(x-10, y+6);
        extra.curveTo(x+W*0.15-10, y+H*0.25+6, x+W*0.15-10, y+H*0.75-6, x-10, y+H-6);
        g2.setColor(accent()); g2.setStroke(new BasicStroke(2f)); g2.draw(extra);
        centreText(g2, "XOR", accent());
    }

    // ── NAND ─────────────────────────────────────────────────────────────────
    private void drawNAND(Graphics2D g2) {
        Path2D p = new Path2D.Double();
        p.moveTo(x, y); p.lineTo(x+W/2-6, y);
        p.curveTo(x+W+6, y, x+W+6, y+H, x+W/2-6, y+H);
        p.lineTo(x, y+H); p.closePath();
        fillAndStroke(g2, p, accent());
        int bx = x+W-8, by = y+H/2-8;
        g2.setColor(new Color(30,30,42)); g2.fillOval(bx, by, 16, 16);
        g2.setColor(accent()); g2.setStroke(new BasicStroke(2f)); g2.drawOval(bx, by, 16, 16);
        centreText(g2, "NAND", accent());
    }

    // ── NOR ──────────────────────────────────────────────────────────────────
    private void drawNOR(Graphics2D g2) {
        drawOR(g2);
        int bx = x+W-8, by = y+H/2-8;
        g2.setColor(new Color(30,30,42)); g2.fillOval(bx, by, 16, 16);
        g2.setColor(accent()); g2.setStroke(new BasicStroke(2f)); g2.drawOval(bx, by, 16, 16);
        centreText(g2, "NOR", accent());
    }

    // ── SWITCH ───────────────────────────────────────────────────────────────
    private void drawSWITCH(Graphics2D g2) {
        Color onC = new Color(40, 210, 100), offC = new Color(85, 85, 100);
        Color bg  = switchOn ? new Color(18, 55, 32) : new Color(36, 36, 50);
        RoundRectangle2D body = new RoundRectangle2D.Double(x, y, W, H, 22, 22);
        g2.setColor(bg); g2.fill(body);
        g2.setColor(switchOn ? onC : offC); g2.setStroke(new BasicStroke(2f)); g2.draw(body);
        int kx = switchOn ? x+W-34 : x+6;
        g2.setColor(switchOn ? onC : new Color(110,110,130));
        g2.fillOval(kx, y+H/2-14, 28, 28);
        g2.setFont(GATE_FONT);
        g2.setColor(switchOn ? onC : new Color(130,130,150));
        String st = switchOn ? "ON" : "OFF";
        int tw = g2.getFontMetrics().stringWidth(st);
        g2.drawString(st, x+(W-tw)/2, y+H/2+6);
    }

    // ── LED ──────────────────────────────────────────────────────────────────
    private void drawLED(Graphics2D g2) {
        int cx = x+W/2, cy = y+H/2, r = 26;
        if (lit) {
            for (int i = 4; i >= 1; i--) {
                g2.setColor(new Color(50, 220, 70, 30*i));
                g2.fillOval(cx-r-i*6, cy-r-i*6, (r+i*6)*2, (r+i*6)*2);
            }
        }
        g2.setColor(lit ? new Color(40,200,60) : new Color(36,36,50));
        g2.fillOval(cx-r, cy-r, r*2, r*2);
        g2.setColor(lit ? new Color(90,255,110) : new Color(70,150,75));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawOval(cx-r, cy-r, r*2, r*2);
        g2.setColor(lit ? new Color(190,255,200,100) : new Color(100,100,120,60));
        g2.fillOval(cx-r/2, cy-r*2/3, r, r/2);
        g2.setFont(GATE_FONT);
        g2.setColor(lit ? new Color(90,255,110) : new Color(110,110,140));
        String lbl = lit ? "ON" : "LED";
        g2.drawString(lbl, cx - g2.getFontMetrics().stringWidth(lbl)/2, cy+6);
    }

    private void fillAndStroke(Graphics2D g2, Path2D p, Color col) {
        g2.setColor(new Color(30,30,44)); g2.fill(p);
        g2.setColor(col); g2.setStroke(new BasicStroke(2f)); g2.draw(p);
    }

    private void centreText(Graphics2D g2, String text, Color col) {
        g2.setFont(GATE_FONT); g2.setColor(col);
        int tw = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, x+(W-tw)/2, y+H/2+5);
    }
}