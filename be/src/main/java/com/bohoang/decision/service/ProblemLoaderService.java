package com.bohoang.decision.service;

import com.bohoang.decision.domain.entity.Application;
import com.bohoang.decision.domain.entity.RegistrationPeriod;
import com.bohoang.decision.domain.entity.Room;
import com.bohoang.decision.engine.ScoringService;
import com.bohoang.decision.engine.model.ApplicationData;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.RoomData;
import com.bohoang.decision.engine.model.WhatIfOverride;
import com.bohoang.decision.repository.ApplicationRepository;
import com.bohoang.decision.repository.RegistrationPeriodRepository;
import com.bohoang.decision.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProblemLoaderService {

    private final RegistrationPeriodRepository periodRepository;
    private final ApplicationRepository applicationRepository;
    private final RoomRepository roomRepository;
    private final ScoringService scoringService;

    @Transactional(readOnly = true)
    public ProblemInstance loadProblemInstance(int periodId, WhatIfOverride override) {
        RegistrationPeriod period = periodRepository.findById(periodId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đợt đăng ký periodId=" + periodId));

        List<Application> apps = applicationRepository.findAllByPeriodIdWithDetails(periodId);
        List<Room> rooms = roomRepository.findAllWithBuilding();

        List<ApplicationData> appData = apps.stream().map(ApplicationData::fromEntity).toList();
        List<RoomData> roomData = rooms.stream().map(RoomData::fromEntity).toList();

        return scoringService.buildProblemInstance(
                period.getPeriodId(),
                period.getAcademicYear(),
                appData,
                roomData,
                override
        );
    }
}
