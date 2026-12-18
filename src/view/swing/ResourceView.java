package view.swing;

import controller.ReserveController;
import controller.ResourceController;
import entity.CampusResource;
import enums.ResourceStatus;
import utils.TextUtil;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

import static view.swing.CampusStyle.*;

final class ResourceView extends JPanel {
    private final CampusWindow window;
    private final ResourceController resources = new ResourceController();
    private final ReserveController reserves = new ReserveController();
    private final DefaultListModel<CampusResource> model = new DefaultListModel<>();
    private final JList<CampusResource> list = new JList<>(model);
    private final JPanel detail = card();
    private final JComboBox<String> mode = choices("按名称", "按 ID");
    private final JTextField keyword = field("输入资源关键词");
    private final JLabel name = label("", 22, true);
    private final JLabel location = label("", 16, false);
    private final JTextField start = field("yyyy-MM-dd HH:mm");
    private final JTextField end = field("yyyy-MM-dd HH:mm");
    private final JTextArea note = area("备注");
    private final JLabel empty = label("暂无资源", 17, false);

    ResourceView(CampusWindow window) {
        super(new BorderLayout());
        this.window = window;
        setOpaque(false);
        JPanel left = card();
        JPanel search = panel(new BorderLayout(10, 0));
        search.add(mode, BorderLayout.WEST);
        search.add(keyword);
        search.add(button("查询", this::search), BorderLayout.EAST);
        keyword.addActionListener(event -> search());
        mode.addActionListener(event -> {
            keyword.getAccessibleContext().setAccessibleName(mode.getSelectedIndex() == 0
                    ? "输入资源关键词" : "输入完整资源 ID");
            keyword.setText("");
            keyword.repaint();
        });
        keyword.setToolTipText("留空查询可重新显示全部资源");
        left.add(search, BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(88);
        list.setFixedCellWidth(420);
        list.setCellRenderer(this::render);
        list.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) select(list.getSelectedValue());
        });
        empty.setHorizontalAlignment(SwingConstants.CENTER);
        empty.setForeground(MUTED);
        list.setLayout(new BorderLayout());
        list.add(empty);
        left.add(scroll(list));
        if (window.admin) {
            left.add(button("＋ 新增资源", () -> {
                list.clearSelection();
                editor(null);
            }), BorderLayout.SOUTH);
        } else {
            bookingForm();
        }
        add(CampusWindow.split(left, detail));
    }

    void load() {
        keyword.setText("");
        window.run(() -> window.admin ? resources.queryAllResources(window.user)
                : resources.queryAvailableResources(window.user), this::showRows);
    }

    private void search() {
        String text = keyword.getText();
        boolean byName = mode.getSelectedIndex() == 0;
        if (text.isEmpty()) {
            load();
            return;
        }
        showRows(java.util.Collections.emptyList());
        window.run(() -> byName ? resources.queryResourcesByName(window.user, text)
                : resources.queryResourceById(window.user, text), this::showRows);
    }

    private void showRows(Object result) {
        model.clear();
        if (result instanceof List) {
            for (Object item : (List<?>) result) model.addElement((CampusResource) item);
        } else model.addElement((CampusResource) result);
        empty.setVisible(model.isEmpty());
        if (model.isEmpty()) select(null);
        else list.setSelectedIndex(0);
    }

    private Component render(JList<? extends CampusResource> source, CampusResource resource,
                             int index, boolean selected, boolean focus) {
        JPanel row = new JPanel(new BorderLayout(16, 0));
        row.setBackground(selected ? MINT : WHITE);
        row.setToolTipText(resource.getName() + " · " + resource.getId());
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        row.add(new JLabel(roomIcon(resource.getType() + resource.getName())), BorderLayout.WEST);
        JLabel where = label(resource.getLocation(), 15, false);
        where.setForeground(MUTED);
        where.setIcon(PIN);
        row.add(panel(new GridLayout(2, 1), label(resource.getName(), 20, true), where));
        ResourceStatus state = resource.getStatus();
        JLabel badge = label("●  " + status(state), 15, false);
        badge.setForeground(state == ResourceStatus.AVAILABLE ? TEAL : MUTED);
        JLabel tick = label(selected ? "✓" : " ", 21, true);
        tick.setFont(new Font("Dialog", Font.BOLD, 21));
        tick.setPreferredSize(new Dimension(24, 32));
        tick.setForeground(TEAL);
        row.add(panel(new GridBagLayout(), row(badge, tick)), BorderLayout.EAST);
        return row;
    }

    private static String status(ResourceStatus state) {
        switch (state) {
            case AVAILABLE:
                return "可预约";
            case OCCUPIED:
                return "使用中";
            default:
                return "已停用";
        }
    }

    private void select(CampusResource resource) {
        if (window.admin) {
            editor(resource);
            return;
        }
        name.setText(resource == null ? "请选择资源" : resource.getName());
        name.setToolTipText(resource == null ? null : resource.getName() + " · " + resource.getId());
        location.setText(resource == null ? "" : resource.getLocation());
        location.setToolTipText(resource == null ? null : resource.getDescription());
    }

    private void bookingForm() {
        window.clearErrorOnEdit(start);
        window.clearErrorOnEdit(end);
        JPanel form = stack();
        line(form, label("提交预约", 24, true), 36, 0);
        line(form, name, 32, 14);
        location.setIcon(PIN);
        line(form, location, 25, 3);
        line(form, separator(), 1, 14);
        line(form, label("开始时间", 16, true), 24, 15);
        line(form, timeField(start), 40, 6);
        line(form, label("结束时间", 16, true), 24, 14);
        line(form, timeField(end), 40, 6);
        line(form, label("备注", 16, true), 24, 14);
        line(form, scroll(note), 83, 6);
        detail.add(scroll(form));
        detail.add(primary("提交预约", this::submit), BorderLayout.SOUTH);
    }

    private JPanel timeField(JTextField field) {
        JPanel p = panel(new BorderLayout());
        p.setBorder(field.getBorder());
        field.setBorder(null);
        p.add(field);
        JButton pick = link("", () -> {
            JSpinner spinner = new JSpinner(new SpinnerDateModel());
            spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd HH:mm"));
            spinner.setFont(font(18, false));
            try {
                spinner.setValue(java.util.Date.from(TextUtil.parseDateTime(field.getText())
                        .atZone(java.time.ZoneId.systemDefault()).toInstant()));
            } catch (DateTimeParseException ignored) {
                // The picker starts at the current time when no formatted time was entered.
            }
            if (JOptionPane.showConfirmDialog(this, spinner, "选择日期和时间",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                field.setText(((JSpinner.DateEditor) spinner.getEditor()).getTextField().getText());
            }
        });
        pick.setIcon(CALENDAR);
        pick.setToolTipText("选择日期和时间");
        p.add(pick, BorderLayout.EAST);
        return p;
    }

    private void submit() {
        CampusResource resource = list.getSelectedValue();
        if (resource == null) {
            window.message("请选择资源。", true);
            return;
        }
        try {
            LocalDateTime from = TextUtil.parseDateTime(start.getText());
            LocalDateTime to = TextUtil.parseDateTime(end.getText());
            String remark = note.getText();
            window.run(() -> reserves.submitReserve(window.user, resource.getId(), from, to, remark),
                    result -> note.setText(""));
        } catch (DateTimeParseException error) {
            window.message("时间格式应为 yyyy-MM-dd HH:mm。", true);
        }
    }

    private void editor(CampusResource resource) {
        boolean create = resource == null;
        detail.removeAll();
        JPanel form = stack();
        line(form, label(create ? "新增资源" : "编辑资源", 23, true), 35, 0);
        JTextField title = field("名称"), type = field("类型"), place = field("位置"), description = field("描述");
        JComboBox<String> state = choices(status(ResourceStatus.AVAILABLE),
                status(ResourceStatus.OCCUPIED), status(ResourceStatus.DISABLED));
        if (!create) {
            title.setText(resource.getName());
            type.setText(resource.getType());
            place.setText(resource.getLocation());
            description.setText(resource.getDescription());
            description.setEditable(false);
            state.setSelectedIndex(resource.getStatus().ordinal());
            JTextField id = input(new JTextField(resource.getId()), "资源 ID");
            id.setEditable(false);
            id.setFont(font(13, false));
            line(form, id, 32, 8);
        }
        String[] labels = {"名称", "类型", "位置", create ? "描述" : "描述（只读）", "修改后的状态"};
        JComponent[] inputs = {title, type, place, description, state};
        for (int i = 0; i < (create ? 4 : 5); i++) {
            line(form, label(labels[i], 15, true), 22, 9);
            line(form, inputs[i], 36, 3);
        }
        detail.add(scroll(form));
        JButton save = primary(create ? "新增资源" : "修改资源", () -> {
            String n = title.getText(), t = type.getText(), l = place.getText(), d = description.getText();
            ResourceStatus selected = ResourceStatus.values()[state.getSelectedIndex()];
            window.run(() -> create ? resources.addResource(window.user, n, t, l, d)
                    : resources.modifyResource(window.user, resource.getId(), n, t, l, selected), result -> {
                CampusResource saved = (CampusResource) result;
                if (create) model.addElement(saved);
                else model.set(list.getSelectedIndex(), saved);
                empty.setVisible(false);
                list.setSelectedValue(saved, true);
                editor(saved);
            });
        });
        JPanel actions = panel(new BorderLayout(10, 0), save);
        if (!create) {
            JButton delete = link("删除资源", () -> {
                if (JOptionPane.showConfirmDialog(this, "确认删除 " + resource.getName() + "？",
                        "删除资源", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
                window.run(() -> resources.deleteResource(window.user, resource.getId()), result -> load());
            });
            delete.setForeground(RED);
            actions.add(delete, BorderLayout.WEST);
        }
        detail.add(actions, BorderLayout.SOUTH);
        detail.revalidate();
        detail.repaint();
    }
}
