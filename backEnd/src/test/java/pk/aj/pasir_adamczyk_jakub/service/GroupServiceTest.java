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
import pk.aj.pasir_adamczyk_jakub.dto.GroupDTO;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private DebtRepository debtRepository;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private GroupService groupService;

    private User owner;
    private User otherUser;
    private Group group;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setEmail("owner@test.com");
        owner.setUsername("owner");
        owner.setPassword("pass");

        otherUser = new User();
        otherUser.setId(2L);
        otherUser.setEmail("other@test.com");
        otherUser.setUsername("other");
        otherUser.setPassword("pass");

        group = new Group();
        group.setId(10L);
        group.setName("Test Group");
        group.setOwner(owner);
    }

    @Test
    @DisplayName("createGroup tworzy grupę i dodaje właściciela jako członka")
    void createGroup_savesGroupAndOwnerMembership() {
        GroupDTO dto = new GroupDTO();
        dto.setName("Test Group");

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(groupRepository.save(any(Group.class))).thenReturn(group);
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Group result = groupService.createGroup(dto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Test Group");
        assertThat(result.getOwner()).isEqualTo(owner);

        verify(groupRepository, times(1)).save(any(Group.class));
        verify(membershipRepository, times(1)).save(any(Membership.class));
    }

    @Test
    @DisplayName("deleteGroup usuwa grupę przez właściciela")
    void deleteGroup_byOwner_succeeds() {
        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(currentUserService.getCurrentUser()).thenReturn(owner);

        groupService.deleteGroup(10L);

        verify(debtRepository, times(1)).deleteByGroupId(10L);
        verify(membershipRepository, times(1)).deleteByGroupId(10L);
        verify(groupRepository, times(1)).delete(group);
    }

    @Test
    @DisplayName("deleteGroup rzuca AccessDeniedException gdy nie właściciel próbuje usunąć")
    void deleteGroup_byNonOwner_throwsAccessDenied() {
        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(currentUserService.getCurrentUser()).thenReturn(otherUser);

        assertThatThrownBy(() -> groupService.deleteGroup(10L))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Tylko właściciel grupy może ją usunąć");
    }

    @Test
    @DisplayName("deleteGroup rzuca EntityNotFoundException gdy grupy nie ma")
    void deleteGroup_groupNotFound_throwsEntityNotFound() {
        when(groupRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.deleteGroup(99L))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("getAllGroups zwraca listę grup")
    void getAllGroups_returnsList() {
        when(groupRepository.findAll()).thenReturn(List.of(group));

        List<Group> result = groupService.getAllGroups();

        assertThat(result).hasSize(1);
        assertThat(result.get(0)).isEqualTo(group);
    }
}