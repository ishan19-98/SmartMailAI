package com.smart.mail.v2.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.smart.mail.v2.domain.SavedEmail;

public interface SavedEmailRepository extends JpaRepository<SavedEmail, Long> {

}
