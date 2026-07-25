import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.io.*;

public class CircuitUI extends JFrame {

    static final Color BG_CANVAS  = new Color(22, 22, 30);
    static final Color BG_TOOLBAR = new Color(30, 30, 40);
    static final Color BG_STATUS  = new Color(16, 16, 24);
    static final Color GRID_COLOR = new Color(48, 48, 60);
    static final Color COL_AND    = new Color(30,  160, 255);
    static final Color COL_OR     = new Color(150,  80, 255);
    static final Color COL_NOT    = new Color(255,  90,  90);
    static final Color COL_XOR    = new Color(255, 160,  30);
    static final Color COL_NAND   = new Color(255, 100, 180);
    static final Color COL_NOR    = new Color(100, 220, 200);
    static final Color COL_SWITCH = new Color(50,  210, 110);
    static final Color COL_LED    = new Color(255, 215,  50);

    CanvasPanel canvas;
    private JLabel statusLabel;
    String currentTool = null;

    public CircuitUI() {
        setTitle("Digital Circuit Simulator");
        setSize(1400, 860);
        setMinimumSize(new Dimension(1000, 660));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(BG_CANVAS);

        canvas = new CanvasPanel(this);

        add(buildToolbar(),   BorderLayout.NORTH);
        add(canvas,           BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        setStatus("Select a gate from the toolbar, then click the canvas to place it.");
        setVisible(true);
    }

    // ── Toolbar ──────────────────────────────────────────────────────────────
    private JComponent buildToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        bar.setPreferredSize(new Dimension(1400, 100));
        bar.setBackground(BG_TOOLBAR);
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(55, 55, 75)));

        bar.add(sectionLabel("GATES"));
        bar.add(new ToolButton(this, "AND",  COL_AND));
        bar.add(new ToolButton(this, "OR",   COL_OR));
        bar.add(new ToolButton(this, "NOT",  COL_NOT));
        bar.add(new ToolButton(this, "XOR",  COL_XOR));
        bar.add(new ToolButton(this, "NAND", COL_NAND));
        bar.add(new ToolButton(this, "NOR",  COL_NOR));
        bar.add(divider());

        bar.add(sectionLabel("I/O"));
        bar.add(new ToolButton(this, "SWITCH", COL_SWITCH));
        bar.add(new ToolButton(this, "LED",    COL_LED));
        bar.add(divider());

        bar.add(sectionLabel("ACTIONS"));
        bar.add(actionButton("Clear All",   new Color(200, 55, 55), () -> {
            canvas.clearAll();
            setStatus("Canvas cleared.");
        }));
        bar.add(actionButton("▶  Simulate", new Color(35, 175, 75), () -> {
            String err = canvas.simulate();
            if (err == null) setStatus("Simulation done. Bright green wire = HIGH, dark = LOW.");
            else             setStatus("Simulation error: " + err);
        }));
        bar.add(actionButton("Truth Table", new Color(80, 120, 220), () -> {
            canvas.showTruthTable();
        }));

bar.add(actionButton("Save", new Color(100,180,255), () -> {
    canvas.saveToFile("circuit.dat");
}));

bar.add(actionButton("Load", new Color(180,140,255), () -> {
    canvas.loadFromFile("circuit.dat");
}));

bar.add(actionButton("Check Circuit", new Color(255,120,120), () -> {
    String err = canvas.simulate();
    if (err != null) {
        setStatus("❌ Error: " + err);
    } else {
        setStatus("✅ No short circuit detected.");
    }
}));

JScrollPane scroll = new JScrollPane(bar);
scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
scroll.setBorder(null);
return scroll;
    }

    private JLabel sectionLabel(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(new Color(100, 100, 125));
        l.setFont(new Font("Monospaced", Font.BOLD, 10));
        l.setBorder(new EmptyBorder(0, 6, 0, 4));
        return l;
    }

    private Component divider() {
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 28));
        sep.setForeground(new Color(60, 60, 80));
        JPanel w = new JPanel(new FlowLayout(0, 8, 0));
        w.setOpaque(false);
        w.add(sep);
        return w;
    }

    private JButton actionButton(String label, Color accent, Runnable action) {
        JButton btn = new JButton(label);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Monospaced", Font.BOLD, 13));
        btn.setPreferredSize(new Dimension(135, 36));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(true);
        btn.setBackground(new Color(45, 45, 60));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 1, true),
                new EmptyBorder(3, 10, 3, 10)));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(accent.darker()); }
            public void mouseExited (MouseEvent e) { btn.setBackground(new Color(45, 45, 60)); }
        });
        btn.addActionListener(e -> action.run());
        return btn;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_STATUS);
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(45, 45, 65)));
        bar.setPreferredSize(new Dimension(0, 26));

        statusLabel = new JLabel("  Ready.");
        statusLabel.setForeground(new Color(150, 155, 180));
        statusLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));
        bar.add(statusLabel, BorderLayout.WEST);

        JLabel hint = new JLabel(
                "Right-click = Delete   |   Drag body = Move   |   Click output pin then input pin = Wire   |   Output = CYAN   |   Input = YELLOW  ");
        hint.setForeground(new Color(65, 65, 90));
        hint.setFont(new Font("Monospaced", Font.PLAIN, 11));
        bar.add(hint, BorderLayout.EAST);
        return bar;
    }

    void setStatus(String msg) {
        if (statusLabel != null) statusLabel.setText("  " + msg);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CircuitUI::new);
    }
}
