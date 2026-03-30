package com.sentinelcd.auth.repository;

import com.sentinelcd.auth.entity.UserIdentity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserIdentityRepository extends JpaRepository<UserIdentity, UUID> {

  Optional<UserIdentity> findByProviderNameAndProviderSubject(String providerName, String providerSubject);

  List<UserIdentity> findByUser_Id(UUID userId);
}

