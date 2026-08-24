package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserSettingsRepository extends JpaRepository<UserSettings, String> {
}
