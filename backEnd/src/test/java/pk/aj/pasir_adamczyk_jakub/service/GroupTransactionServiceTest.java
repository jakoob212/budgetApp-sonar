package pk.aj.pasir_adamczyk_jakub.service;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pk.aj.pasir_adamczyk_jakub.dto.GroupTransactionDTO;
import pk.aj.pasir_adamczyk_jakub.model.Debt;
import pk.aj.pasir_adamczyk_jakub.model.Group;
import pk.aj.pasir_adamczyk_jakub.model.Membership;
import pk.aj.pasir_adamczyk_jakub.model.User;
import pk.aj.pasir_adamczyk_jakub.repository.DebtRepository;
import pk.aj.pasir_adamczyk_jakub.repository.GroupRepository;
import pk.aj.pasir_adamczyk_jakub.repository.MembershipRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupTransactionServiceTest {

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private DebtRepository debtRepository;

    @Mock
    private MembershipService membershipService;

    @InjectMocks
    private GroupTransactionService groupTransactionService;

    private User owner;
    private User member1;
    private User member2;
    private Group group;
    private List<Membership> memberships;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setEmail("owner@test.com");
        owner.setUsername("owner");
        owner.setPassword("pass");

        member1 = new User();
        member1.setId(2L);
        member1.setEmail("m1@test.com");
        member1.setUsername("m1");
        member1.setPassword("pass");

        member2 = new User();
        member2.setId(3L);
        member2.setEmail("m2@test.com");
        member2.setUsername("m2");
        member2.setPassword("pass");

        group = new Group();
        group.setId(10L);
        group.setName("Test Group");
        group.setOwner(owner);

        Membership membershipOwner = new Membership();
        membershipOwner.setGroup(group);
        membershipOwner.setUser(owner);

        Membership membership1 = new Membership();
        membership1.setGroup(group);
        membership1.setUser(member1);

        Membership membership2 = new Membership();
        membership2.setGroup(group);
        membership2.setUser(member2);

        memberships = List.of(membershipOwner, membership1, membership2);
    }

    @Test
    @DisplayName("EXPENSE tworzy długi — inni są dłużnikami, currentUser jest wierzycielem")
    void addGroupTransaction_expense_createsCorrectDebts() {
        GroupTransactionDTO dto = new GroupTransactionDTO();
        dto.setGroupId(10L);
        dto.setAmount(90.0);
        dto.setType("EXPENSE");
        dto.setTitle("Kolacja");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(membershipRepository.findByGroupId(10L)).thenReturn(memberships);

        groupTransactionService.addGroupTransaction(dto, owner);

        ArgumentCaptor<Debt> debtCaptor = ArgumentCaptor.forClass(Debt.class);
        verify(debtRepository, times(2)).save(debtCaptor.capture());

        List<Debt> debts = debtCaptor.getAllValues();

        assertThat(debts).hasSize(2);

        assertThat(debts)
                .extracting(debt -> debt.getDebtor().getId())
                .containsExactlyInAnyOrder(2L, 3L);

        assertThat(debts)
                .extracting(debt -> debt.getCreditor().getId())
                .containsOnly(1L);

        assertThat(debts)
                .extracting(Debt::getAmount)
                .containsOnly(30.0);

        assertThat(debts)
                .extracting(Debt::getTitle)
                .containsOnly("Kolacja");

        assertThat(debts)
                .extracting(debt -> debt.getGroup().getId())
                .containsOnly(10L);
    }

    @Test
    @DisplayName("INCOME tworzy długi — currentUser jest dłużnikiem, inni są wierzycielami")
    void addGroupTransaction_income_createsCorrectDebts() {
        GroupTransactionDTO dto = new GroupTransactionDTO();
        dto.setGroupId(10L);
        dto.setAmount(90.0);
        dto.setType("INCOME");
        dto.setTitle("Zwrot");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(membershipRepository.findByGroupId(10L)).thenReturn(memberships);

        groupTransactionService.addGroupTransaction(dto, owner);

        ArgumentCaptor<Debt> debtCaptor = ArgumentCaptor.forClass(Debt.class);
        verify(debtRepository, times(2)).save(debtCaptor.capture());

        List<Debt> debts = debtCaptor.getAllValues();

        assertThat(debts).hasSize(2);

        assertThat(debts)
                .extracting(debt -> debt.getDebtor().getId())
                .containsOnly(1L);

        assertThat(debts)
                .extracting(debt -> debt.getCreditor().getId())
                .containsExactlyInAnyOrder(2L, 3L);

        assertThat(debts)
                .extracting(Debt::getAmount)
                .containsOnly(30.0);

        assertThat(debts)
                .extracting(Debt::getTitle)
                .containsOnly("Zwrot");

        assertThat(debts)
                .extracting(debt -> debt.getGroup().getId())
                .containsOnly(10L);
    }

    @Test
    @DisplayName("Nie tworzy długu, gdy w grupie jest tylko aktualny użytkownik")
    void addGroupTransaction_onlyCurrentUser_createsNoDebts() {
        GroupTransactionDTO dto = new GroupTransactionDTO();
        dto.setGroupId(10L);
        dto.setAmount(90.0);
        dto.setType("EXPENSE");
        dto.setTitle("Jedyny członek");

        Membership onlyOwner = new Membership();
        onlyOwner.setGroup(group);
        onlyOwner.setUser(owner);

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(membershipRepository.findByGroupId(10L)).thenReturn(List.of(onlyOwner));

        groupTransactionService.addGroupTransaction(dto, owner);

        verify(debtRepository, never()).save(any(Debt.class));
    }

    @Test
    @DisplayName("Rzuca IllegalStateException gdy grupa nie ma członków")
    void addGroupTransaction_emptyGroup_throwsIllegalState() {
        GroupTransactionDTO dto = new GroupTransactionDTO();
        dto.setGroupId(10L);
        dto.setAmount(90.0);
        dto.setType("EXPENSE");
        dto.setTitle("Pusta grupa");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(membershipRepository.findByGroupId(10L)).thenReturn(List.of());

        assertThatThrownBy(() -> groupTransactionService.addGroupTransaction(dto, owner))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Grupa nie ma członków");
    }

    @Test
    @DisplayName("Rzuca IllegalStateException gdy typ transakcji jest niepoprawny")
    void addGroupTransaction_invalidType_throwsIllegalState() {
        GroupTransactionDTO dto = new GroupTransactionDTO();
        dto.setGroupId(10L);
        dto.setAmount(90.0);
        dto.setType("WRONG_TYPE");
        dto.setTitle("Błędny typ");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(membershipRepository.findByGroupId(10L)).thenReturn(memberships);

        assertThatThrownBy(() -> groupTransactionService.addGroupTransaction(dto, owner))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Typ transakcji musi mieć wartość INCOME albo EXPENSE");
    }

    @Test
    @DisplayName("Rzuca EntityNotFoundException gdy grupy nie ma")
    void addGroupTransaction_groupNotFound_throwsEntityNotFound() {
        GroupTransactionDTO dto = new GroupTransactionDTO();
        dto.setGroupId(99L);
        dto.setAmount(90.0);
        dto.setType("EXPENSE");
        dto.setTitle("Brak grupy");

        when(groupRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupTransactionService.addGroupTransaction(dto, owner))
                .isInstanceOf(EntityNotFoundException.class);
    }
}