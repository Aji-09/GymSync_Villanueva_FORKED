package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Member;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.util.List;

/**
 * FXML-ready controller for gym member registration, updates, search, and status management.
 */
public class MemberController extends BaseController {
    private final ObservableList<Member> members = FXCollections.observableArrayList();
    private Member selectedMember;

    @FXML
    private TextField searchField;
    @FXML
    private TextField memberCodeField;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField contactNumberField;
    @FXML
    private TextField emailField;
    @FXML
    private ComboBox<String> statusComboBox;
    @FXML
    private TableView<Member> memberTable;
    @FXML
    private TableColumn<Member, String> codeColumn;
    @FXML
    private TableColumn<Member, String> fullNameColumn;
    @FXML
    private TableColumn<Member, String> contactColumn;
    @FXML
    private TableColumn<Member, String> emailColumn;
    @FXML
    private TableColumn<Member, String> dateRegisteredColumn;
    @FXML
    private TableColumn<Member, String> statusColumn;
    @FXML
    private Label feedbackLabel;

    public MemberController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        if (statusComboBox != null) {
            statusComboBox.setItems(FXCollections.observableArrayList(
                    Member.STATUS_ACTIVE, Member.STATUS_INACTIVE
            ));
            statusComboBox.getSelectionModel().select(Member.STATUS_ACTIVE);
        }

        if (codeColumn != null) {
            codeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getMemberCode()));
        }
        if (fullNameColumn != null) {
            fullNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getFullName()));
        }
        if (contactColumn != null) {
            contactColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getContactNumber()));
        }
        if (emailColumn != null) {
            emailColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getEmail()));
        }
        if (dateRegisteredColumn != null) {
            dateRegisteredColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getDateRegistered()));
        }
        if (statusColumn != null) {
            statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStatus()));
        }

        if (memberTable != null) {
            memberTable.setItems(members);
            memberTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                selectedMember = newVal;
                populateForm(newVal);
            });
        }

        handleRefresh();
    }

    public ObservableList<Member> getMembers() {
        return members;
    }

    public List<Member> loadMembers() throws SQLException {
        List<Member> loaded = appContext.getMemberService().getAllMembers();
        members.setAll(loaded);
        return loaded;
    }

    public List<Member> searchMembers(String keyword) throws SQLException {
        List<Member> found = appContext.getMemberService().searchMembers(keyword);
        members.setAll(found);
        return found;
    }

    public Member registerMember(String fullName, String contactNumber, String email) throws SQLException {
        Member created = appContext.getMemberService().registerMember(fullName, contactNumber, email);
        loadMembers();
        return created;
    }

    public Member updateMember(int memberId, String fullName, String contactNumber, String email) throws SQLException {
        Member updated = appContext.getMemberService().updateMember(memberId, fullName, contactNumber, email);
        loadMembers();
        return updated;
    }

    public boolean setMemberStatus(int memberId, String status) throws SQLException {
        boolean updated = appContext.getMemberService().setMemberStatus(memberId, status);
        loadMembers();
        return updated;
    }

    public boolean deleteMember(int memberId) throws SQLException {
        boolean deleted = appContext.getMemberService().deleteMember(memberId);
        loadMembers();
        return deleted;
    }

    @FXML
    public void handleRefresh() {
        try {
            loadMembers();
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleSearch() {
        try {
            searchMembers(readText(searchField));
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleRegister() {
        try {
            Member created = registerMember(
                    readText(fullNameField),
                    readText(contactNumberField),
                    readText(emailField)
            );
            handleClearForm();
            showInfo(feedbackLabel, "Registered member: " + created.getMemberCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleCreateMember() {
        handleRegister();
    }

    @FXML
    public void handleCancel() {
        handleClearForm();
        setLabel(feedbackLabel, "");
        navigate(ViewRoute.MEMBERS);
    }

    @FXML
    public void handleNavDashboard() {
        navigate(ViewRoute.DASHBOARD);
    }

    @FXML
    public void handleNavMembers() {
        navigate(ViewRoute.MEMBERS);
    }

    @FXML
    public void handleNavMemberships() {
        navigate(ViewRoute.MEMBERSHIPS);
    }

    @FXML
    public void handleNavPayments() {
        navigate(ViewRoute.PAYMENTS);
    }

    @FXML
    public void handleNavAttendance() {
        navigate(ViewRoute.ATTENDANCE);
    }

    @FXML
    public void handleNavReports() {
        navigate(ViewRoute.REPORTS);
    }

    @FXML
    public void handleNavRecordList() {
        navigate(ViewRoute.MEMBERS);
    }

    @FXML
    public void handleQuickCheckIn() {
        navigate(ViewRoute.ATTENDANCE);
    }

    @FXML
    public void handleMainMenu() {
        navigate(ViewRoute.DASHBOARD);
    }

    @FXML
    public void handleLogout() {
        appContext.clearSession();
        navigate(ViewRoute.LOGIN);
    }

    @FXML
    public void handleUpdate() {
        try {
            Member target = requireSelectedMember();
            Member updated = updateMember(
                    target.getMemberId(),
                    readText(fullNameField),
                    readText(contactNumberField),
                    readText(emailField)
            );
            if (statusComboBox != null && statusComboBox.getValue() != null) {
                setMemberStatus(updated.getMemberId(), statusComboBox.getValue());
            }
            showInfo(feedbackLabel, "Updated member: " + updated.getMemberCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleActivate() {
        updateStatusFromSelection(Member.STATUS_ACTIVE);
    }

    @FXML
    public void handleDeactivate() {
        updateStatusFromSelection(Member.STATUS_INACTIVE);
    }

    @FXML
    public void handleDelete() {
        try {
            Member target = requireSelectedMember();
            deleteMember(target.getMemberId());
            handleClearForm();
            showInfo(feedbackLabel, "Deleted member: " + target.getMemberCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleClearForm() {
        selectedMember = null;
        if (memberTable != null) {
            memberTable.getSelectionModel().clearSelection();
        }
        setText(memberCodeField, "");
        setText(fullNameField, "");
        setText(contactNumberField, "");
        setText(emailField, "");
        if (statusComboBox != null) {
            statusComboBox.getSelectionModel().select(Member.STATUS_ACTIVE);
        }
    }

    private void updateStatusFromSelection(String status) {
        try {
            Member target = requireSelectedMember();
            setMemberStatus(target.getMemberId(), status);
            showInfo(feedbackLabel, "Member " + target.getMemberCode() + " marked " + status + ".");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    private Member requireSelectedMember() {
        Member target = memberTable != null ? memberTable.getSelectionModel().getSelectedItem() : selectedMember;
        if (target == null) {
            throw new IllegalArgumentException("Please select a member first.");
        }
        return target;
    }

    private void populateForm(Member member) {
        if (member == null) {
            return;
        }
        setText(memberCodeField, member.getMemberCode());
        setText(fullNameField, member.getFullName());
        setText(contactNumberField, member.getContactNumber());
        setText(emailField, member.getEmail());
        if (statusComboBox != null) {
            statusComboBox.setValue(member.getStatus());
        }
    }
}
