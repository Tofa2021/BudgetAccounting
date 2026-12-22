package org.example.client.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.client.viewModel.HouseholdViewModel;
import org.example.dto.HouseholdDTO;
import org.example.dto.HouseholdMemberDTO;

public class HouseholdView extends BaseView<HouseholdViewModel> {
    @FXML
    public ListView<HouseholdDTO> listView;
    @FXML
    public Button createHouseholdButton;

    @Override
    public void onViewModelSet() {
        setupListView();
        bindHouseholds();
        setupContextMenu();
        setupSelectionListener();
    }

    private void setupListView() {
        listView.setCellFactory(lv -> new HouseholdCell());
        listView.setPlaceholder(new Label("Нет домохозяйств\nНажмите 'Создать домохозяйство' чтобы добавить"));
    }

    private void setupSelectionListener() {
        listView.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                HouseholdDTO selected = listView.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    getViewModel().selectHousehold(selected);
                }
            }
        });
    }

    private void bindHouseholds() {
        listView.setItems(getViewModel().getHouseholds());
    }

    private void setupContextMenu() {
        ContextMenu contextMenu = new ContextMenu();

        MenuItem editItem = new MenuItem("Редактировать");
        editItem.setOnAction(e -> {
            HouseholdDTO selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                showEditDialog(selected);
            }
        });

        MenuItem manageMembersItem = new MenuItem("Управление участниками");
        manageMembersItem.setOnAction(e -> {
            HouseholdDTO selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                showManageMembersDialog(selected);
            }
        });

        MenuItem deleteItem = new MenuItem("Удалить");
        deleteItem.setStyle("-fx-text-fill: #d32f2f;");
        deleteItem.setOnAction(e -> {
            HouseholdDTO selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                showDeleteConfirmation(selected);
            }
        });

        contextMenu.getItems().addAll(editItem, manageMembersItem, new SeparatorMenuItem(), deleteItem);
        listView.setContextMenu(contextMenu);

        listView.setOnContextMenuRequested(event -> {
            HouseholdDTO clicked = listView.getSelectionModel().getSelectedItem();
            if (clicked == null) {
                event.consume();
            }
        });
    }

    private void showEditDialog(HouseholdDTO household) {
        Dialog<HouseholdDTO> dialog = new Dialog<>();
        dialog.setTitle("Редактирование домохозяйства");
        dialog.setHeaderText("Измените название домохозяйства");

        ButtonType saveButton = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, cancelButton);

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));

        TextField nameField = new TextField(household.getName());
        nameField.setPromptText("Название домохозяйства");

        content.getChildren().addAll(new Label("Название:"), nameField);
        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButton) {
                String newName = nameField.getText().trim();
                if (newName.isEmpty()) {
                    Platform.runLater(() -> showError("Название не может быть пустым"));
                    return null;
                }
                return new HouseholdDTO(
                        household.getId(),
                        newName,
                        household.getMemberIds(),
                        household.getAccountIds(),
                        household.getCategoryIds()
                );
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updatedHousehold -> {
            getViewModel().updateHousehold(updatedHousehold);
            showSuccess("Домохозяйство обновлено");
        });
    }

    private void showManageMembersDialog(HouseholdDTO household) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Управление участниками");
        dialog.setHeaderText("Домохозяйство: " + household.getName());

        ButtonType closeButton = new ButtonType("Закрыть", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeButton);

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));

        Label membersLabel = new Label("Текущие участники:");
        membersLabel.getStyleClass().add("h4");

        ListView<HouseholdMemberDTO> membersList = new ListView<>();
        membersList.setPlaceholder(new Label("Нет участников"));
        membersList.setPrefHeight(200);

        membersList.setCellFactory(lv -> new MemberCell());

        refreshMembersList(membersList, household.getId());

        Label addLabel = new Label("Добавить участника:");
        addLabel.getStyleClass().add("h4");

        HBox addBox = new HBox(10);
        TextField usernameField = new TextField();
        usernameField.setPromptText("Имя пользователя");
        usernameField.setPrefWidth(200);

        Button addButton = new Button("Добавить");
        addButton.getStyleClass().add("button-primary");

        addBox.getChildren().addAll(usernameField, addButton);

        HBox actionButtons = new HBox(10);

        Button refreshButton = new Button("Обновить список");
        refreshButton.setOnAction(e -> refreshMembersList(membersList, household.getId()));

        actionButtons.getChildren().add(refreshButton);

        addButton.setOnAction(e -> {
            String username = usernameField.getText().trim();
            if (username.isEmpty()) {
                showError("Введите имя пользователя");
                return;
            }

            boolean success = getViewModel().addMemberToHousehold(household.getId(), username);
            if (success) {
                refreshMembersList(membersList, household.getId());
                usernameField.clear();
                showSuccess("Участник добавлен");
            }
        });

        VBox buttonsBox = new VBox(10);
        buttonsBox.getChildren().addAll(actionButtons);

        content.getChildren().addAll(
                membersLabel, membersList,
                addLabel, addBox,
                buttonsBox
        );

        dialog.getDialogPane().setContent(content);
        dialog.setResizable(true);
        dialog.setWidth(500);
        dialog.setHeight(600);
        dialog.showAndWait();
    }

    private void refreshMembersList(ListView<HouseholdMemberDTO> membersList, Long householdId) {
        membersList.getItems().setAll(getViewModel().getHouseholdMembers(householdId));
    }

    private void showDeleteConfirmation(HouseholdDTO household) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление домохозяйства");
        alert.setHeaderText("Удалить домохозяйство?");
        alert.setContentText(String.format(
                "Вы уверены, что хотите удалить домохозяйство \"%s\"?\nЭто действие нельзя отменить.",
                household.getName()
        ));

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                getViewModel().deleteHousehold(household);
                showSuccess("Домохозяйство удалено");
            }
        });
    }

    @FXML
    private void handleCreateHouseholdButton() {
        getViewModel().handleCreateHouseholdButton();
    }

    private static class HouseholdCell extends ListCell<HouseholdDTO> {
        private final VBox container = new VBox();
        private final Label nameLabel = new Label();
        private final Label statsLabel = new Label();

        public HouseholdCell() {
            container.setPadding(new Insets(12, 15, 12, 15));
            container.setSpacing(5);
            container.getStyleClass().add("operation-card");

            nameLabel.getStyleClass().add("h4");
            statsLabel.getStyleClass().add("operation-category");

            container.getChildren().addAll(nameLabel, statsLabel);
        }

        @Override
        protected void updateItem(HouseholdDTO household, boolean empty) {
            super.updateItem(household, empty);

            if (empty || household == null) {
                setGraphic(null);
                return;
            }

            nameLabel.setText(household.getName());

            int membersCount = household.getMemberIds() != null ? household.getMemberIds().size() : 0;
            int accountsCount = household.getAccountIds() != null ? household.getAccountIds().size() : 0;
            int categoriesCount = household.getCategoryIds() != null ? household.getCategoryIds().size() : 0;

            statsLabel.setText(String.format("%d участников | %d счетов | %d категорий",
                    membersCount, accountsCount, categoriesCount));

            setGraphic(container);
        }
    }

    private class MemberCell extends ListCell<HouseholdMemberDTO> {
        private final HBox container = new HBox();
        private final Label nameLabel = new Label();
        private final Label roleLabel = new Label();
        private final Button changeRoleButton = new Button("Сменить роль");
        private final HBox buttonBox = new HBox(5);

        public MemberCell() {
            container.setPadding(new Insets(8, 10, 8, 10));
            container.setSpacing(10);
            container.setStyle("-fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");

            nameLabel.setPrefWidth(150);
            nameLabel.getStyleClass().add("operation-description");

            roleLabel.setPrefWidth(100);
            roleLabel.getStyleClass().add("operation-category");

            changeRoleButton.getStyleClass().add("button-small");

            buttonBox.getChildren().add(changeRoleButton);

            container.getChildren().addAll(nameLabel, roleLabel, buttonBox);
            HBox.setHgrow(nameLabel, Priority.ALWAYS);
        }

        @Override
        protected void updateItem(HouseholdMemberDTO member, boolean empty) {
            super.updateItem(member, empty);

            if (empty || member == null) {
                setGraphic(null);
                return;
            }

            nameLabel.setText(member.getUsername() != null ? member.getUsername() : "ID: " + member.getUserId());

            String role = member.getRole() != null ? member.getRole() : "MEMBER";
            String roleDisplay = getRoleDisplayName(role);
            roleLabel.setText(roleDisplay);

            roleLabel.getStyleClass().removeAll("role-owner", "role-admin", "role-member");
            if ("OWNER".equals(role)) {
                roleLabel.getStyleClass().add("role-owner");
                roleLabel.setStyle("-fx-text-fill: #ff9800; -fx-font-weight: bold;");
                changeRoleButton.setDisable(true);
            } else if ("ADMIN".equals(role)) {
                roleLabel.getStyleClass().add("role-admin");
                roleLabel.setStyle("-fx-text-fill: #2196f3;");
                changeRoleButton.setDisable(false);
            } else {
                roleLabel.getStyleClass().add("role-member");
                roleLabel.setStyle("-fx-text-fill: #4caf50;");
                changeRoleButton.setDisable(false);
            }

            changeRoleButton.setOnAction(e -> showChangeRoleDialog(member));

            Button deleteButton = new Button("Удалить");
            deleteButton.setStyle("-fx-text-fill: #d32f2f;");
            deleteButton.setOnAction(e -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Удаление участника");
                confirm.setHeaderText("Удалить участника?");
                confirm.setContentText("Вы уверены, что хотите удалить " + member.getUsername() + " из домохозяйства?");

                confirm.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        boolean success = getViewModel().removeMemberFromHousehold(member.getId());
                        if (success) {
                            refreshMembersList(getListView(), getViewModel().getCurrentHouseholdId());
                            showSuccess("Участник удалён");
                        } else {
                            showError("Не удалось удалить участника");
                        }
                    }
                });
            });

            if (!"OWNER".equals(role)) {
                buttonBox.getChildren().setAll(changeRoleButton, deleteButton);
            } else {
                buttonBox.getChildren().setAll(changeRoleButton);
            }

            setGraphic(container);
        }

        private String getRoleDisplayName(String role) {
            switch (role) {
                case "OWNER":
                    return "Владелец";
                case "MANAGER":
                    return "Менеджер";
                default:
                    return "Участник";
            }
        }

        private void showChangeRoleDialog(HouseholdMemberDTO member) {
            Dialog<String> dialog = new Dialog<>();
            dialog.setTitle("Смена роли");
            dialog.setHeaderText("Изменить роль для " + member.getUsername());

            ButtonType saveButton = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelButton = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(saveButton, cancelButton);

            VBox content = new VBox(10);
            content.setPadding(new Insets(20));

            ComboBox<String> roleCombo = new ComboBox<>();
            roleCombo.getItems().addAll("MANAGER", "MEMBER");
            roleCombo.setValue(member.getRole());
            roleCombo.setPromptText("Выберите роль");

            content.getChildren().addAll(new Label("Новая роль:"), roleCombo);
            dialog.getDialogPane().setContent(content);

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == saveButton) {
                    return roleCombo.getValue();
                }
                return null;
            });

            dialog.showAndWait().ifPresent(newRole -> {
                if (!newRole.equals(member.getRole())) {
                    boolean success = getViewModel().updateMemberRole(member.getId(), newRole);
                    if (success) {
                        refreshMembersList(getListView(), getViewModel().getCurrentHouseholdId());
                        showSuccess("Роль изменена на " + getRoleDisplayName(newRole));
                    } else {
                        showError("Не удалось изменить роль");
                    }
                }
            });
        }
    }
}