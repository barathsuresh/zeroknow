package com.dedsec.zeroknow.repository;

import com.dedsec.zeroknow.model.AppRole;
import com.dedsec.zeroknow.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByRoleName(AppRole appRole);
}
