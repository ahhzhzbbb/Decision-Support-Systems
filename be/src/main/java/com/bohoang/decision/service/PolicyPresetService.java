package com.bohoang.decision.service;

import com.bohoang.decision.engine.model.PolicyParameters;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Policy presets strictly matching Section 7.1 of the specification.
 */
@Service
public class PolicyPresetService {

    public record PolicyPreset(
            String code,
            String name,
            String description,
            PolicyParameters parameters
    ) {
    }

    public List<PolicyPreset> getAllPresets() {
        return List.of(
                new PolicyPreset(
                        "ACADEMIC",
                        "Ưu tiên học tập",
                        "Đặt trọng tâm vào thành tích tuyển sinh (tân SV) và CPA tích lũy (SV đang học).",
                        new PolicyParameters(0.50, 0.10, 0.10, 0.10, 0.10, 0.10, 0.0, 0.0)
                ),
                new PolicyPreset(
                        "SOCIAL",
                        "Hỗ trợ xã hội",
                        "Ưu tiên sinh viên hộ nghèo, cận nghèo, hoàn cảnh khó khăn và diện chính sách.",
                        new PolicyParameters(0.10, 0.50, 0.15, 0.05, 0.05, 0.15, 0.0, 0.0)
                ),
                new PolicyPreset(
                        "FRESHMAN",
                        "Hỗ trợ tân sinh viên",
                        "Ưu tiên giúp tân sinh viên mới nhập học ổn định chỗ ở năm đầu tiên.",
                        new PolicyParameters(0.10, 0.15, 0.10, 0.45, 0.05, 0.15, 0.0, 0.0)
                ),
                new PolicyPreset(
                        "STABILITY",
                        "Ổn định cư trú",
                        "Ưu tiên duy trì chỗ ở cho sinh viên đang ở KTX (gia hạn / chuyển phòng).",
                        new PolicyParameters(0.10, 0.10, 0.10, 0.05, 0.50, 0.15, 0.0, 0.0)
                ),
                new PolicyPreset(
                        "BALANCED",
                        "Cân bằng",
                        "Cân đối hài hòa giữa học tập, hỗ trợ xã hội, khoảng cách, tân SV, duy trì và phù hợp phòng.",
                        new PolicyParameters(0.15, 0.20, 0.15, 0.15, 0.15, 0.20, 0.0, 0.0)
                ),
                new PolicyPreset(
                        "SUITABILITY",
                        "Phù hợp phòng",
                        "Đề cao mức độ đáp ứng nguyện vọng vị trí, giá thuê, loại phòng, điều hòa và giữ/đổi phòng.",
                        new PolicyParameters(0.10, 0.10, 0.10, 0.10, 0.10, 0.50, 0.0, 0.0)
                )
        );
    }

    public PolicyPreset getPresetByCode(String code) {
        return getAllPresets().stream()
                .filter(p -> p.code().equalsIgnoreCase(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown policy preset: " + code));
    }
}
