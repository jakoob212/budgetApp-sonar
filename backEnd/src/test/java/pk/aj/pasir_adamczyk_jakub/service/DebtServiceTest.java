package pk.aj.pasir_adamczyk_jakub.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pk.aj.pasir_adamczyk_jakub.dto.DebtDTO;
import pk.aj.pasir_adamczyk_jakub.model.Debt;
import pk.aj.pasir_adamczyk_jakub.model.Group;
import pk.aj.pasir_adamczyk_jakub.model.User;
import pk.aj.pasir_adamczyk_jakub.repository.DebtRepository;
import pk.aj.pasir_adamczyk_jakub.repository.GroupRepository;
import pk.aj.pasir_adamczyk_jakub.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DebtServiceTest {

    @Mock
    private DebtRepository debtRepository;

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MembershipService membershipService;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private DebtService debtService;

    private User debtor;
    private User creditor;
    private Group group;

    @BeforeEach
    void setUp() {
        debtor = new User();
        debtor.setId(1L);
        debtor.setEmail("debtor@test.com");
        debtor.setUsername("debtor");
        debtor.setPassword("pass");

        creditor = new User();
        creditor.setId(2L);
        creditor.setEmail("creditor@test.com");
        creditor.setUsername("creditor");
        creditor.setPassword("pass");

        group = new Group();
        group.setId(10L);
        group.setName("Test Group");
        group.setOwner(creditor);
    }

    @Test
    @DisplayName("createDebt tworzy dług poprawnie")
    void createDebt_validData_success() {
        DebtDTO dto = new DebtDTO();
        dto.setGroupId(10L);
        dto.setDebtorId(1L);
        dto.setCreditorId(2L);
        dto.setAmount(100.0);
        dto.setTitle("Test debt");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(userRepository.findById(1L)).thenReturn(Optional.of(debtor));
        when(userRepository.findById(2L)).thenReturn(Optional.of(creditor));
        when(currentUserService.getCurrentUser()).thenReturn(creditor);
        when(debtRepository.save(any(Debt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Debt result = debtService.createDebt(dto);

        assertThat(result).isNotNull();
        assertThat(result.getGroup()).isEqualTo(group);
        assertThat(result.getDebtor()).isEqualTo(debtor);
        assertThat(result.getCreditor()).isEqualTo(creditor);
        assertThat(result.getAmount()).isEqualTo(100.0);
        assertThat(result.getTitle()).isEqualTo("Test debt");
    }

    @Test
    @DisplayName("createDebt rzuca IllegalStateException gdy dłużnik = wierzyciel")
    void createDebt_sameDebtorAndCreditor_throwsIllegalState() {
        DebtDTO dto = new DebtDTO();
        dto.setGroupId(10L);
        dto.setDebtorId(1L);
        dto.setCreditorId(1L);
        dto.setAmount(100.0);
        dto.setTitle("Same user debt");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(userRepository.findById(1L)).thenReturn(Optional.of(debtor));

        assertThatThrownBy(() -> debtService.createDebt(dto))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Dłużnik i wierzyciel muszą być różnymi użytkownikami");
    }
}