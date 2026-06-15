package pk.aj.pasir_adamczyk_jakub.service;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import pk.aj.pasir_adamczyk_jakub.dto.MembershipDTO;
import pk.aj.pasir_adamczyk_jakub.model.Group;
import pk.aj.pasir_adamczyk_jakub.model.Membership;
import pk.aj.pasir_adamczyk_jakub.model.User;
import pk.aj.pasir_adamczyk_jakub.repository.GroupRepository;
import pk.aj.pasir_adamczyk_jakub.repository.MembershipRepository;
import pk.aj.pasir_adamczyk_jakub.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MembershipServiceTest {

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private MembershipService membershipService;

    private User owner;
    private User member;
    private Group group;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setEmail("owner@test.com");
        owner.setUsername("owner");
        owner.setPassword("pass");

        member = new User();
        member.setId(2L);
        member.setEmail("member@test.com");
        member.setUsername("member");
        member.setPassword("pass");

        group = new Group();
        group.setId(10L);
        group.setName("Test Group");
        group.setOwner(owner);
    }

    @Test
    @DisplayName("addMember — właściciel może dodać nowego członka")
    void addMember_byOwner_success() {
        MembershipDTO dto = new MembershipDTO();
        dto.setGroupId(10L);
        dto.setUserEmail("member@test.com");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(member));
        when(membershipRepository.existsByGroupIdAndUserId(10L, member.getId())).thenReturn(false);
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Membership result = membershipService.addMember(dto);

        assertThat(result).isNotNull();
        assertThat(result.getUser()).isEqualTo(member);
        assertThat(result.getGroup()).isEqualTo(group);
    }

    @Test
    @DisplayName("addMember rzuca AccessDeniedException gdy nie właściciel próbuje dodać")
    void addMember_byNonOwner_throwsAccessDenied() {
        MembershipDTO dto = new MembershipDTO();
        dto.setGroupId(10L);
        dto.setUserEmail("member@test.com");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(currentUserService.getCurrentUser()).thenReturn(member);

        assertThatThrownBy(() -> membershipService.addMember(dto))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Tylko właściciel grupy może wykonać tę operację");
    }

    @Test
    @DisplayName("addMember rzuca IllegalStateException gdy użytkownik już jest członkiem")
    void addMember_alreadyMember_throwsIllegalState() {
        MembershipDTO dto = new MembershipDTO();
        dto.setGroupId(10L);
        dto.setUserEmail("member@test.com");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(member));
        when(membershipRepository.existsByGroupIdAndUserId(10L, member.getId())).thenReturn(true);

        assertThatThrownBy(() -> membershipService.addMember(dto))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Użytkownik jest już członkiem tej grupy");
    }

    @Test
    @DisplayName("addMember rzuca EntityNotFoundException gdy użytkownik nie istnieje")
    void addMember_userNotFound_throwsEntityNotFound() {
        MembershipDTO dto = new MembershipDTO();
        dto.setGroupId(10L);
        dto.setUserEmail("missing@test.com");

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(userRepository.findByEmail("missing@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> membershipService.addMember(dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Nie znaleziono użytkownika");
    }

    @Test
    @DisplayName("removeMember — właściciel może usunąć zwykłego członka")
    void removeMember_byOwner_success() {
        Membership membership = new Membership();
        membership.setId(20L);
        membership.setGroup(group);
        membership.setUser(member);

        when(membershipRepository.findById(20L)).thenReturn(Optional.of(membership));
        when(currentUserService.getCurrentUser()).thenReturn(owner);

        membershipService.removeMember(20L);

        org.mockito.Mockito.verify(membershipRepository).delete(membership);
    }

    @Test
    @DisplayName("removeMember — nie można usunąć właściciela grupy")
    void removeMember_owner_throwsIllegalState() {
        Membership ownerMembership = new Membership();
        ownerMembership.setId(10L);
        ownerMembership.setGroup(group);
        ownerMembership.setUser(owner);

        when(membershipRepository.findById(10L)).thenReturn(Optional.of(ownerMembership));
        when(currentUserService.getCurrentUser()).thenReturn(owner);

        assertThatThrownBy(() -> membershipService.removeMember(10L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Nie można usunąć właściciela z jego grupy");
    }

    @Test
    @DisplayName("removeMember rzuca AccessDeniedException gdy nie właściciel próbuje usuwać")
    void removeMember_byNonOwner_throwsAccessDenied() {
        Membership membership = new Membership();
        membership.setId(20L);
        membership.setGroup(group);
        membership.setUser(member);

        when(membershipRepository.findById(20L)).thenReturn(Optional.of(membership));
        when(currentUserService.getCurrentUser()).thenReturn(member);

        assertThatThrownBy(() -> membershipService.removeMember(20L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Tylko właściciel grupy może usuwać członków");
    }

    @Test
    @DisplayName("getGroupMembers zwraca członków grupy dla członka grupy")
    void getGroupMembers_byGroupMember_returnsMembers() {
        Membership ownerMembership = new Membership();
        ownerMembership.setId(1L);
        ownerMembership.setGroup(group);
        ownerMembership.setUser(owner);

        Membership memberMembership = new Membership();
        memberMembership.setId(2L);
        memberMembership.setGroup(group);
        memberMembership.setUser(member);

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(membershipRepository.existsByGroupIdAndUserId(10L, owner.getId())).thenReturn(true);
        when(membershipRepository.findByGroupId(10L)).thenReturn(List.of(ownerMembership, memberMembership));

        List<Membership> result = membershipService.getGroupMembers(10L);

        assertThat(result).hasSize(2);
        assertThat(result)
                .extracting(membership -> membership.getUser().getEmail())
                .containsExactlyInAnyOrder("owner@test.com", "member@test.com");
    }

    @Test
    @DisplayName("assertCurrentUserIsGroupMember rzuca AccessDeniedException gdy użytkownik nie jest członkiem")
    void assertCurrentUserIsGroupMember_notMember_throwsAccessDenied() {
        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(currentUserService.getCurrentUser()).thenReturn(member);
        when(membershipRepository.existsByGroupIdAndUserId(10L, member.getId())).thenReturn(false);

        assertThatThrownBy(() -> membershipService.assertCurrentUserIsGroupMember(10L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Użytkownik nie jest członkiem tej grupy");
    }

    @Test
    @DisplayName("assertCurrentUserIsGroupMember rzuca EntityNotFoundException gdy grupa nie istnieje")
    void assertCurrentUserIsGroupMember_groupNotFound_throwsEntityNotFound() {
        when(groupRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> membershipService.assertCurrentUserIsGroupMember(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Nie znaleziono grupy");
    }

    @Test
    @DisplayName("assertUserIsGroupMember rzuca AccessDeniedException gdy użytkownik nie jest członkiem")
    void assertUserIsGroupMember_notMember_throwsAccessDenied() {
        when(membershipRepository.existsByGroupIdAndUserId(10L, member.getId())).thenReturn(false);

        assertThatThrownBy(() -> membershipService.assertUserIsGroupMember(10L, member.getId()))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Użytkownik nie jest członkiem tej grupy");
    }
}