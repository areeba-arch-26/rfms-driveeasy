package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.common.BaseEntity;
import com.driveeasy.crfms.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
public class Notification extends BaseEntity {
    @ManyToOne(optional = false)
    private User user;
    private String type;
    @Column(length = 600)
    private String message;
    /** Used to avoid sending the same alert twice (for example "MAINT-12"). */
    private String referenceKey;
    private boolean readFlag = false;
}
