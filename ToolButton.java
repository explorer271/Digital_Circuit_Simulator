import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.io.*;



class ToolButton extends JButton {
    private final CircuitUI frame;
    private final String    tool;
    private final Color     accent;

    ToolButton(CircuitUI frame, String tool, Color accent) {
        super(tool);
        this.frame = frame; this.tool = tool; this.accent = accent;
        setFont(new Font("Monospaced", Font.BOLD, 12));
        setForeground(accent);
        setPreferredSize(new Dimension(85, 36));
        setFocusPainted(false); setBorderPainted(false); setContentAreaFilled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addActionListener(e -> {
            frame.currentTool = tool.equals(frame.currentTool) ? null : tool;
            frame.canvas.setCurrentTool(frame.currentTool);
            frame.repaint();
            if (frame.currentTool != null)
                frame.setStatus("Placing " + tool + " — click canvas to place. Click tool again to deselect.");
            else
                frame.setStatus("Tool deselected.");
        });
    }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean active = tool.equals(frame.currentTool);
        g2.setColor(active ? accent.darker().darker() : new Color(44, 44, 58));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
        g2.setColor(active ? accent : new Color(70, 70, 90));
        g2.setStroke(new BasicStroke(active ? 2f : 1f));
        g2.drawRoundRect(1, 1, getWidth()-2, getHeight()-2, 8, 8);
        g2.dispose();
        super.paintComponent(g);
    }
}
