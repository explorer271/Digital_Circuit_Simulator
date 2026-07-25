import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.io.*;


class LogicEngine {

    static String evaluate(List<VisualComponent> components, List<Wire> wires) {

        Map<Pin, Wire> driverOf = new HashMap<>();
        for (Wire w : wires) driverOf.put(w.to, w);

        Map<VisualComponent, Set<VisualComponent>> fanout = new LinkedHashMap<>();
        Map<VisualComponent, Integer>              inDeg  = new LinkedHashMap<>();
        for (VisualComponent c : components) {
            fanout.put(c, new LinkedHashSet<>());
            inDeg.put(c, 0);
        }
        for (Wire w : wires) {
            VisualComponent src = w.from.parent;
            VisualComponent dst = w.to.parent;
            if (fanout.get(src).add(dst))
                inDeg.put(dst, inDeg.get(dst) + 1);
        }

        Queue<VisualComponent> queue = new ArrayDeque<>();
        for (VisualComponent c : components)
            if (inDeg.get(c) == 0) queue.add(c);

        List<VisualComponent> order = new ArrayList<>();
        while (!queue.isEmpty()) {
            VisualComponent cur = queue.poll();
            order.add(cur);
            for (VisualComponent nxt : fanout.get(cur)) {
                int d = inDeg.get(nxt) - 1;
                inDeg.put(nxt, d);
                if (d == 0) queue.add(nxt);
            }
        }
        if (order.size() != components.size())
            return "Cycle detected — cannot simulate.";

        for (VisualComponent c : order) {
            switch (c.type) {
                case "SWITCH":
                    c.signalValue = c.switchOn;
                    break;
                case "LED": {
                    boolean val = false;
                    List<Pin> ins = c.inputPins();
                    if (!ins.isEmpty()) {
                        Wire dw = driverOf.get(ins.get(0));

if (dw == null) {
    val = false; 
} else {
    val = dw.from.parent.signalValue;
}
                    }
                    c.lit = val;
                    c.signalValue = val;
                    break;
                }
                default: {
                    List<Boolean> vals = new ArrayList<>();
                    for (Pin ip : c.inputPins()) {
                        Wire dw = driverOf.get(ip);
                        vals.add(dw != null && dw.from.parent.signalValue);
                    }
                    c.signalValue = gate(c.type, vals);
                }
            }
        }

        for (Wire w : wires)
            w.active = w.from.parent.signalValue;

        return null;
    }

    private static boolean gate(String type, List<Boolean> in) {
        boolean a = !in.isEmpty() && in.get(0);
        boolean b = in.size() > 1  && in.get(1);
        switch (type) {
            case "AND":  return a && b;
            case "OR":   return a || b;
            case "NOT":  return !a;
            case "XOR":  return a ^ b;
            case "NAND": return !(a && b);
            case "NOR":  return !(a || b);
            default:     return false;
        }
    }


    static boolean[][] truthTable(List<VisualComponent> components, List<Wire> wires,
                                  List<String> switchLabels, List<String> ledLabels,
                                  String[] errorOut) {
        List<VisualComponent> switches = new ArrayList<>();
        List<VisualComponent> leds     = new ArrayList<>();
        for (VisualComponent c : components) {
            if (c.type.equals("SWITCH")) switches.add(c);
            if (c.type.equals("LED"))    leds.add(c);
        }
        if (switches.isEmpty()) { errorOut[0] = "No SWITCH inputs in circuit."; return null; }
        if (leds.isEmpty())     { errorOut[0] = "No LED outputs in circuit.";   return null; }
        if (switches.size() > 8){ errorOut[0] = "Too many switches (max 8).";   return null; }

        switchLabels.clear(); for (VisualComponent s : switches) switchLabels.add(s.label);
        ledLabels.clear();    for (VisualComponent l : leds)     ledLabels.add(l.label);
        boolean[] origStates = new boolean[switches.size()];
        for (int i = 0; i < switches.size(); i++) origStates[i] = switches.get(i).switchOn;

        int rows = 1 << switches.size();
        boolean[][] table = new boolean[rows][switches.size() + leds.size()];

        for (int row = 0; row < rows; row++) {
            for (int s = 0; s < switches.size(); s++)
                switches.get(s).switchOn = ((row >> (switches.size()-1-s)) & 1) == 1;

            String err = evaluate(components, wires);
            if (err != null) {
                for (int i = 0; i < switches.size(); i++) switches.get(i).switchOn = origStates[i];
                errorOut[0] = err;
                return null;
            }

            for (int s = 0; s < switches.size(); s++)
                table[row][s] = switches.get(s).switchOn;
            for (int l = 0; l < leds.size(); l++)
                table[row][switches.size()+l] = leds.get(l).lit;
        }

        for (int i = 0; i < switches.size(); i++) switches.get(i).switchOn = origStates[i];
        evaluate(components, wires); 

        return table;
    }
}
