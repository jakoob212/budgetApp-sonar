package pk.aj.pasir_adamczyk_jakub.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pk.aj.pasir_adamczyk_jakub.model.Membership;

import java.util.List;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    List<Membership> findByGroupId(Long groupId);

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    void deleteByGroupId(Long groupId);
}