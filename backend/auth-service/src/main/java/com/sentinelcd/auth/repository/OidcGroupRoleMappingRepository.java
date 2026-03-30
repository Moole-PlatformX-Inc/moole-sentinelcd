package com.sentinelcd.auth.repository;

import com.sentinelcd.auth.entity.OidcGroupRoleMapping;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OidcGroupRoleMappingRepository extends JpaRepository<OidcGroupRoleMapping, UUID> {

  List<OidcGroupRoleMapping> findByExternalGroupKeyIn(Collection<String> externalGroupKeys);
}
