package com.shreya.hospital.repository;

import com.shreya.hospital.entity.HospitalSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HospitalSettingRepository extends JpaRepository<HospitalSetting, Long> {
    Optional<HospitalSetting> findBySettingKey(String settingKey);
}
