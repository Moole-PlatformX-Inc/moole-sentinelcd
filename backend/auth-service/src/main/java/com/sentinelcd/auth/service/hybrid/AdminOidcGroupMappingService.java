package com.sentinelcd.auth.service.hybrid;

import com.sentinelcd.auth.dto.CreateOidcGroupRoleMappingRequest;
import com.sentinelcd.auth.dto.OidcGroupRoleMappingDto;
import com.sentinelcd.auth.entity.OidcGroupRoleMapping;
import com.sentinelcd.auth.entity.RoleName;
import com.sentinelcd.auth.repository.OidcGroupRoleMappingRepository;
import com.sentinelcd.common.api.exception.PlatformException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminOidcGroupMappingService {

  private final OidcGroupRoleMappingRepository repository;

  public AdminOidcGroupMappingService(OidcGroupRoleMappingRepository repository) {
    this.repository = repository;
  }

  public List<OidcGroupRoleMappingDto> listAll() {
    return repository.findAll().stream().map(OidcGroupRoleMappingDto::from).toList();
  }

  @Transactional
  public OidcGroupRoleMappingDto create(CreateOidcGroupRoleMappingRequest request) {
    if (request.roleName() == RoleName.PLATFORM_ADMIN) {
      throw new PlatformException(
          "PLATFORM_ADMIN cannot be granted via group mapping", HttpStatus.BAD_REQUEST);
    }
    String key = request.externalGroupKey().trim();
    if (key.isEmpty()) {
      throw new PlatformException("externalGroupKey is required", HttpStatus.BAD_REQUEST);
    }
    validateUniqueness(request.organizationId(), key, request.roleName());
    OidcGroupRoleMapping entity =
        new OidcGroupRoleMapping(request.organizationId(), key, request.roleName());
    return OidcGroupRoleMappingDto.from(repository.save(entity));
  }

  private void validateUniqueness(UUID organizationId, String key, RoleName roleName) {
    List<OidcGroupRoleMapping> candidates = repository.findByExternalGroupKeyIn(List.of(key));
    boolean conflict =
        candidates.stream()
            .anyMatch(
                m ->
                    m.getRoleName() == roleName
                        && java.util.Objects.equals(m.getOrganizationId(), organizationId));
    if (conflict) {
      throw new PlatformException(
          "A mapping for this organization, group key, and role already exists",
          HttpStatus.CONFLICT);
    }
  }

  @Transactional
  public void delete(UUID id) {
    if (!repository.existsById(id)) {
      throw new PlatformException("Mapping not found", HttpStatus.NOT_FOUND);
    }
    repository.deleteById(id);
  }
}
