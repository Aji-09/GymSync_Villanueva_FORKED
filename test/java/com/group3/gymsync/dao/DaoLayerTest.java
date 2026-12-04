package com.group3.gymsync.dao;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.config.DatabaseInitializer;
import com.group3.gymsync.model.Admin;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import com.group3.gymsync.model.Payment;
import com.group3.gymsync.util.IDGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DaoLayerTest {

    @TempDir
    Path tempDir;

    private AdminDAO adminDAO;
    private MemberDAO memberDAO;
    private MembershipPlanDAO planDAO;
    private MembershipDAO membershipDAO;
    private PaymentDAO paymentDAO;
    private AttendanceDAO attendanceDAO;

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseConnection connection = new DatabaseConnection(tempDir.resolve("test-gymsync.db"));
        DatabaseInitializer.initialize(connection);

        adminDAO = new AdminDAO(connection);
        memberDAO = new MemberDAO(connection);
        planDAO = new MembershipPlanDAO(connection);
        membershipDAO = new MembershipDAO(connection);
        paymentDAO = new PaymentDAO(connection);
        attendanceDAO = new AttendanceDAO(connection);
    }

    @Test
    void adminDaoSupportsCrudAndSeededAdminLookup() throws SQLException {
        Optional<Admin> seeded = adminDAO.findByUsername("admin");
        assertTrue(seeded.isPresent());
        assertEquals("admin", seeded.get().getUsername());

        Admin created = adminDAO.create(new Admin(0, "staff_admin", "hashed-secret", null));
        assertTrue(created.getAdminId() > 0);
        assertNotNull(created.getCreatedAt());

        Optional<Admin> fetched = adminDAO.findById(created.getAdminId());
        assertTrue(fetched.isPresent());
        assertEquals("staff_admin", fetched.get().getUsername());

        assertTrue(adminDAO.updatePasswordHash(created.getAdminId(), "rotated-hash"));
        assertEquals("rotated-hash", adminDAO.findById(created.getAdminId()).orElseThrow().getPasswordHash());

        created.setUsername("staff_lead");
        created.setPasswordHash("final-hash");
        assertTrue(adminDAO.update(created));
        assertEquals("staff_lead", adminDAO.findById(created.getAdminId()).orElseThrow().getUsername());

        assertEquals(2, adminDAO.findAll().size());
        assertThrows(SQLException.class, () -> adminDAO.create(new Admin(0, "admin", "dup", null)));

        assertTrue(adminDAO.delete(created.getAdminId()));
        assertTrue(adminDAO.findById(created.getAdminId()).isEmpty());
    }

    @Test
    void memberDaoSupportsCrudSearchAndNullableColumns() throws SQLException {
        Member jane = memberDAO.create(new Member(
                0, IDGenerator.generateMemberCode(), "Jane Doe", "09171234567",
                "jane@example.com", "2026-11-29", Member.STATUS_ACTIVE
        ));
        Member john = memberDAO.create(new Member(
                0, IDGenerator.generateMemberCode(), "John 100% Fit", null,
                null, "2026-11-29", Member.STATUS_INACTIVE
        ));

        assertTrue(jane.getMemberId() > 0);
        assertEquals(jane.getMemberCode(), memberDAO.findByMemberCode(jane.getMemberCode()).orElseThrow().getMemberCode());
        assertEquals(jane.getMemberId(), memberDAO.findByEmail("jane@example.com").orElseThrow().getMemberId());

        Member fetchedJohn = memberDAO.findById(john.getMemberId()).orElseThrow();
        assertNull(fetchedJohn.getContactNumber());
        assertNull(fetchedJohn.getEmail());

        assertEquals(1, memberDAO.findByStatus(Member.STATUS_ACTIVE).size());
        assertEquals(1, memberDAO.findByStatus(Member.STATUS_INACTIVE).size());
        assertEquals(1, memberDAO.searchByNameOrCode("100%").size());
        assertEquals(2, memberDAO.searchByNameOrCode("").size());

        jane.updateProfile("Jane Smith", null, "jane.smith@example.com");
        assertTrue(memberDAO.update(jane));
        assertEquals("Jane Smith", memberDAO.findById(jane.getMemberId()).orElseThrow().getFullName());

        assertTrue(memberDAO.updateStatus(john.getMemberId(), Member.STATUS_ACTIVE));
        assertEquals(Member.STATUS_ACTIVE, memberDAO.findById(john.getMemberId()).orElseThrow().getStatus());

        assertThrows(SQLException.class, () -> memberDAO.create(new Member(
                0, jane.getMemberCode(), "Duplicate", null, null, "2026-11-29", Member.STATUS_ACTIVE
        )));

        assertTrue(memberDAO.delete(john.getMemberId()));
        assertEquals(1, memberDAO.findAll().size());
    }

    @Test
    void membershipPlanAndMembershipDaoSupportCrudAndForeignKeys() throws SQLException {
        MembershipPlan monthly = planDAO.create(new MembershipPlan(
                0, "Monthly Standard", 30, 1500, "30-day access", MembershipPlan.STATUS_ACTIVE
        ));
        assertTrue(monthly.getPlanId() > 0);
        assertEquals("Monthly Standard", planDAO.findByPlanName("Monthly Standard").orElseThrow().getPlanName());

        monthly.setStandardFee(1800);
        monthly.setDescription(null);
        assertTrue(planDAO.update(monthly));
        MembershipPlan updatedPlan = planDAO.findById(monthly.getPlanId()).orElseThrow();
        assertEquals(1800, updatedPlan.getStandardFee());
        assertNull(updatedPlan.getDescription());
        assertTrue(planDAO.updateStatus(monthly.getPlanId(), MembershipPlan.STATUS_INACTIVE));
        assertEquals(1, planDAO.findByStatus(MembershipPlan.STATUS_INACTIVE).size());

        Member member = memberDAO.create(new Member(
                0, IDGenerator.generateMemberCode(), "Alex Cruz", "09181112222",
                "alex@example.com", "2026-11-29", Member.STATUS_ACTIVE
        ));

        Membership membership = membershipDAO.create(new Membership(
                0, IDGenerator.generateMembershipCode(), member.getMemberId(), monthly.getPlanId(),
                "2026-11-01", "2026-12-01", 1800, -200, Membership.STATUS_ACTIVE
        ));
        assertTrue(membership.getMembershipId() > 0);
        assertEquals(1600, membership.getTotalFee());

        assertEquals(membership.getMembershipId(),
                membershipDAO.findByMembershipCode(membership.getMembershipCode()).orElseThrow().getMembershipId());
        assertEquals(membership.getMembershipId(),
                membershipDAO.findActiveByMemberId(member.getMemberId()).orElseThrow().getMembershipId());
        assertEquals(1, membershipDAO.findByMemberId(member.getMemberId()).size());
        assertEquals(1, membershipDAO.findByStatus(Membership.STATUS_ACTIVE).size());

        membership.setCustomFee(0);
        assertTrue(membershipDAO.update(membership));
        assertEquals(1800, membershipDAO.findById(membership.getMembershipId()).orElseThrow().getTotalFee());

        assertTrue(membershipDAO.updateStatus(membership.getMembershipId(), Membership.STATUS_SUSPENDED));
        assertTrue(membershipDAO.findActiveByMemberId(member.getMemberId()).isEmpty());

        assertThrows(SQLException.class, () -> membershipDAO.create(new Membership(
                0, IDGenerator.generateMembershipCode(), 9999, monthly.getPlanId(),
                "2026-11-01", "2026-12-01", 1000, 0, Membership.STATUS_ACTIVE
        )));

        assertTrue(membershipDAO.delete(membership.getMembershipId()));
        assertTrue(planDAO.delete(monthly.getPlanId()));
    }

    @Test
    void paymentDaoPreservesNullableCashFieldsAndSupportsQueries() throws SQLException {
        Member member = memberDAO.create(new Member(
                0, IDGenerator.generateMemberCode(), "Sam Lee", null,
                null, "2026-11-29", Member.STATUS_ACTIVE
        ));
        MembershipPlan plan = planDAO.create(new MembershipPlan(
                0, "Daily Pass", 1, 150, null, MembershipPlan.STATUS_ACTIVE
        ));
        Membership membership = membershipDAO.create(new Membership(
                0, IDGenerator.generateMembershipCode(), member.getMemberId(), plan.getPlanId(),
                "2026-11-29", "2026-11-30", 150, 0, Membership.STATUS_ACTIVE
        ));

        Payment cashPayment = paymentDAO.create(new Payment(
                0, IDGenerator.generatePaymentCode(), membership.getMembershipId(),
                150, Payment.METHOD_CASH, 200, 50, "2026-11-29", Payment.STATUS_PAID
        ));
        Payment cardPayment = paymentDAO.create(new Payment(
                0, IDGenerator.generatePaymentCode(), membership.getMembershipId(),
                150, Payment.METHOD_CARD, null, null, "2026-11-30", Payment.STATUS_PENDING
        ));

        Payment fetchedCash = paymentDAO.findByPaymentCode(cashPayment.getPaymentCode()).orElseThrow();
        assertEquals(200, fetchedCash.getAmountReceived());
        assertEquals(50, fetchedCash.getChangeAmount());

        Payment fetchedCard = paymentDAO.findById(cardPayment.getPaymentId()).orElseThrow();
        assertNull(fetchedCard.getAmountReceived());
        assertNull(fetchedCard.getChangeAmount());

        assertEquals(2, paymentDAO.findByMembershipId(membership.getMembershipId()).size());
        assertEquals(1, paymentDAO.findByStatus(Payment.STATUS_PAID).size());
        assertEquals(1, paymentDAO.findByPaymentDateRange("2026-11-29", "2026-11-29").size());
        assertEquals(2, paymentDAO.findByPaymentDateRange("2026-11-29", "2026-11-30").size());

        cardPayment.setStatus(Payment.STATUS_PAID);
        assertTrue(paymentDAO.update(cardPayment));
        assertTrue(paymentDAO.updateStatus(cashPayment.getPaymentId(), Payment.STATUS_VOIDED));
        assertEquals(Payment.STATUS_VOIDED, paymentDAO.findById(cashPayment.getPaymentId()).orElseThrow().getStatus());

        assertTrue(paymentDAO.delete(cardPayment.getPaymentId()));
        assertEquals(1, paymentDAO.findAll().size());
    }

    @Test
    void attendanceDaoSupportsGrantedDeniedCheckoutAndCompositeForeignKey() throws SQLException {
        Member member1 = memberDAO.create(new Member(
                0, IDGenerator.generateMemberCode(), "Member One", null,
                null, "2026-11-29", Member.STATUS_ACTIVE
        ));
        Member member2 = memberDAO.create(new Member(
                0, IDGenerator.generateMemberCode(), "Member Two", null,
                null, "2026-11-29", Member.STATUS_ACTIVE
        ));
        MembershipPlan plan = planDAO.create(new MembershipPlan(
                0, "Weekly Pass", 7, 500, null, MembershipPlan.STATUS_ACTIVE
        ));
        Membership membership1 = membershipDAO.create(new Membership(
                0, IDGenerator.generateMembershipCode(), member1.getMemberId(), plan.getPlanId(),
                "2026-11-29", "2026-12-06", 500, 0, Membership.STATUS_ACTIVE
        ));

        Attendance granted = attendanceDAO.create(new Attendance(
                0, member1.getMemberId(), membership1.getMembershipId(),
                "2026-11-29 08:00:00", null, Attendance.ACCESS_GRANTED, null
        ));
        Attendance denied = attendanceDAO.create(new Attendance(
                0, member2.getMemberId(), null,
                "2026-11-29 08:15:00", null, Attendance.ACCESS_DENIED, "No active membership found."
        ));

        assertTrue(granted.getAttendanceId() > 0);
        Attendance fetchedDenied = attendanceDAO.findById(denied.getAttendanceId()).orElseThrow();
        assertNull(fetchedDenied.getMembershipId());
        assertNull(fetchedDenied.getCheckOut());
        assertEquals("No active membership found.", fetchedDenied.getDenialReason());

        assertEquals(granted.getAttendanceId(),
                attendanceDAO.findOpenCheckInByMemberId(member1.getMemberId()).orElseThrow().getAttendanceId());
        assertTrue(attendanceDAO.findOpenCheckInByMemberId(member2.getMemberId()).isEmpty());

        List<Attendance> onDate = attendanceDAO.findByDate("2026-11-29");
        assertEquals(2, onDate.size());
        assertEquals(1, attendanceDAO.findByMemberId(member1.getMemberId()).size());
        assertEquals(1, attendanceDAO.findByMembershipId(membership1.getMembershipId()).size());

        assertTrue(attendanceDAO.recordCheckOut(granted.getAttendanceId(), "2026-11-29 10:00:00"));
        assertTrue(attendanceDAO.findOpenCheckInByMemberId(member1.getMemberId()).isEmpty());
        assertEquals("2026-11-29 10:00:00",
                attendanceDAO.findById(granted.getAttendanceId()).orElseThrow().getCheckOut());

        denied.setDenialReason("Expired membership.");
        assertTrue(attendanceDAO.update(denied));
        assertEquals("Expired membership.",
                attendanceDAO.findById(denied.getAttendanceId()).orElseThrow().getDenialReason());

        // Composite FK (membership_id, member_id) must reject mismatched member_id
        assertThrows(SQLException.class, () -> attendanceDAO.create(new Attendance(
                0, member2.getMemberId(), membership1.getMembershipId(),
                "2026-11-29 09:00:00", null, Attendance.ACCESS_GRANTED, null
        )));

        assertTrue(attendanceDAO.delete(denied.getAttendanceId()));
        assertEquals(1, attendanceDAO.findAll().size());
    }
}
