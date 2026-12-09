package com.driveeasy.crfms.user;

import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.user.UserDtos.CreateUserRequest;
import com.driveeasy.crfms.user.UserDtos.SignupRequest;
import com.driveeasy.crfms.user.UserDtos.UpdateUserRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Account use cases: sign up and admin account management. */
@Service
public class UserService {
    private final UserRepository users;
    private final BranchRepository branches;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, BranchRepository branches, PasswordEncoder encoder) {
        this.users = users;
        this.branches = branches;
        this.encoder = encoder;
    }

    @Transactional
    public Customer signup(SignupRequest r) {
        requireFreeEmail(r.email());
        Customer c = new Customer();
        c.setName(r.name().trim());
        c.setEmail(r.email().trim().toLowerCase());
        c.setPhone(r.phone());
        c.setDateOfBirth(r.dateOfBirth());
        c.setPasswordHash(encoder.encode(r.password()));
        return users.save(c);
    }

    @Transactional
    public User createUser(CreateUserRequest r) {
        requireFreeEmail(r.email());
        User u = switch (r.role()) {
            case CUSTOMER -> new Customer();
            case FLEET_MANAGER -> new FleetManager();
            case ADMIN -> new Admin();
            case BRANCH_STAFF -> {
                BranchStaff s = new BranchStaff();
                s.setBranch(findBranch(r.branchId()));
                yield s;
            }
            case DRIVER -> {
                Driver d = new Driver();
                d.setDrivingLicenseNo(r.drivingLicenseNo());
                d.setExperienceYears(r.experienceYears());
                yield d;
            }
        };
        u.setName(r.name().trim());
        u.setEmail(r.email().trim().toLowerCase());
        u.setPhone(r.phone());
        u.setPasswordHash(encoder.encode(r.password()));
        return users.save(u);
    }

    @Transactional
    public User update(Long id, UpdateUserRequest r, Long currentAdminId) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        if (r.name() != null && !r.name().isBlank()) u.setName(r.name().trim());
        if (r.phone() != null) u.setPhone(r.phone());
        if (r.active() != null) {
            if (!r.active() && u.getId().equals(currentAdminId)) {
                throw ApiException.badRequest("You cannot disable your own account");
            }
            u.setActive(r.active());
        }
        if (r.branchId() != null && u instanceof BranchStaff s) s.setBranch(findBranch(r.branchId()));
        if (r.newPassword() != null && !r.newPassword().isBlank()) {
            if (r.newPassword().length() < 6) throw ApiException.badRequest("Password must be at least 6 characters");
            u.setPasswordHash(encoder.encode(r.newPassword()));
        }
        return users.save(u);
    }

    public List<User> listAll() { return users.findAll(); }

    private Branch findBranch(Long id) {
        if (id == null) throw ApiException.badRequest("A branch is required for branch staff");
        return branches.findById(id).orElseThrow(() -> ApiException.notFound("Branch not found"));
    }

    private void requireFreeEmail(String email) {
        if (users.existsByEmailIgnoreCase(email.trim())) throw ApiException.conflict("This email is already registered");
    }
}
