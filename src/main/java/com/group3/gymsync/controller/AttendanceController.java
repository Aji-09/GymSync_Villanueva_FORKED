package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Attendance;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * FXML-ready controller for member check-in evaluation, check-out recording, and attendance history.
 */
public class AttendanceController extends BaseController {
    private final ObservableList<Attendance> attendanceRecords = FXCollections.observableArrayList();
    private Attendance selectedAttendance;

    @FXML
    private TextField memberCodeField;
    @FXML
    private DatePicker filterDatePicker;
    @FXML
    private Label accessResultLabel;
    @FXML
    private Label denialReasonLabel;
    @FXML
    private TableView<Attendance> attendanceTable;
    @FXML
    private TableColumn<Attendance, Integer> attendanceIdColumn;
    @FXML
    private TableColumn<Attendance, Integer> memberIdColumn;
    @FXML
    private TableColumn<Attendance, Integer> membershipIdColumn;
    @FXML
    private TableColumn<Attendance, String> checkInColumn;
    @FXML
    private TableColumn<Attendance, String> checkOutColumn;
    @FXML
    private TableColumn<Attendance, String> accessResultColumn;
    @FXML
    private TableColumn<Attendance, String> denialReasonColumn;
    @FXML
    private Label feedbackLabel;

    public AttendanceController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        if (filterDatePicker != null) {
            filterDatePicker.setValue(LocalDate.now());
        }
        if (attendanceIdColumn != null) {
            attendanceIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getAttendanceId()));
        }
        if (memberIdColumn != null) {
            memberIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getMemberId()));
        }
        if (membershipIdColumn != null) {
            membershipIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getMembershipId()));
        }
        if (checkInColumn != null) {
            checkInColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getCheckIn()));
        }
        if (checkOutColumn != null) {
            checkOutColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getCheckOut()));
        }
        if (accessResultColumn != null) {
            accessResultColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getAccessResult()));
        }
        if (denialReasonColumn != null) {
            denialReasonColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getDenialReason()));
        }
        if (attendanceTable != null) {
            attendanceTable.setItems(attendanceRecords);
            attendanceTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) ->
                    selectedAttendance = newVal);
        }

        handleRefresh();
    }

    public ObservableList<Attendance> getAttendanceRecords() {
        return attendanceRecords;
    }

    public List<Attendance> loadAttendanceForDate(String isoDate) throws SQLException {
        List<Attendance> records = appContext.getAttendanceService().getAttendanceByDate(isoDate);
        attendanceRecords.setAll(records);
        return records;
    }

    public List<Attendance> loadAllAttendance() throws SQLException {
        List<Attendance> records = appContext.getAttendanceService().getAllAttendance();
        attendanceRecords.setAll(records);
        return records;
    }

    public Attendance checkInByMemberCode(String memberCode) throws SQLException {
        Attendance record = appContext.getAttendanceService().checkInByMemberCode(memberCode);
        loadAllAttendance();
        return record;
    }

    public Attendance checkOutAttendance(int attendanceId) throws SQLException {
        Attendance updated = appContext.getAttendanceService().checkOutAttendance(attendanceId);
        loadAllAttendance();
        return updated;
    }

    @FXML
    public void handleCheckIn() {
        try {
            Attendance record = checkInByMemberCode(readText(memberCodeField));
            setLabel(accessResultLabel, record.getAccessResult());
            setLabel(denialReasonLabel, record.getDenialReason() != null ? record.getDenialReason() : "");
            if (Attendance.ACCESS_GRANTED.equals(record.getAccessResult())) {
                showInfo(feedbackLabel, "Access Granted at " + record.getCheckIn());
            } else {
                showError(feedbackLabel, new IllegalStateException("Access Denied: " + record.getDenialReason()));
            }
            setText(memberCodeField, "");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleCheckOut() {
        try {
            Attendance target = attendanceTable != null
                    ? attendanceTable.getSelectionModel().getSelectedItem()
                    : selectedAttendance;
            if (target == null) {
                throw new IllegalArgumentException("Please select an open attendance record first.");
            }
            Attendance updated = checkOutAttendance(target.getAttendanceId());
            showInfo(feedbackLabel, "Checked out at " + updated.getCheckOut());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleFilterByDate() {
        try {
            if (filterDatePicker == null || filterDatePicker.getValue() == null) {
                throw new IllegalArgumentException("Please select a date to filter.");
            }
            loadAttendanceForDate(filterDatePicker.getValue().toString());
            setLabel(feedbackLabel, "");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleShowAll() {
        if (filterDatePicker != null) {
            filterDatePicker.setValue(null);
        }
        handleRefresh();
    }

    @FXML
    public void handleRefresh() {
        try {
            if (filterDatePicker != null && filterDatePicker.getValue() != null) {
                loadAttendanceForDate(filterDatePicker.getValue().toString());
            } else {
                loadAllAttendance();
            }
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }
}
