package org.example.client.viewModel;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.example.client.SessionContext;
import org.example.client.connection.api.HouseholdClient;
import org.example.client.connection.api.HouseholdMemberClient;
import org.example.client.connection.api.UserClient;
import org.example.client.screen.Screen;
import org.example.client.screen.ScreenLoader;
import org.example.dto.HouseholdDTO;
import org.example.dto.HouseholdMemberDTO;

import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class HouseholdViewModel extends BaseViewModel {
    private final ScreenLoader screenLoader;
    private final SessionContext sessionContext;
    private final HouseholdClient householdClient;
    private final HouseholdMemberClient householdMemberClient;
    private final UserClient userClient;

    @Getter
    private final ObservableList<HouseholdDTO> households = FXCollections.observableArrayList();

    @Getter
    private final SimpleStringProperty errorMessage = new SimpleStringProperty();

    @Override
    public void onViewShown() {
        loadHouseholds();
    }

    private void loadHouseholds() {
        var result = householdClient.getMyHouseholds();
        if (result.isSuccess()) {
            households.setAll(result.getData());
            errorMessage.set("");
        } else {
            errorMessage.set("Ошибка загрузки домохозяйств: " + result.getErrorMessage());
        }
    }

    public void selectHousehold(HouseholdDTO household) {
        if (household == null) return;

        sessionContext.getCurrentHousehold().set(household);
        screenLoader.load(Screen.MAIN);
    }

    public void createHousehold(String name) {
        if (name == null || name.trim().isEmpty()) {
            errorMessage.set("Название домохозяйства не может быть пустым");
            return;
        }

        var result = householdClient.create(name.trim(), Map.of());
        if (result.isSuccess()) {
            loadHouseholds();
            errorMessage.set("");
        } else {
            errorMessage.set("Ошибка создания: " + result.getErrorMessage());
        }
    }

    public void updateHousehold(HouseholdDTO household) {
        var result = householdClient.update(household.getId(), household.getName());
        if (result.isSuccess()) {
            loadHouseholds();
            errorMessage.set("");
        } else {
            errorMessage.set("Ошибка обновления: " + result.getErrorMessage());
        }
    }

    public void deleteHousehold(HouseholdDTO household) {
        var result = householdClient.delete(household.getId());
        if (result.isSuccess()) {
            HouseholdDTO current = sessionContext.getCurrentHousehold().get();
            if (current != null && current.getId().equals(household.getId())) {
                sessionContext.getCurrentHousehold().set(null);
            }
            loadHouseholds();
            errorMessage.set("");
        } else {
            errorMessage.set("Ошибка удаления: " + result.getErrorMessage());
        }
    }

    public List<HouseholdMemberDTO> getHouseholdMembers(Long householdId) {
        var result = householdMemberClient.getAllByHouseholdId(householdId);
        if (result.isSuccess()) {
            return result.getData();
        } else {
            errorMessage.set("Ошибка загрузки участников: " + result.getErrorMessage());
            return List.of();
        }
    }

    public boolean addMemberToHousehold(Long householdId, String username) {
        var findUserResult = userClient.getByUsername(username);
        if (!findUserResult.isSuccess()) {
            showError("Пользователь не найден");
            return false;
        }

        var result = householdMemberClient.create(householdId, "MEMBER", findUserResult.getData().getId());
        if (result.isSuccess()) {
            loadHouseholds();
            return true;
        } else {
            errorMessage.set("Ошибка добавления участника: " + result.getErrorMessage());
            return false;
        }
    }

    public boolean removeMemberFromHousehold(Long memberId) {
        var result = householdMemberClient.delete(memberId);
        if (result.isSuccess()) {
            loadHouseholds();
            return true;
        } else {
            errorMessage.set("Ошибка удаления участника: " + result.getErrorMessage());
            return false;
        }
    }

    public Long getCurrentHouseholdId() {
        return sessionContext.getCurrentHousehold().get().getId();
    }

    public boolean updateMemberRole(Long id, String newRole) {
        var result = householdMemberClient.updateRole(id, newRole);
        if (!result.isSuccess()) {
            showError(result.getErrorMessage());
            return false;
        }
        
        return true;
    }

    public void handleCreateHouseholdButton() {
        screenLoader.load(Screen.CREATING_HOUSEHOLD);
    }
}