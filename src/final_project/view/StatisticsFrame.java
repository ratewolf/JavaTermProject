package final_project.view;

import final_project.domain.Statistic;
import final_project.repository.WorldcupRepository;
import final_project.view.center.SetFrame;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// 월드컵 통계 창
// worldcupId가 0이면 모든 공개 월드컵을 합친 "통합 통계"를 보여 준다.
public class StatisticsFrame extends JFrame {
    WorldcupRepository repository = new WorldcupRepository();
    int worldcupId;
    JComboBox<String> comboGroup = new JComboBox<>(WorldcupRepository.GROUP_NAMES);
    JButton btnShow = new JButton("집계");
    String[] header = {"기준", "대결 수", "승리 수", "승률", "우승 수", "우승률"};
    DefaultTableModel model;
    JLabel lblCount = new JLabel(" ");

    public StatisticsFrame(int worldcupId, String title) {
        this.worldcupId = worldcupId;
        setLayout(new BorderLayout(5, 5));

        JPanel panN = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panN.add(new JLabel("집계 기준: "));
        panN.add(comboGroup);
        panN.add(btnShow);
        panN.add(lblCount);
        add("North", panN);

        model = new DefaultTableModel(header, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(200);
        add("Center", new JScrollPane(table));

        JLabel lblNote = new JLabel("  활성 회원의 완료 기록만 집계합니다. 우승률 = 우승 수 ÷ 그 후보가 포함된 월드컵의 완료 기록 수");
        add("South", lblNote);

        btnShow.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showStatistics();
            }
        });

        showStatistics();
        SetFrame.setSubFrame(this, title + " 통계", 850, 550);
    }

    private void showStatistics() {
        try {
            ArrayList<Statistic> list = repository.getStatistics(worldcupId, comboGroup.getSelectedIndex());
            model.setRowCount(list.size());
            for (int i = 0; i < list.size(); i++) {
                Statistic s = list.get(i);
                model.setValueAt(s.getName(), i, 0);
                model.setValueAt(s.getMatchCount(), i, 1);
                model.setValueAt(s.getWinCount(), i, 2);
                model.setValueAt(s.getWinRate(), i, 3);
                model.setValueAt(s.getChampionCount(), i, 4);
                model.setValueAt(s.getChampionRate(), i, 5);
            }
            lblCount.setText(list.size() == 0 ? "집계 결과가 없습니다." : list.size() + "개 항목");
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(null, ex.getMessage(), "통계", JOptionPane.ERROR_MESSAGE);
        }
    }
}
