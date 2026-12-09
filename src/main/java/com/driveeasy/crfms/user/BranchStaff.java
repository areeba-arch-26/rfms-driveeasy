package com.driveeasy.crfms.user;

import com.driveeasy.crfms.branch.Branch;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("BRANCH_STAFF")
@Getter
@Setter
@NoArgsConstructor
public class BranchStaff extends User {
    @ManyToOne(fetch = FetchType.EAGER)
    private Branch branch;

    @Override
    public Role getRole() { return Role.BRANCH_STAFF; }
}
