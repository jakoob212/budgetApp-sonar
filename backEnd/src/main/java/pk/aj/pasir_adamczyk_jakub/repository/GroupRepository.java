package pk.aj.pasir_adamczyk_jakub.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pk.aj.pasir_adamczyk_jakub.model.Group;
import pk.aj.pasir_adamczyk_jakub.model.User;

import java.util.List;

public interface GroupRepository extends JpaRepository<Group, Long> {

    List<Group> findByMemberships_User(User user);
}