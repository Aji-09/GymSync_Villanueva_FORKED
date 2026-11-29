package com.group3.gymsync.service;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.dao.MemberDAO;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.util.IDGenerator;
import com.group3.gymsync.util.InputValidator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Service handling gym member registration, profile updates, status transitions, and lookups.
 */
public class MemberService {
    private static final Set<String> VALID_STATUSES = Set.of(
            Member.STATUS_ACTIVE, Member.STATUS_INACTIVE
    );

    private final MemberDAO memberDAO;

    public MemberService() {
        this(new DatabaseConnection());
    }

    public MemberService(DatabaseConnection databaseConnection) {
        this(new MemberDAO(databaseConnection));
    }

    public MemberService(MemberDAO memberDAO) {
        this.memberDAO = Objects.requireNonNull(memberDAO, "memberDAO");
    }

    public Member registerMember(String fullName, String contactNumber, String email) throws SQLException {
        return registerMember(fullName, contactNumber, email, LocalDate.now().toString());
    }

    public Member registerMember(String fullName, String contactNumber, String email, String dateRegistered)
            throws SQLException {
        String normalizedName = InputValidator.requireNonBlank(fullName, "Full name");
        String normalizedContact = InputValidator.validateOptionalContactNumber(contactNumber);
        String normalizedEmail = InputValidator.validateOptionalEmail(email);
        String regDate = InputValidator.isBlank(dateRegistered)
                ? LocalDate.now().toString()
                : InputValidator.parseIsoDate(dateRegistered, "Date registered").toString();

        if (normalizedEmail != null && memberDAO.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException("Email is already registered: " + normalizedEmail);
        }

        String memberCode = generateUniqueMemberCode();
        Member member = new Member(
                0,
                memberCode,
                normalizedName,
                normalizedContact,
                normalizedEmail,
                regDate,
                Member.STATUS_ACTIVE
        );
        return memberDAO.create(member);
    }

    public Member updateMember(int memberId, String fullName, String contactNumber, String email)
            throws SQLException {
        Member existing = memberDAO.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found."));

        String normalizedName = InputValidator.requireNonBlank(fullName, "Full name");
        String normalizedContact = InputValidator.validateOptionalContactNumber(contactNumber);
        String normalizedEmail = InputValidator.validateOptionalEmail(email);

        if (normalizedEmail != null) {
            Optional<Member> emailOwner = memberDAO.findByEmail(normalizedEmail);
            if (emailOwner.isPresent() && emailOwner.get().getMemberId() != memberId) {
                throw new IllegalArgumentException("Email is already registered: " + normalizedEmail);
            }
        }

        existing.updateProfile(normalizedName, normalizedContact, normalizedEmail);
        memberDAO.update(existing);
        return existing;
    }

    public boolean activateMember(int memberId) throws SQLException {
        return setMemberStatus(memberId, Member.STATUS_ACTIVE);
    }

    public boolean deactivateMember(int memberId) throws SQLException {
        return setMemberStatus(memberId, Member.STATUS_INACTIVE);
    }

    public boolean setMemberStatus(int memberId, String status) throws SQLException {
        String normalizedStatus = InputValidator.requireOneOf(status, VALID_STATUSES, "Member status");
        if (memberDAO.findById(memberId).isEmpty()) {
            throw new IllegalArgumentException("Member not found.");
        }
        return memberDAO.updateStatus(memberId, normalizedStatus);
    }

    public Optional<Member> getMemberById(int memberId) throws SQLException {
        return memberDAO.findById(memberId);
    }

    public Optional<Member> getMemberByCode(String memberCode) throws SQLException {
        String normalizedCode = InputValidator.requireNonBlank(memberCode, "Member code");
        return memberDAO.findByMemberCode(normalizedCode);
    }

    public List<Member> getAllMembers() throws SQLException {
        return memberDAO.findAll();
    }

    public List<Member> getActiveMembers() throws SQLException {
        return memberDAO.findByStatus(Member.STATUS_ACTIVE);
    }

    public List<Member> searchMembers(String keyword) throws SQLException {
        return memberDAO.searchByNameOrCode(keyword);
    }

    public boolean deleteMember(int memberId) throws SQLException {
        return memberDAO.delete(memberId);
    }

    private String generateUniqueMemberCode() throws SQLException {
        String code;
        do {
            code = IDGenerator.generateMemberCode();
        } while (memberDAO.findByMemberCode(code).isPresent());
        return code;
    }
}
