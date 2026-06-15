package pk.aj.pasir_adamczyk_jakub.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pk.aj.pasir_adamczyk_jakub.model.Debt;

import java.util.List;

public interface DebtRepository extends JpaRepository<Debt, Long> {

    List<Debt> findByGroupId(Long groupId);

    void deleteByGroupId(Long groupId);
}