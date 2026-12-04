package com.group3.gymsync.service;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.dao.MemberDAO;
import com.group3.gymsync.dao.MembershipDAO;
import com.group3.gymsync.dao.MembershipPlanDAO;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import com.group3.gymsync.util.IDGenerator;
import com.group3.gymsync.util.InputValidator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Service handling membership plans, member enrollments, renewals, and expiration updates.
 */
public class MembershipService {
    private static final Set<String> VALID_PLAN_STATUSES = Set.of(
            MembershipPlan.STATUS_ACTIVE, MembershipPlan.STATUS_INACTIVE
    );

    private final MembershipDAO membershipDAO;
    private final MembershipPlanDAO planDAO;
    private final MemberDAO memberDAO;

    public MembershipService() {
        this(new DatabaseConnection());
    }

    public MembershipService(DatabaseConnection databaseConnection) {
        this(
                new MembershipDAO(databaseConnection),
                new MembershipPlanDAO(databaseConnection),
                new MemberDAO(databaseConnection)
        );
    }

    public MembershipService(MembershipDAO membershipDAO, MembershipPlanDAO planDAO, MemberDAO memberDAO) {
        this.membershipDAO = Objects.requireNonNull(membershipDAO, "membershipDAO");
        this.planDAO = Objects.requireNonNull(planDAO, "planDAO");
        this.memberDAO = Objects.requireNonNull(memberDAO, "memberDAO");
    }

    public MembershipPlan createPlan(String planName, int durationDays, int standardFee, String description)
            throws SQLException {
        String normalizedName = InputValidator.requireNonBlank(planName, "Plan name");
        InputValidator.requirePositive(durationDays, "Duration days");
        InputValidator.requireNonNegative(standardFee, "Standard fee");
        String normalizedDescription = InputValidator.normalizeOptional(description);

        if (planDAO.findByPlanName(normalizedName).isPresent()) {
            throw new IllegalArgumentException("Membership plan name already exists: " + normalizedName);
        }

        MembershipPlan plan = new MembershipPlan(
                0,
                normalizedName,
                durationDays,
                standardFee,
                normalizedDescription,
                MembershipPlan.STATUS_ACTIVE
        );
        return planDAO.create(plan);
    }

    public MembershipPlan updatePlan(int planId, String planName, int durationDays, int standardFee,
                                     String description, String status) throws SQLException {
        MembershipPlan existing = planDAO.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Membership plan not found."));

        String normalizedName = InputValidator.requireNonBlank(planName, "Plan name");
        InputValidator.requirePositive(durationDays, "Duration days");
        InputValidator.requireNonNegative(standardFee, "Standard fee");
        String normalizedDescription = InputValidator.normalizeOptional(description);
        String normalizedStatus = InputValidator.requireOneOf(status, VALID_PLAN_STATUSES, "Plan status");

        Optional<MembershipPlan> nameOwner = planDAO.findByPlanName(normalizedName);
        if (nameOwner.isPresent() && nameOwner.get().getPlanId() != planId) {
            throw new IllegalArgumentException("Membership plan name already exists: " + normalizedName);
        }

        existing.setPlanName(normalizedName);
        existing.setDurationDays(durationDays);
        existing.setStandardFee(standardFee);
        existing.setDescription(normalizedDescription);
        existing.setStatus(normalizedStatus);

        planDAO.update(existing);
        return existing;
    }

    public List<MembershipPlan> getAllPlans() throws SQLException {
        return planDAO.findAll();
    }

    public List<MembershipPlan> getActivePlans() throws SQLException {
        return planDAO.findByStatus(MembershipPlan.STATUS_ACTIVE);
    }

    public Optional<MembershipPlan> getPlanById(int planId) throws SQLException {
        return planDAO.findById(planId);
    }

    public Membership assignMembership(int memberId, int planId) throws SQLException {
        return assignMembership(memberId, planId, LocalDate.now().toString(), 0);
    }

    public Membership assignMembership(int memberId, int planId, String startDate, int customFee)
            throws SQLException {
        Member member = memberDAO.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found."));
        if (!Member.STATUS_ACTIVE.equals(member.getStatus())) {
            throw new IllegalArgumentException("Cannot assign membership to an inactive member.");
        }

        MembershipPlan plan = planDAO.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Membership plan not found."));
        if (!MembershipPlan.STATUS_ACTIVE.equals(plan.getStatus())) {
            throw new IllegalArgumentException("Selected membership plan is inactive.");
        }

        if (getActiveMembershipForMember(memberId).isPresent()) {
            throw new IllegalArgumentException("Member already has an active membership.");
        }

        LocalDate start = InputValidator.isBlank(startDate)
                ? LocalDate.now()
                : InputValidator.parseIsoDate(startDate, "Start date");
        LocalDate end = start.plusDays(plan.getDurationDays());

        int baseFee = plan.getStandardFee();
        if (baseFee + customFee < 0) {
            throw new IllegalArgumentException("Total fee cannot be negative.");
        }

        String membershipCode = generateUniqueMembershipCode();
        Membership membership = new Membership(
                0,
                membershipCode,
                memberId,
                planId,
                start.toString(),
                end.toString(),
                baseFee,
                customFee,
                Membership.STATUS_ACTIVE
        );
        return membershipDAO.create(membership);
    }

    public Membership renewMembership(int membershipId) throws SQLException {
        return renewMembership(membershipId, null, 0);
    }

    public Membership renewMembership(int membershipId, Integer newPlanId, int customFee) throws SQLException {
        Membership membership = membershipDAO.findById(membershipId)
                .orElseThrow(() -> new IllegalArgumentException("Membership not found."));

        if (Membership.STATUS_CANCELLED.equals(membership.getStatus())) {
            throw new IllegalArgumentException("Cancelled memberships cannot be renewed.");
        }

        Optional<Membership> activeOther = getActiveMembershipForMember(membership.getMemberId());
        if (activeOther.isPresent() && activeOther.get().getMembershipId() != membership.getMembershipId()) {
            throw new IllegalArgumentException("Member already has another active membership.");
        }

        int targetPlanId = newPlanId != null ? newPlanId : membership.getPlanId();
        MembershipPlan plan = planDAO.findById(targetPlanId)
                .orElseThrow(() -> new IllegalArgumentException("Membership plan not found."));
        if (!MembershipPlan.STATUS_ACTIVE.equals(plan.getStatus())) {
            throw new IllegalArgumentException("Selected membership plan is inactive.");
        }

        int baseFee = plan.getStandardFee();
        if (baseFee + customFee < 0) {
            throw new IllegalArgumentException("Total fee cannot be negative.");
        }

        membership.setPlanId(targetPlanId);
        membership.setBaseFee(baseFee);
        membership.setCustomFee(customFee);
        membership.renewMembership(plan.getDurationDays());

        membershipDAO.update(membership);
        return membership;
    }

    public boolean cancelMembership(int membershipId) throws SQLException {
        return updateMembershipStatus(membershipId, Membership.STATUS_CANCELLED);
    }

    public boolean suspendMembership(int membershipId) throws SQLException {
        return updateMembershipStatus(membershipId, Membership.STATUS_SUSPENDED);
    }

    public boolean activateMembership(int membershipId) throws SQLException {
        Membership membership = membershipDAO.findById(membershipId)
                .orElseThrow(() -> new IllegalArgumentException("Membership not found."));
        Optional<Membership> activeOther = getActiveMembershipForMember(membership.getMemberId());
        if (activeOther.isPresent() && activeOther.get().getMembershipId() != membershipId) {
            throw new IllegalArgumentException("Member already has another active membership.");
        }
        return membershipDAO.updateStatus(membershipId, Membership.STATUS_ACTIVE);
    }

    public Optional<Membership> getMembershipById(int membershipId) throws SQLException {
        return membershipDAO.findById(membershipId);
    }

    public Optional<Membership> getMembershipByCode(String membershipCode) throws SQLException {
        String normalizedCode = InputValidator.requireNonBlank(membershipCode, "Membership code");
        return membershipDAO.findByMembershipCode(normalizedCode);
    }

    public Optional<Membership> getActiveMembershipForMember(int memberId) throws SQLException {
        Optional<Membership> activeOpt = membershipDAO.findActiveByMemberId(memberId);
        if (activeOpt.isEmpty()) {
            return Optional.empty();
        }
        Membership active = activeOpt.get();
        if (active.checkExpiration()) {
            membershipDAO.updateStatus(active.getMembershipId(), Membership.STATUS_EXPIRED);
            return Optional.empty();
        }
        return Optional.of(active);
    }

    public List<Membership> getMembershipsByMember(int memberId) throws SQLException {
        return membershipDAO.findByMemberId(memberId);
    }

    public List<Membership> getAllMemberships() throws SQLException {
        return membershipDAO.findAll();
    }

    public int refreshExpiredMemberships() throws SQLException {
        List<Membership> activeMemberships = membershipDAO.findByStatus(Membership.STATUS_ACTIVE);
        int expiredCount = 0;
        for (Membership membership : activeMemberships) {
            if (membership.checkExpiration()) {
                membershipDAO.updateStatus(membership.getMembershipId(), Membership.STATUS_EXPIRED);
                expiredCount++;
            }
        }
        return expiredCount;
    }

    private boolean updateMembershipStatus(int membershipId, String status) throws SQLException {
        if (membershipDAO.findById(membershipId).isEmpty()) {
            throw new IllegalArgumentException("Membership not found.");
        }
        return membershipDAO.updateStatus(membershipId, status);
    }

    private String generateUniqueMembershipCode() throws SQLException {
        String code;
        do {
            code = IDGenerator.generateMembershipCode();
        } while (membershipDAO.findByMembershipCode(code).isPresent());
        return code;
    }
}
