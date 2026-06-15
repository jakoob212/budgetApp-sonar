package pk.aj.pasir_adamczyk_jakub.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import pk.aj.pasir_adamczyk_jakub.dto.GroupTransactionDTO;
import pk.aj.pasir_adamczyk_jakub.model.Debt;
import pk.aj.pasir_adamczyk_jakub.model.Group;
import pk.aj.pasir_adamczyk_jakub.model.Membership;
import pk.aj.pasir_adamczyk_jakub.model.User;
import pk.aj.pasir_adamczyk_jakub.repository.DebtRepository;
import pk.aj.pasir_adamczyk_jakub.repository.GroupRepository;
import pk.aj.pasir_adamczyk_jakub.repository.MembershipRepository;
import pk.aj.pasir_adamczyk_jakub.websocket.GroupNotificationWebSocketHandler;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class GroupTransactionService {

    private final GroupRepository groupRepository;
    private final MembershipRepository membershipRepository;
    private final DebtRepository debtRepository;
    private final MembershipService membershipService;
    private final GroupNotificationWebSocketHandler groupNotificationWebSocketHandler;

    public GroupTransactionService(
            GroupRepository groupRepository,
            MembershipRepository membershipRepository,
            DebtRepository debtRepository,
            MembershipService membershipService,
            GroupNotificationWebSocketHandler groupNotificationWebSocketHandler) {
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
        this.debtRepository = debtRepository;
        this.membershipService = membershipService;
        this.groupNotificationWebSocketHandler = groupNotificationWebSocketHandler;
    }

    public void addGroupTransaction(GroupTransactionDTO transactionDTO, User currentUser) {
        Group group = groupRepository.findById(transactionDTO.getGroupId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Nie znaleziono grupy o ID: " + transactionDTO.getGroupId()));

        membershipService.assertCurrentUserIsGroupMember(group.getId());

        boolean expense = "EXPENSE".equals(transactionDTO.getType());
        boolean income = "INCOME".equals(transactionDTO.getType());

        if (!expense && !income) {
            throw new IllegalStateException("Typ transakcji musi mieć wartość INCOME albo EXPENSE.");
        }

        List<Membership> members = membershipRepository.findByGroupId(group.getId());
        List<Membership> selectedMembers = selectParticipants(transactionDTO, members, currentUser);

        if (selectedMembers.isEmpty()) {
            throw new IllegalStateException("Grupa nie ma członków, nie można dodać transakcji.");
        }

        double amountPerUser = transactionDTO.getAmount() / selectedMembers.size();

        for (Membership member : selectedMembers) {
            User otherUser = member.getUser();

            if (!otherUser.getId().equals(currentUser.getId())) {
                Debt debt = new Debt();

                if (expense) {
                    debt.setDebtor(otherUser);
                    debt.setCreditor(currentUser);
                } else {
                    debt.setDebtor(currentUser);
                    debt.setCreditor(otherUser);
                }

                debt.setGroup(group);
                debt.setAmount(amountPerUser);
                debt.setTitle(transactionDTO.getTitle());

                debtRepository.save(debt);

                if (expense) {
                    sendGroupExpenseNotification(
                            otherUser,
                            currentUser,
                            group,
                            transactionDTO,
                            amountPerUser
                    );
                }
            }
        }
    }

    private void sendGroupExpenseNotification(
            User receiver,
            User currentUser,
            Group group,
            GroupTransactionDTO transactionDTO,
            double amountPerUser) {

        String formattedShare = String.format(Locale.US, "%.2f", amountPerUser);

        String messageText = currentUser.getEmail()
                + " dodał wydatek \"" + transactionDTO.getTitle()
                + "\" w grupie " + group.getName()
                + ". Twoja część: " + formattedShare + " zł.";

        String json = String.format(
                Locale.US,
                """
                {
                  "type": "GROUP_EXPENSE_ADDED",
                  "groupId": %d,
                  "groupName": "%s",
                  "title": "%s",
                  "amount": %.2f,
                  "userShare": %.2f,
                  "createdByEmail": "%s",
                  "message": "%s"
                }
                """,
                group.getId(),
                escapeJson(group.getName()),
                escapeJson(transactionDTO.getTitle()),
                transactionDTO.getAmount(),
                amountPerUser,
                escapeJson(currentUser.getEmail()),
                escapeJson(messageText)
        );

        groupNotificationWebSocketHandler.sendToUser(receiver.getEmail(), json);
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private List<Membership> selectParticipants(
            GroupTransactionDTO transactionDTO,
            List<Membership> members,
            User currentUser) {

        List<Long> selectedUserIds = transactionDTO.getSelectedUserIds();

        if (selectedUserIds == null || selectedUserIds.isEmpty()) {
            return members;
        }

        Set<Long> uniqueSelectedUserIds = new HashSet<>(selectedUserIds);

        List<Membership> selectedMembers = members.stream()
                .filter(membership -> uniqueSelectedUserIds.contains(membership.getUser().getId()))
                .toList();

        if (selectedMembers.size() != uniqueSelectedUserIds.size()) {
            throw new IllegalStateException(
                    "Wszyscy wybrani użytkownicy muszą być członkami grupy.");
        }

        boolean currentUserSelected = selectedMembers.stream()
                .anyMatch(membership -> membership.getUser().getId().equals(currentUser.getId()));

        if (!currentUserSelected) {
            throw new IllegalStateException(
                    "Aktualny użytkownik musi być uczestnikiem transakcji grupowej.");
        }

        if (selectedMembers.size() < 2) {
            throw new IllegalStateException(
                    "Transakcja grupowa wymaga co najmniej dwóch uczestników.");
        }

        return selectedMembers;
    }
}