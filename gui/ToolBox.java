package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.SpinnerNumberModel;

public class ToolBox extends JToolBar implements ActionListener {

	private static final long serialVersionUID = 1L;

	private boolean fill;
	private DrawingController c;
	private ButtonGroup buttons;
	private JToggleButton select;
	private JToggleButton line;
	private JToggleButton rectangle;
	private JToggleButton circle;
	private JToggleButton text;

	private JButton colorbutton;

	private JCheckBox fillCheckBox;
	private JSpinner fontSpinner;

	public Color color;

	public ToolBox(DrawingController c) {
		super("Tools", VERTICAL);
		this.c = c;
		color = Color.BLACK;

		select = new JToggleButton(new ImageIcon("img/cursor.png"));
		select.setToolTipText("Select and move shapes");
		line = new JToggleButton(new ImageIcon("img/line.png"));
		line.setToolTipText("Draw lines");
		rectangle = new JToggleButton(new ImageIcon("img/rectangle.png"));
		rectangle.setToolTipText("Draw squares and rectangles");
		circle = new JToggleButton(new ImageIcon("img/circle.png"));
		circle.setToolTipText("Draw circles and ellipses");
		text = new JToggleButton(new ImageIcon("img/text.png"));
		text.setToolTipText("Create text");

		colorbutton = new JButton("");
		colorbutton.setPreferredSize(new Dimension(44, 44));
		colorbutton.setMaximumSize(new Dimension(44, 44));
		colorbutton.setBackground(Color.BLACK);
		colorbutton.setForeground(Color.BLACK);

		colorbutton.setToolTipText("Click to change drawing color");

		fillCheckBox = new JCheckBox();
		fillCheckBox.setEnabled(false);
		line.setSelected(true);
		fillCheckBox.addActionListener(event -> {
			if (c.getTool()==Tool.SELECT) c.fill(fillCheckBox.isSelected());
			else fill = fillCheckBox.isSelected();
		});

		fontSpinner = new JSpinner(new SpinnerNumberModel(12, 6, 96, 1));
		fontSpinner.setPreferredSize(new Dimension(0, 20));
		fontSpinner.setMaximumSize(new Dimension(0, 20));
		fontSpinner.setMinimumSize(new Dimension(0, 20));

		select.addActionListener(this);
		line.addActionListener(this);
		rectangle.addActionListener(this);
		circle.addActionListener(this);
		colorbutton.addActionListener(this);
		text.addActionListener(this);

		add(Box.createRigidArea(new Dimension(10, 10)));
		add(new JLabel("Tools"));
		add(Box.createRigidArea(new Dimension(10, 10)));
		add(select);
		add(line);
		add(rectangle);
		add(circle);
		add(text);
		add(Box.createRigidArea(new Dimension(10, 10)));
		add(new JLabel("Fill"));

		add(fillCheckBox);

		add(Box.createRigidArea(new Dimension(10, 10)));
		add(new JLabel("Color"));
		add(Box.createRigidArea(new Dimension(10, 10)));
		add(colorbutton);

		add(Box.createRigidArea(new Dimension(10, 10)));
		add(new JLabel("Font"));
		add(Box.createRigidArea(new Dimension(10, 10)));

		JPanel jp = new JPanel(new BorderLayout());
		jp.add(fontSpinner, BorderLayout.NORTH);
		add(jp);

		buttons = new ButtonGroup();
		buttons.add(select);
		buttons.add(line);
		buttons.add(circle);
		buttons.add(rectangle);
		buttons.add(text);

	}

	/**
	 * Changes the active tool when a button is pressed.
	 */
	public void actionPerformed(ActionEvent e) {
		Object source = e.getSource();

		if (source.equals(select)) {
			c.setTool(Tool.SELECT);
		}
		else if (!source.equals(colorbutton)) {
			c.getSelection().clear();
			c.getDrawing().repaint();
		}

		if (source.equals(circle)) c.setTool(Tool.CIRCLE);
		if (source.equals(line)) c.setTool(Tool.LINE);
		if (source.equals(rectangle)) c.setTool(Tool.RECTANGLE);
		if (source.equals(text)) c.setTool(Tool.TEXT);
		if (source.equals(colorbutton)) {
			Color selected = JColorChooser.showDialog(this, "Color", color);
			if (selected != null) {
				setColor(selected);
				c.colorSelectedShapes(selected);
			}
		}
		syncFill();
	}

	void syncFill() {
		if (c.getTool()==Tool.SELECT) select.setSelected(true);
		boolean enabled = c.getTool()==Tool.CIRCLE || c.getTool()==Tool.RECTANGLE;
		boolean value = fill;
		if (c.getTool()==Tool.SELECT) {
			value = true;
			for (int index : c.getSelection()) {
				var shape = c.model().get(index);
				if (shape.fillable()) {
					enabled = true;
					value &= shape.filled();
				}
			}
		}
		fillCheckBox.setEnabled(enabled);
		fillCheckBox.setSelected(enabled && value);
	}

	public Color getColor() {
		return color;
	}

	public boolean getFill() {
		return fill;
	}

	public int getFontSize() {
		return (Integer) fontSpinner.getValue();
	}

	public void setColor(Color c) {
		this.color = c;
		colorbutton.setBackground(color);
	}

	public void setFontSize(int size) {
		fontSpinner.setValue(size);
	}
}
