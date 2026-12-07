package com.vulnfollowup.repository;

import com.vulnfollowup.model.UserAccount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmail(String email);

    List<UserAccount> findAllByEnabledTrueAndRoleInOrderByEmailAsc(Collection<String> roles);
}
