package pk.aj.pasir_adamczyk_jakub.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import pk.aj.pasir_adamczyk_jakub.dto.GroupDTO;
import pk.aj.pasir_adamczyk_jakub.dto.GroupTransactionDTO;
import pk.aj.pasir_adamczyk_jakub.dto.MembershipDTO;
import pk.aj.pasir_adamczyk_jakub.model.Debt;
import pk.aj.pasir_adamczyk_jakub.model.Group;
import pk.aj.pasir_adamczyk_jakub.model.Membership;
import pk.aj.pasir_adamczyk_jakub.model.User;
import pk.aj.pasir_adamczyk_jakub.repository.DebtRepository;
import pk.aj.pasir_adamczyk_jakub.repository.GroupRepository;
import pk.aj.pasir_adamczyk_jakub.repository.MembershipRepository;
import pk.aj.pasir_adamczyk_jakub.repository.UserRepository;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "app.jwt.secret=mojaMegaBezpiecznaTajnaSekretnaFrazaDoJwtTokenow1234567890ABCDEFTest1234567890"
})
class ApplicationFlowIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private GroupService groupService;

    @Autowired
    private MembershipService membershipService;

    @Autowired
    private GroupTransactionService groupTransactionService;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private DebtRepository debtRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Pełen przepływ aplikacji: użytkownicy, grupa, członek i transakcja grupowa")
    void fullApplicationFlow_shouldWorkEndToEnd() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        String ownerEmail = "owner_" + suffix + "@test.com";
        String memberEmail = "member_" + suffix + "@test.com";

        User owner = createUser("owner_" + suffix, ownerEmail);
        User member = createUser("member_" + suffix, memberEmail);

        authenticateAs(ownerEmail);

        GroupDTO groupDTO = new GroupDTO();
        groupDTO.setName("Weekend Trip " + suffix);

        Group group = groupService.createGroup(groupDTO);

        assertThat(group.getId()).isNotNull();
        assertThat(group.getName()).isEqualTo("Weekend Trip " + suffix);
        assertThat(group.getOwner().getId()).isEqualTo(owner.getId());

        List<Membership> membershipsAfterCreate = membershipRepository.findByGroupId(group.getId());

        assertThat(membershipsAfterCreate)
                .extracting(membership -> membership.getUser().getEmail())
                .containsExactly(ownerEmail);

        MembershipDTO membershipDTO = new MembershipDTO();
        membershipDTO.setGroupId(group.getId());
        membershipDTO.setUserEmail(memberEmail);

        Membership membership = membershipService.addMember(membershipDTO);

        assertThat(membership.getId()).isNotNull();
        assertThat(membership.getUser().getEmail()).isEqualTo(memberEmail);
        assertThat(membership.getGroup().getId()).isEqualTo(group.getId());

        assertThat(membershipService.getGroupMembers(group.getId()))
                .extracting(m -> m.getUser().getEmail())
                .containsExactlyInAnyOrder(ownerEmail, memberEmail);

        GroupTransactionDTO transactionDTO = new GroupTransactionDTO();
        transactionDTO.setGroupId(group.getId());
        transactionDTO.setAmount(60.0);
        transactionDTO.setType("EXPENSE");
        transactionDTO.setTitle("Shared dinner");

        groupTransactionService.addGroupTransaction(transactionDTO, owner);

        List<Debt> createdDebts = debtRepository.findByGroupId(group.getId());

        assertThat(createdDebts).hasSize(1);

        Debt debt = createdDebts.get(0);

        assertThat(debt.getGroup().getId()).isEqualTo(group.getId());
        assertThat(debt.getDebtor().getId()).isEqualTo(member.getId());
        assertThat(debt.getCreditor().getId()).isEqualTo(owner.getId());
        assertThat(debt.getAmount()).isEqualTo(30.0);
        assertThat(debt.getTitle()).isEqualTo("Shared dinner");

        authenticateAs(memberEmail);

        assertThat(groupRepository.findByMemberships_User(member))
                .extracting(Group::getId)
                .contains(group.getId());
    }

    private User createUser(String username, String email) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword("SecurePassword123");

        return userRepository.save(user);
    }

    private void authenticateAs(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null, List.of())
        );
    }
}