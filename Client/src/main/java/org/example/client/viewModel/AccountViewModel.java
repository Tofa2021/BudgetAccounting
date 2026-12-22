package org.example.client.viewModel;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.example.client.SessionContext;
import org.example.client.connection.api.AccountClient;
import org.example.client.connection.api.AccountMemberClient;
import org.example.client.connection.api.HouseholdMemberClient;
import org.example.client.screen.Screen;
import org.example.client.screen.ScreenLoader;
import org.example.dto.AccountDTO;
import org.example.dto.AccountMemberDTO;
import org.example.dto.HouseholdDTO;
import org.example.dto.HouseholdMemberDTO;
import org.example.enums.Currency;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class AccountViewModel extends BaseViewModel {
    @Getter
    private final ObservableList<AccountDTO> accounts = FXCollections.observableArrayList();
    private final List<AccountDTO> allAccounts = new ArrayList<>();
    private final ScreenLoader screenLoader;
    private final SessionContext sessionContext;
    private final AccountClient accountClient;
    private final AccountMemberClient accountMemberClient;
    private final HouseholdMemberClient householdMemberClient;

    @Getter
    private Long currentAccountId;

    @Override
    public void onViewShown() {
        refreshAccounts();
        accounts.setAll(allAccounts);
    }

    private void refreshAccounts() {
        HouseholdDTO currentHousehold = sessionContext.getCurrentHousehold().get();
        if (currentHousehold == null) {
            return;
        }
        Long householdId = currentHousehold.getId();

        var result = accountClient.getMyAccountsInHousehold(householdId);
        if (!result.isSuccess()) {
            showError(result.getErrorMessage());
        }

        allAccounts.clear();
        allAccounts.addAll(result.getData());
    }

    public void updateAccount(AccountDTO account) {
        var result = accountClient.update(account.getId(), account.getName(), account.getCurrency());
        if (result.isSuccess()) {
            refreshAccounts();
            accounts.setAll(allAccounts);
        } else {
            showError("Ошибка обновления: " + result.getErrorMessage());
        }
    }

    public void deleteAccount(AccountDTO account) {
        var result = accountClient.delete(account.getId());
        if (result.isSuccess()) {
            refreshAccounts();
            accounts.setAll(allAccounts);
        } else {
            showError("Ошибка удаления: " + result.getErrorMessage());
        }
    }

    public List<AccountMemberDTO> getAccountMembers(Long accountId) {
        this.currentAccountId = accountId;
        var result = accountMemberClient.getAllByAccountId(accountId);
        if (result.isSuccess()) {
            return result.getData();
        } else {
            showError("Ошибка загрузки участников: " + result.getErrorMessage());
            return List.of();
        }
    }

    public ObservableList<HouseholdMemberDTO> getAvailableHouseholdMembers() {
        HouseholdDTO currentHousehold = sessionContext.getCurrentHousehold().get();
        if (currentHousehold == null) {
            return FXCollections.observableArrayList();
        }

        var result = householdMemberClient.getAllByHouseholdId(currentHousehold.getId());
        if (result.isSuccess()) {
            List<Long> existingMemberIds = new ArrayList<>();
            if (currentAccountId != null) {
                var accountMembers = getAccountMembers(currentAccountId);
                existingMemberIds = accountMembers.stream()
                        .map(AccountMemberDTO::getUserId)
                        .collect(Collectors.toList());
            }

            List<HouseholdMemberDTO> available = result.getData().stream()
                    .filter(member -> !existingMemberIds.contains(member.getUserId()))
                    .collect(Collectors.toList());

            return FXCollections.observableArrayList(available);
        } else {
            showError("Ошибка загрузки участников домохозяйства: " + result.getErrorMessage());
            return FXCollections.observableArrayList();
        }
    }

    public boolean addMemberToAccount(Long accountId, Long householdMemberId) {
        var result = accountMemberClient.create(accountId, householdMemberId, "MEMBER");
        if (result.isSuccess()) {
            refreshAccounts();
            accounts.setAll(allAccounts);
            return true;
        } else {
            showError("Ошибка добавления участника: " + result.getErrorMessage());
            return false;
        }
    }

    public boolean removeMemberFromAccount(Long accountMemberId) {
        var result = accountMemberClient.delete(accountMemberId);
        if (result.isSuccess()) {
            refreshAccounts();
            accounts.setAll(allAccounts);
            return true;
        } else {
            showError("Ошибка удаления участника: " + result.getErrorMessage());
            return false;
        }
    }

    public boolean updateAccountMemberRole(Long accountMemberId, String newRole) {
        var result = accountMemberClient.updateRole(accountMemberId, newRole);
        if (result.isSuccess()) {
            return true;
        } else {
            showError("Ошибка изменения роли: " + result.getErrorMessage());
            return false;
        }
    }

    public void handleCreateAccountButton() {
        screenLoader.load(Screen.CREATING_ACCOUNT);
    }
}