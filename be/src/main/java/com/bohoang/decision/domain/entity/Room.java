package com.bohoang.decision.domain.entity;

import com.bohoang.decision.domain.enums.Gender;
import com.bohoang.decision.domain.enums.RoomStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "room")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "room_id")
    private Integer roomId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "building_id", nullable = false)
    private Building building;

    @Column(name = "room_number", length = 50, nullable = false)
    private String roomNumber;

    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Column(name = "reserved_slots", nullable = false)
    @Builder.Default
    private Integer reservedSlots = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender_type", length = 10, nullable = false)
    private Gender genderType;

    @Column(name = "monthly_price", precision = 12, scale = 2, nullable = false)
    private BigDecimal monthlyPrice;

    @Column(name = "floor", nullable = false)
    private Integer floor;

    @Column(name = "has_air_conditioner", nullable = false)
    @Builder.Default
    private Boolean hasAirConditioner = false;

    @Column(name = "is_accessible", nullable = false)
    @Builder.Default
    private Boolean isAccessible = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    @Builder.Default
    private RoomStatus status = RoomStatus.ACTIVE;

    public int getAvailableSlots() {
        if (status != RoomStatus.ACTIVE) {
            return 0;
        }
        return Math.max(0, capacity - reservedSlots);
    }
}
