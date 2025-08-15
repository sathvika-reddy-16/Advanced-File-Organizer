import javax.swing.*;
import javax.swing.filechooser.FileSystemView;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class FileOrganizerGUI extends JFrame {

    private JTextField folderPathField;
    private JTextArea logArea;
    private JButton browseButton, organizeButton, organizeSelectedButton, undoSelectedButton;
    private JProgressBar progressBar;
    private File selectedFolder;
    private Map<File, Path> movedFilesMap = new HashMap<>();
    private java.util.List<File> lastMovedFiles = new ArrayList<>();

    public FileOrganizerGUI() {
        setTitle("🌟 Advanced File Organizer 🌟");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Top Panel
        JPanel topPanel = new JPanel(new FlowLayout());
        topPanel.setBackground(new Color(230, 240, 255));
        folderPathField = new JTextField(50);
        folderPathField.setEditable(false);
        folderPathField.setFont(new Font("Arial", Font.BOLD, 16));
        browseButton = new JButton("📂 Browse Folder");
        styleButton(browseButton, new Color(30, 144, 255), Color.WHITE, 20);
        topPanel.add(new JLabel("Select Folder: "));
        topPanel.add(folderPathField);
        topPanel.add(browseButton);
        add(topPanel, BorderLayout.NORTH);

        // Center Panel
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.BOLD, 16));
        logArea.setBackground(new Color(245, 245, 255));
        logArea.setForeground(new Color(25, 25, 112));
        JScrollPane scrollPane = new JScrollPane(logArea);
        add(scrollPane, BorderLayout.CENTER);

        // Bottom Panel
        JPanel bottomPanel = new JPanel(new FlowLayout());
        bottomPanel.setBackground(new Color(230, 240, 255));
        organizeButton = new JButton("Organize All Files");
        organizeSelectedButton = new JButton("Organize Selected Files");
        undoSelectedButton = new JButton("Undo Selected Files");

        styleButton(organizeButton, new Color(30, 144, 255), Color.WHITE, 20);
        styleButton(organizeSelectedButton, new Color(34, 139, 34), Color.WHITE, 20);
        styleButton(undoSelectedButton, new Color(220, 20, 60), Color.WHITE, 20);

        bottomPanel.add(organizeButton);
        bottomPanel.add(organizeSelectedButton);
        bottomPanel.add(undoSelectedButton);

        progressBar = new JProgressBar();
        progressBar.setPreferredSize(new Dimension(950, 25));
        progressBar.setStringPainted(true);
        bottomPanel.add(progressBar);

        add(bottomPanel, BorderLayout.SOUTH);

        // Actions
        browseButton.addActionListener(this::browseFolder);
        organizeButton.addActionListener(e -> organizeFiles(null));
        organizeSelectedButton.addActionListener(this::organizeSelectedFiles);
        undoSelectedButton.addActionListener(this::undoSelectedFiles);

        setVisible(true);
    }

    private void styleButton(JButton button, Color bg, Color fg, int size) {
        button.setFont(new Font("Arial", Font.BOLD, size));
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createLineBorder(bg.darker()));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) { button.setBackground(bg.brighter()); }
            public void mouseExited(java.awt.event.MouseEvent evt) { button.setBackground(bg); }
        });
    }

    private void browseFolder(ActionEvent e) {
        JFileChooser chooser = new JFileChooser(FileSystemView.getFileSystemView().getHomeDirectory());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int returnVal = chooser.showOpenDialog(this);
        if (returnVal == JFileChooser.APPROVE_OPTION) {
            selectedFolder = chooser.getSelectedFile();
            folderPathField.setText(selectedFolder.getAbsolutePath());
            updateFileCount();
        }
    }

    private void updateFileCount() {
        if (selectedFolder == null) return;
        File[] files = selectedFolder.listFiles(File::isFile);
        appendLog("Total files in folder: " + (files == null ? 0 : files.length), new Color(0, 0, 128));
    }

    private void organizeSelectedFiles(ActionEvent e) {
        if (selectedFolder == null) return;

        File[] files = selectedFolder.listFiles(File::isFile);
        if (files == null || files.length == 0) {
            appendLog("No files available for selection!", Color.RED);
            return;
        }

        JList<File> fileList = new JList<>(files);
        fileList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane scrollPane = new JScrollPane(fileList);
        scrollPane.setPreferredSize(new Dimension(400, 300));

        int option = JOptionPane.showConfirmDialog(this, scrollPane, "Select files to organize", JOptionPane.OK_CANCEL_OPTION);
        if (option != JOptionPane.OK_OPTION) return;

        java.util.List<File> selectedFiles = new ArrayList<>();
        for (Object obj : fileList.getSelectedValues()) {
            selectedFiles.add((File) obj);
        }

        organizeFiles(selectedFiles);
    }

    private void organizeFiles(java.util.List<File> specificFiles) {
        if (selectedFolder == null) return;

        new Thread(() -> {
            try {
                lastMovedFiles.clear();
                movedFilesMap.clear();

                File[] files = selectedFolder.listFiles();
                if (files == null || files.length == 0) {
                    appendLog("No files to organize!", Color.RED);
                    return;
                }

                progressBar.setMaximum(files.length);
                progressBar.setValue(0);
                int progress = 0;

                for (File file : files) {
                    if (file.isDirectory()) continue;
                    if (specificFiles != null && !specificFiles.contains(file)) continue;

                    String ext = getFileExtension(file);
                    if (ext.equals("java") || ext.equals("class")) continue;

                    String targetFolderName = getTargetFolder(ext) + "_" + new SimpleDateFormat("yyyy-MM-dd").format(new Date());
                    File targetFolder = new File(selectedFolder, targetFolderName);
                    if (!targetFolder.exists()) targetFolder.mkdirs();

                    Path targetPath = new File(targetFolder, file.getName()).toPath();
                    Files.move(file.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);

                    appendLog("✅ " + file.getName() + " -> " + targetFolderName, new Color(0, 128, 255));
                    movedFilesMap.put(file, targetPath);
                    lastMovedFiles.add(file);

                    progress++;
                    progressBar.setValue(progress);
                    try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                }

                appendLog("Files organized successfully! Total moved: " + lastMovedFiles.size(), new Color(34, 139, 34));

            } catch (IOException ex) {
                appendLog("Error organizing files: " + ex.getMessage(), Color.RED);
            }
        }).start();
    }

    private void undoSelectedFiles(ActionEvent e) {
        if (movedFilesMap.isEmpty()) {
            appendLog("No files to undo!", Color.RED);
            return;
        }

        File[] movedFilesArray = lastMovedFiles.toArray(new File[0]);
        JList<File> fileJList = new JList<>(movedFilesArray);
        fileJList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane scrollPane = new JScrollPane(fileJList);
        scrollPane.setPreferredSize(new Dimension(400, 300));

        int option = JOptionPane.showConfirmDialog(this, scrollPane, "Select files to undo", JOptionPane.OK_CANCEL_OPTION);
        if (option != JOptionPane.OK_OPTION) return;

        java.util.List<File> selectedFiles = new ArrayList<>();
        for (Object obj : fileJList.getSelectedValues()) {
            selectedFiles.add((File) obj);
        }

        for (File f : selectedFiles) {
            Path targetPath = movedFilesMap.get(f);
            if (targetPath != null) {
                try {
                    Files.move(targetPath, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    appendLog("↩ " + f.getName() + " -> Undo completed", new Color(255, 140, 0));
                    movedFilesMap.remove(f);
                    lastMovedFiles.remove(f);
                } catch (IOException ex) {
                    appendLog("Failed to undo " + f.getName(), Color.RED);
                }
            }
        }
    }

    private void appendLog(String message, Color color) {
        logArea.setForeground(color);
        logArea.append(message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private String getFileExtension(File file) {
        String name = file.getName();
        int lastDot = name.lastIndexOf('.');
        if (lastDot == -1) return "";
        return name.substring(lastDot + 1).toLowerCase();
    }

    private String getTargetFolder(String ext) {
        switch (ext) {
            case "jpg": case "jpeg": case "png": case "gif": case "bmp": return "Images";
            case "mp3": case "wav": case "aac": return "Music";
            case "mp4": case "mkv": case "avi": return "Videos";
            case "pdf": case "doc": case "docx": case "txt": case "xlsx": case "ppt": return "Documents";
            default: return "Others";
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(FileOrganizerGUI::new);
    }
}
