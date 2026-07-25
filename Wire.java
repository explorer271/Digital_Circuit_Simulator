import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.io.*;



class Wire implements Serializable {
    final Pin from, to;   // from = output pin,  to = input pin
    boolean active = false;

    Wire(Pin from, Pin to) { this.from = from; this.to = to; }
}
