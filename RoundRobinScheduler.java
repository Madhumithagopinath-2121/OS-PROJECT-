import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.Queue;

public class RoundRobinScheduler extends JFrame {
    private JTextField processField, burstField, arrivalField, quantumField;
    private DefaultTableModel tableModel;
    private JPanel ganttPanel;
    private JLabel avgWTLabel, avgTATLabel;
    private java.util.List<Process> processList = new ArrayList<>();

    // ---------------- PROCESS CLASS ----------------
    static class Process {
        String name;
        int burstTime, arrivalTime;
        int remainingTime, completionTime, turnaroundTime, waitingTime;

        Process(String n, int b, int a) {
            name = n;
            burstTime = b;
            arrivalTime = a;
            remainingTime = b;
        }
    }

    // ---------------- CONSTRUCTOR ----------------
    public RoundRobinScheduler() {
        setTitle("Round Robin Scheduling Simulator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 800);
        setLayout(new BorderLayout(10, 10));

        // ----- INPUT PANEL -----
        JPanel inputPanel = new JPanel(new GridLayout(2, 6, 5, 5));
        inputPanel.setBorder(BorderFactory.createTitledBorder("Add Process"));

        processField = new JTextField();
        burstField = new JTextField();
        arrivalField = new JTextField();
        quantumField = new JTextField();

        JButton addButton = new JButton("Add Process");
        JButton computeButton = new JButton("Compute Schedule");
        JButton clearButton = new JButton("Clear All");

        inputPanel.add(new JLabel("Process Name"));
        inputPanel.add(new JLabel("Burst Time"));
        inputPanel.add(new JLabel("Arrival Time"));
        inputPanel.add(new JLabel("Quantum Time"));
        inputPanel.add(new JLabel(""));
        inputPanel.add(new JLabel(""));

        inputPanel.add(processField);
        inputPanel.add(burstField);
        inputPanel.add(arrivalField);
        inputPanel.add(quantumField);
        inputPanel.add(addButton);
        inputPanel.add(computeButton);

        JPanel clearPanel = new JPanel();
        clearPanel.add(clearButton);

        // ----- TABLE -----
        String[] cols = {"Process", "Burst Time", "Arrival Time", "Completion Time", "Turnaround Time", "Waiting Time"};
        tableModel = new DefaultTableModel(cols, 0);
        JTable table = new JTable(tableModel);
        JScrollPane tableScroll = new JScrollPane(table);

        // ----- GANTT + AVERAGES -----
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        ganttPanel = new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawGanttChart(g);
            }
        };
        ganttPanel.setPreferredSize(new Dimension(950, 200));
        ganttPanel.setBackground(Color.WHITE);
        ganttPanel.setBorder(BorderFactory.createTitledBorder("Gantt Chart"));

        JPanel avgPanel = new JPanel(new FlowLayout());
        avgWTLabel = new JLabel("Average Waiting Time: -");
        avgTATLabel = new JLabel("Average Turnaround Time: -");
        avgPanel.add(avgWTLabel);
        avgPanel.add(avgTATLabel);

        bottomPanel.add(ganttPanel, BorderLayout.CENTER);
        bottomPanel.add(avgPanel, BorderLayout.SOUTH);

        add(inputPanel, BorderLayout.NORTH);
        add(tableScroll, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
        add(clearPanel, BorderLayout.WEST);

        // ----- EVENT HANDLERS -----
        addButton.addActionListener(e -> {
            try {
                String name = processField.getText().trim();
                int burst = Integer.parseInt(burstField.getText().trim());
                int arrival = Integer.parseInt(arrivalField.getText().trim());
                if (name.isEmpty()) name = "P" + (processList.size() + 1);
                processList.add(new Process(name, burst, arrival));
                processField.setText("");
                burstField.setText("");
                arrivalField.setText("");
                updateTable();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid input! Enter valid integers.");
            }
        });

        clearButton.addActionListener(e -> {
            processList.clear();
            tableModel.setRowCount(0);
            avgWTLabel.setText("Average Waiting Time: -");
            avgTATLabel.setText("Average Turnaround Time: -");
            ganttSequence.clear();
            ganttDurations.clear();
            ganttPanel.repaint();
        });

        computeButton.addActionListener(e -> computeRoundRobin());
    }

    private void updateTable() {
        tableModel.setRowCount(0);
        for (Process p : processList)
            tableModel.addRow(new Object[]{p.name, p.burstTime, p.arrivalTime, "-", "-", "-"});
    }

    private java.util.List<String> ganttSequence = new ArrayList<>();
    private java.util.List<Integer> ganttDurations = new ArrayList<>();

    // ---------------- ROUND ROBIN LOGIC ----------------
    private void computeRoundRobin() {
        if (processList.isEmpty() || quantumField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please add processes and enter quantum time!");
            return;
        }

        int quantum;
        try {
            quantum = Integer.parseInt(quantumField.getText().trim());
            if (quantum <= 0) throw new NumberFormatException();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Quantum must be a positive integer!");
            return;
        }

        for (Process p : processList) {
            p.remainingTime = p.burstTime;
            p.completionTime = 0;
            p.turnaroundTime = 0;
            p.waitingTime = 0;
        }

        java.util.List<Process> sorted = new ArrayList<>(processList);
        sorted.sort(Comparator.comparingInt(p -> p.arrivalTime));

        Queue<Process> readyQueue = new LinkedList<>();
        int time = 0, idx = 0, completed = 0;
        ganttSequence.clear();
        ganttDurations.clear();

        while (idx < sorted.size() && sorted.get(idx).arrivalTime <= time)
            readyQueue.offer(sorted.get(idx++));

        while (completed < sorted.size()) {
            if (readyQueue.isEmpty()) {
                time = sorted.get(idx).arrivalTime;
                readyQueue.offer(sorted.get(idx++));
                continue;
            }

            Process cur = readyQueue.poll();
            int exec = Math.min(quantum, cur.remainingTime);
            ganttSequence.add(cur.name);
            ganttDurations.add(exec);
            cur.remainingTime -= exec;
            time += exec;

            while (idx < sorted.size() && sorted.get(idx).arrivalTime <= time)
                readyQueue.offer(sorted.get(idx++));

            if (cur.remainingTime > 0)
                readyQueue.offer(cur);
            else {
                cur.completionTime = time;
                completed++;
            }
        }

        double totalWT = 0, totalTAT = 0;
        for (Process p : processList) {
            p.turnaroundTime = p.completionTime - p.arrivalTime;
            p.waitingTime = p.turnaroundTime - p.burstTime;
            totalWT += p.waitingTime;
            totalTAT += p.turnaroundTime;
        }

        avgWTLabel.setText(String.format("Average Waiting Time: %.2f", totalWT / processList.size()));
        avgTATLabel.setText(String.format("Average Turnaround Time: %.2f", totalTAT / processList.size()));

        tableModel.setRowCount(0);
        for (Process p : processList)
            tableModel.addRow(new Object[]{p.name, p.burstTime, p.arrivalTime, p.completionTime, p.turnaroundTime, p.waitingTime});

        ganttPanel.repaint();
    }

    // ---------------- DRAW GANTT CHART ----------------
    private void drawGanttChart(Graphics g) {
        if (ganttSequence.isEmpty()) {
            g.setColor(Color.BLACK);
            g.drawString("No Gantt sequence yet. Add processes and compute.", 20, 40);
            return;
        }

        int startX = 20, startY = 100, unitWidth = 40, height = 40, x = startX, currentTime = 0;
        for (int i = 0; i < ganttSequence.size(); i++) {
            int dur = ganttDurations.get(i);
            int w = dur * unitWidth;
            g.setColor(new Color(173, 216, 230));
            g.fillRect(x, startY, w, height);
            g.setColor(Color.BLACK);
            g.drawRect(x, startY, w, height);
            g.drawString(ganttSequence.get(i), x + w / 3, startY + 25);
            g.drawString(String.valueOf(currentTime), x, startY + 60);
            x += w;
            currentTime += dur;
        }
        g.drawString(String.valueOf(currentTime), x, startY + 60);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RoundRobinScheduler().setVisible(true));
    }
}
