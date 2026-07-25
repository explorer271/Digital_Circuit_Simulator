import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.io.*;


class CanvasPanel extends JPanel {

    final CircuitUI       frame;
    List<VisualComponent> components  = new ArrayList<>();
    List<Wire>            wires       = new ArrayList<>();
    String                currentTool = null;
    Pin                   selectedPin = null;

    private VisualComponent dragTarget;
    private int             dragOffX, dragOffY;
    private Point           mousePos = new Point();

    private static final int GRID = 20;
    private int compSerial = 0;

    CanvasPanel(CircuitUI frame) {
        this.frame = frame;
        setBackground(CircuitUI.BG_CANVAS);

        addMouseListener(new MouseAdapter() {

            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) { showContextMenu(e); return; }
                for (int i = components.size()-1; i >= 0; i--) {
                    VisualComponent vc = components.get(i);
                    if (vc.hitBody(e.getX(), e.getY())) {
                        dragTarget = vc;
                        dragOffX = e.getX() - vc.x;
                        dragOffY = e.getY() - vc.y;
                        return;
                    }
                }
            }

            @Override public void mouseReleased(MouseEvent e) { dragTarget = null; }

            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) return;

if (currentTool != null) {
    int gx = snap(e.getX() - 55);
    int gy = snap(e.getY() - 35);


    components.add(new VisualComponent(currentTool, gx, gy, ++compSerial));
    currentTool = null;
    frame.currentTool = null;
    frame.setStatus("Placed component. Tool auto-deselected.");
    repaint();
    return;
}

                for (int i = components.size()-1; i >= 0; i--) {
                    VisualComponent vc = components.get(i);
                    if (vc.type.equals("SWITCH") && vc.hitBody(e.getX(), e.getY())) {
                        vc.switchOn = !vc.switchOn;
                        frame.setStatus(vc.label + " → " + (vc.switchOn ? "ON" : "OFF")
                                + "  —  click ▶ Simulate to propagate.");
                        repaint();
                        return;
                    }
                }

                handlePinClick(e.getX(), e.getY());
                repaint();
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                mousePos = e.getPoint();
                if (dragTarget != null) {
                    dragTarget.x = snap(e.getX() - dragOffX);
                    dragTarget.y = snap(e.getY() - dragOffY);
                    repaint();
                }
            }
            @Override public void mouseMoved(MouseEvent e) {
                mousePos = e.getPoint();
                if (selectedPin != null) repaint();
            }
        });


    }

void saveToFile(String filename) {
    try {
        ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(filename));
        out.writeObject(components);
        out.writeObject(wires);
        out.close();
        frame.setStatus("Saved successfully.");
    } catch (Exception e) {
        frame.setStatus("Save failed: " + e.getMessage());
    }
}

void loadFromFile(String filename) {
    try {
        ObjectInputStream in = new ObjectInputStream(new FileInputStream(filename));
        components = (List<VisualComponent>) in.readObject();
        wires = (List<Wire>) in.readObject();
        in.close();
        repaint();
        frame.setStatus("Loaded successfully.");
    } catch (Exception e) {
        frame.setStatus("Load failed: " + e.getMessage());
    }
}

    private int snap(int v) { return Math.max(0, (v / GRID) * GRID); }
    void setCurrentTool(String t) { this.currentTool = t; }

    void clearAll() {
        components.clear(); wires.clear(); selectedPin = null; compSerial = 0; repaint();
    }

    String simulate() {
        for (Wire w : wires) w.active = false;
        for (VisualComponent c : components) { c.lit = false; c.signalValue = false; }
        String err = LogicEngine.evaluate(components, wires);
        repaint();
        return err;
    }

    void showTruthTable() {
        List<String> switchLabels = new ArrayList<>();
        List<String> ledLabels    = new ArrayList<>();
        String[] errOut = {null};

        boolean[][] table = LogicEngine.truthTable(
                components, wires, switchLabels, ledLabels, errOut);

        if (table == null) {
            JOptionPane.showMessageDialog(this, errOut[0],
                    "Truth Table Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        repaint(); 

        int nSwitches = switchLabels.size();
        int nLeds     = ledLabels.size();
        String[] headers = new String[nSwitches + nLeds];
        for (int i = 0; i < nSwitches; i++) headers[i]            = switchLabels.get(i) + " ▶";
        for (int i = 0; i < nLeds;     i++) headers[nSwitches+i]  = "◀ " + ledLabels.get(i);

        String[][] data = new String[table.length][headers.length];
        for (int r = 0; r < table.length; r++)
            for (int c = 0; c < headers.length; c++)
                data[r][c] = table[r][c] ? "1" : "0";

        DefaultTableModel model = new DefaultTableModel(data, headers) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable jt = new JTable(model);
        jt.setFont(new Font("Monospaced", Font.BOLD, 17));
        jt.setRowHeight(32);
        jt.getTableHeader().setFont(new Font("Monospaced", Font.BOLD, 14));
        jt.setBackground(new Color(28, 28, 40));
        jt.setForeground(new Color(200, 210, 255));
        jt.getTableHeader().setBackground(new Color(38, 38, 58));
        jt.getTableHeader().setForeground(new Color(150, 200, 255));
        jt.setGridColor(new Color(55, 55, 75));
        jt.setSelectionBackground(new Color(60, 80, 140));
        jt.setShowHorizontalLines(true);
        jt.setIntercellSpacing(new Dimension(1, 1));

        final int ns = nSwitches;
        jt.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setHorizontalAlignment(CENTER);
                boolean one = "1".equals(v);
                if (c >= ns) {
                    setBackground(one ? new Color(15, 70, 25) : new Color(70, 15, 15));
                    setForeground(one ? new Color(80, 255, 100) : new Color(255, 80, 80));
                    setText(one ? "1  ✔" : "0");
                } else {
                    setBackground(new Color(28, 28, 40));
                    setForeground(new Color(200, 210, 255));
                    setText((String) v);
                }
                return this;
            }
        });

        JScrollPane scroll = new JScrollPane(jt);
        scroll.setPreferredSize(new Dimension(
                Math.min(1000, (nSwitches + nLeds) * 130 + 40),
                Math.min(640,  table.length * 33 + 60)));
        scroll.getViewport().setBackground(new Color(28, 28, 40));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(60, 60, 90)));

        JDialog dlg = new JDialog(frame, "Truth Table", true);
        dlg.setLayout(new BorderLayout(8, 8));
        dlg.getContentPane().setBackground(new Color(20, 20, 30));

        JLabel title = new JLabel("  Truth Table  —  "
                + nSwitches + " input" + (nSwitches>1?"s":"") + "  ×  "
                + nLeds + " output" + (nLeds>1?"s":"") + "  =  "
                + table.length + " rows");
        title.setFont(new Font("Monospaced", Font.BOLD, 14));
        title.setForeground(new Color(140, 180, 255));
        title.setBorder(new EmptyBorder(10, 10, 6, 10));
        dlg.add(title, BorderLayout.NORTH);
        dlg.add(scroll, BorderLayout.CENTER);

        JButton close = new JButton("Close");
        close.setFont(new Font("Monospaced", Font.BOLD, 13));
        close.addActionListener(ev -> dlg.dispose());
        JPanel bp = new JPanel();
        bp.setBackground(new Color(20, 20, 30));
        bp.add(close);
        dlg.add(bp, BorderLayout.SOUTH);

        dlg.pack();
        dlg.setLocationRelativeTo(frame);
        dlg.setVisible(true);
    }

    private void handlePinClick(int mx, int my) {
        for (VisualComponent comp : components) {
            for (Pin pin : comp.pins) {
                if (!pin.contains(mx, my)) continue;

                if (selectedPin == null) {
                    selectedPin = pin;
                    String kind = pin.isInput ? "input (yellow)" : "output (cyan)";
                    frame.setStatus("Selected " + kind + " pin on " + comp.label
                            + "  —  now click the second pin.");
                } else {
                    if (selectedPin == pin) { selectedPin = null; repaint(); return; }

                    Pin from = null, to = null;
                    if (!selectedPin.isInput && pin.isInput) {
                        from = selectedPin; to = pin;
                    } else if (selectedPin.isInput && !pin.isInput) {
                        from = pin; to = selectedPin;
                    } else {
                        frame.setStatus("Invalid: connect an output pin (cyan) to an input pin (yellow).");
                        selectedPin = null; repaint(); return;
                    }

        if (!from.isInput && !to.isInput) {
    frame.setStatus("Cannot connect output to output.");
    selectedPin = null;
    repaint();
    return;
}
                    if (from.parent == to.parent) {
                        frame.setStatus("Cannot connect a component to itself.");
                        selectedPin = null; repaint(); return;
                    }
                    boolean dup = false;
                    for (Wire w : wires) if (w.from == from && w.to == to) { dup = true; break; }
                    if (dup) {
                        frame.setStatus("Wire already exists.");
                    } else {

for (Wire w : wires) {
    if (w.to == to) {
        frame.setStatus("Short circuit: input already has a connection.");
        selectedPin = null;
        repaint();
        return;
    }
}

wires.add(new Wire(from, to));
frame.setStatus("✔ Wire: " + from.parent.label + " → " + to.parent.label);



                        frame.setStatus("✔  Wire: " + from.parent.label + " → " + to.parent.label
                                + "  —  click ▶ Simulate to update.");
                    }
                    selectedPin = null;
                }
                repaint(); return;
            }
        }
        if (selectedPin != null) {
            selectedPin = null;
            frame.setStatus("Pin selection cancelled.");
            repaint();
        }
    }

    private void showContextMenu(MouseEvent e) {
        VisualComponent target = null;
        for (int i = components.size()-1; i >= 0; i--)
            if (components.get(i).hitBody(e.getX(), e.getY()))
            { target = components.get(i); break; }

        Wire targetWire = hitWire(e.getX(), e.getY());

        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(new Color(38, 38, 52));
        menu.setBorder(BorderFactory.createLineBorder(new Color(65, 65, 85)));

        if (target != null) {
            final VisualComponent t = target;
            JMenuItem del = menuItem("Delete  " + t.label, new Color(255, 95, 95));
            del.addActionListener(ev -> {
                wires.removeIf(w -> w.from.parent == t || w.to.parent == t);
                components.remove(t);
                repaint();
                frame.setStatus("Deleted " + t.label + ".");
            });
            menu.add(del);
            menu.addSeparator();
        }
        if (targetWire != null) {
            final Wire tw = targetWire;
            JMenuItem dw = menuItem("Delete wire  "
                    + tw.from.parent.label + " → " + tw.to.parent.label, new Color(210,155,60));
            dw.addActionListener(ev -> { wires.remove(tw); repaint(); });
            menu.add(dw);
        } else if (!wires.isEmpty()) {
            JMenuItem dw = menuItem("Delete Last Wire", new Color(210, 155, 60));
            dw.addActionListener(ev -> { if (!wires.isEmpty()) { wires.remove(wires.size()-1); repaint(); } });
            menu.add(dw);
        }
        if (menu.getComponentCount() > 0)
            menu.show(this, e.getX(), e.getY());
    }

    private Wire hitWire(int mx, int my) {
        for (Wire w : wires) {
            Point p1 = w.from.getAbsLocation();
            Point p2 = w.to.getAbsLocation();
            int mid = (p1.x + p2.x) / 2;
            if (nearSeg(mx,my, p1.x,p1.y, mid,p1.y)) return w;
            if (nearSeg(mx,my, mid,p1.y,  mid,p2.y)) return w;
            if (nearSeg(mx,my, mid,p2.y,  p2.x,p2.y)) return w;
        }
        return null;
    }

    private boolean nearSeg(int px, int py, int x1, int y1, int x2, int y2) {
        int dx = x2-x1, dy = y2-y1;
        if (dx == 0 && dy == 0) return false;
        double t = Math.max(0, Math.min(1,
                ((px-x1)*(double)dx + (py-y1)*(double)dy) / (dx*dx + dy*dy)));
        return Math.hypot(px-(x1+t*dx), py-(y1+t*dy)) <= 7;
    }

    private JMenuItem menuItem(String text, Color col) {
        JMenuItem item = new JMenuItem(text);
        item.setForeground(col);
        item.setBackground(new Color(38, 38, 52));
        item.setFont(new Font("Monospaced", Font.PLAIN, 13));
        return item;
    }
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,      RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        paintGrid(g2);
        paintWires(g2);
        for (VisualComponent vc : components) vc.draw(g2, selectedPin);
        paintPinSelection(g2);
        paintWirePreview(g2);
    }

    private void paintGrid(Graphics2D g2) {
        g2.setColor(CircuitUI.GRID_COLOR);
        for (int x = 0; x < getWidth();  x += GRID)
            for (int y = 0; y < getHeight(); y += GRID)
                g2.fillRect(x, y, 1, 1);
    }

    private void paintWires(Graphics2D g2) {
        for (Wire w : wires) {
            Point p1 = w.from.getAbsLocation();
            Point p2 = w.to.getAbsLocation();

            if (w.active) {
                g2.setColor(new Color(55, 220, 85, 45));
                g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                drawL(g2, p1, p2);
            }
            g2.setColor(w.active ? new Color(55, 220, 85) : new Color(30, 120, 55));
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            drawL(g2, p1, p2);

            int mx = (p1.x + p2.x) / 2;
            g2.fillOval(mx-4, p1.y-4, 8, 8);
            g2.fillOval(mx-4, p2.y-4, 8, 8);
        }
    }

    private void drawL(Graphics2D g2, Point p1, Point p2) {
        int mx = (p1.x + p2.x) / 2;
        g2.drawLine(p1.x, p1.y, mx,   p1.y);
        g2.drawLine(mx,   p1.y, mx,   p2.y);
        g2.drawLine(mx,   p2.y, p2.x, p2.y);
    }

    private void paintPinSelection(Graphics2D g2) {
        if (selectedPin == null) return;
        Point p = selectedPin.getAbsLocation();
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(new Color(255, 80, 80, 220));
        g2.drawOval(p.x-11, p.y-11, 22, 22);
        g2.setColor(new Color(255, 80, 80, 60));
        g2.drawOval(p.x-17, p.y-17, 34, 34);
    }

    private void paintWirePreview(Graphics2D g2) {
        if (selectedPin == null) return;
        Point p1 = selectedPin.getAbsLocation();
        g2.setColor(new Color(200, 200, 80, 160));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{7, 4}, 0));
        g2.drawLine(p1.x, p1.y, mousePos.x, mousePos.y);
    }
}