package sahayog.ui;

import sahayog.model.User;
import sahayog.service.AiClient;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/** Hotline operator types what the caller says; the AI structures it; then it is saved as a message. */
public class HotlinePanel extends JPanel {
    private final User user;
    private final AiClient ai = new AiClient();

    private final JTextField callerName = new JTextField();
    private final JTextField callerPhone = new JTextField();
    private final JTextArea text = new JTextArea(8, 40);
    private final JButton analyse = new JButton("Analyse");
    private final JButton save = new JButton("Save as report");
    private final JLabel status = Ui.muted(" ");

    private final JLabel category = new JLabel("-");
    private final JLabel urgency = new JLabel("-");
    private final JLabel needs = new JLabel("-");
    private final JLabel place = new JLabel("-");
    private final JLabel people = new JLabel("-");
    private final JLabel words = new JLabel("-");
    private final JLabel warning = new JLabel(" ");

    public HotlinePanel(User user) {
        this.user = user;
        setLayout(new BorderLayout(24, 0));
        Ui.pad(this, 18);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(left(Ui.bold("Caller")));
        form.add(Box.createVerticalStrut(6));
        JPanel callerRow = new JPanel(new GridLayout(1, 2, 10, 0));
        callerName.putClientProperty("JTextField.placeholderText", "Name");
        callerPhone.putClientProperty("JTextField.placeholderText", "Phone");
        callerRow.add(callerName);
        callerRow.add(callerPhone);
        callerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        form.add(left(callerRow));
        form.add(Box.createVerticalStrut(14));
        form.add(left(Ui.bold("What the caller says")));
        form.add(Box.createVerticalStrut(6));
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        JScrollPane sp = new JScrollPane(text);
        form.add(left(sp));
        form.add(Box.createVerticalStrut(10));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(analyse);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(save);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        form.add(left(buttons));
        form.add(Box.createVerticalStrut(8));
        form.add(left(status));

        JPanel result = new JPanel();
        result.setLayout(new BoxLayout(result, BoxLayout.Y_AXIS));
        result.setBackground(Ui.SOFT);
        result.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Ui.LINE),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        result.setPreferredSize(new Dimension(360, 0));
        result.add(left(Ui.bold("What Sahayog understood")));
        result.add(Box.createVerticalStrut(10));
        addResultRow(result, "Type", category);
        addResultRow(result, "Urgency", urgency);
        addResultRow(result, "Needs", needs);
        addResultRow(result, "Place", place);
        addResultRow(result, "People", people);
        addResultRow(result, "Key words", words);
        warning.setForeground(Ui.CRITICAL);
        result.add(left(warning));
        result.add(Box.createVerticalGlue());
        result.add(left(Ui.muted("<html>The model runs on the website (/api/classify),<br>so the desk and the website always agree.</html>")));

        add(form, BorderLayout.CENTER);
        add(result, BorderLayout.EAST);

        analyse.addActionListener(e -> runAnalyse());
        save.addActionListener(e -> runSave());
    }

    private void addResultRow(JPanel panel, String name, JLabel value) {
        panel.add(left(Ui.muted(name)));
        panel.add(left(value));
        panel.add(Box.createVerticalStrut(8));
    }

    private <T extends javax.swing.JComponent> T left(T c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    private boolean textOk() {
        if (text.getText().trim().length() < 5) {
            status.setText("Type at least a few words first.");
            return false;
        }
        return true;
    }

    /** HTTP calls run in a SwingWorker so the window does not freeze while waiting. */
    private void runAnalyse() {
        if (!textOk()) return;
        analyse.setEnabled(false);
        status.setText("Analysing...");
        new SwingWorker<AiClient.Analysis, Void>() {
            @Override
            protected AiClient.Analysis doInBackground() throws Exception {
                return ai.classify(text.getText().trim());
            }

            @Override
            protected void done() {
                analyse.setEnabled(true);
                try {
                    show(get());
                    status.setText("Check the result, then save.");
                } catch (Exception ex) {
                    status.setText("Could not reach the website: " + rootMessage(ex));
                }
            }
        }.execute();
    }

    private void runSave() {
        if (!textOk()) return;
        save.setEnabled(false);
        status.setText("Saving...");
        new SwingWorker<AiClient.HotlineResult, Void>() {
            @Override
            protected AiClient.HotlineResult doInBackground() throws Exception {
                return ai.submitHotline(text.getText().trim(), callerName.getText().trim(), callerPhone.getText().trim(), user.getId());
            }

            @Override
            protected void done() {
                save.setEnabled(true);
                try {
                    AiClient.HotlineResult r = get();
                    show(r.analysis);
                    status.setText(r.reference + (r.merged ? " - added to an existing report (duplicate)." : " saved.")
                            + " Trust " + r.trust_score + ". It is now in the queue.");
                    text.setText("");
                    callerName.setText("");
                    callerPhone.setText("");
                } catch (Exception ex) {
                    status.setText("Not saved: " + rootMessage(ex));
                }
            }
        }.execute();
    }

    private void show(AiClient.Analysis a) {
        category.setText(Ui.label(a.category) + "  (" + Math.round(a.confidence * 100) + "% sure)");
        urgency.setText(Ui.label(a.urgency));
        urgency.setForeground(Ui.urgencyColour(sahayog.model.Urgency.fromDb(a.urgency)));
        needs.setText(a.needs == null || a.needs.isEmpty() ? "none found" : String.join(", ", a.needs));
        place.setText(a.place == null ? "not found - ask the caller" : a.place.name + ", " + a.place.district);
        people.setText(a.people_count == null ? "not mentioned" : String.valueOf(a.people_count));
        words.setText(a.top_words == null || a.top_words.isEmpty() ? "-" : String.join(", ", a.top_words.keySet()));
        warning.setText(a.scam_reasons != null && !a.scam_reasons.isEmpty() ? "Warning: " + String.join(", ", a.scam_reasons) : " ");
    }

    private String rootMessage(Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) t = t.getCause();
        return t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
    }
}
