package org.example.client.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.example.client.Utils;
import org.example.client.viewModel.AccountViewModel;
import org.example.dto.AccountDTO;
import org.example.dto.AccountMemberDTO;
import org.example.dto.HouseholdMemberDTO;

public class AccountView extends BaseView<AccountViewModel> {
    @FXML
    private ListView<AccountDTO> listView;

    @FXML
    private Button createAccountButton;

    @Override
    public void onViewModelSet() {
        listView.setItems(getViewModel().getAccounts());
        setupListView();
        setupContextMenu();
        setupSelectionListener();
    }

    private void setupListView() {
        listView.setCellFactory(lv -> new AccountCell());
        listView.setPlaceholder(new Label("Нет счетов\nНажмите 'Создать счет' чтобы добавить"));
    }

    private void setupSelectionListener() {
        listView.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                AccountDTO selected = listView.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    // Можно добавить переход к операциям счета, если нужно
                    // getViewModel().selectAccount(selected);
                }
            }
        });
    }

    private void setupContextMenu() {
        ContextMenu contextMenu = new ContextMenu();

        MenuItem editItem = new MenuItem("Редактировать");
        editItem.setOnAction(e -> {
            AccountDTO selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                showEditDialog(selected);
            }
        });

        MenuItem manageMembersItem = new MenuItem("Управление участниками");
        manageMembersItem.setOnAction(e -> {
            AccountDTO selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                showManageMembersDialog(selected);
            }
        });

        MenuItem deleteItem = new MenuItem("Удалить");
        deleteItem.setStyle("-fx-text-fill: #d32f2f;");
        deleteItem.setOnAction(e -> {
            AccountDTO selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                showDeleteConfirmation(selected);
            }
        });

        contextMenu.getItems().addAll(editItem, manageMembersItem, new SeparatorMenuItem(), deleteItem);
        listView.setContextMenu(contextMenu);

        listView.setOnContextMenuRequested(event -> {
            AccountDTO clicked = listView.getSelectionModel().getSelectedItem();
            if (clicked == null) {
                event.consume();
            }
        });
    }

    private void showEditDialog(AccountDTO account) {
        Dialog<AccountDTO> dialog = new Dialog<>();
        dialog.setTitle("Редактирование счета");
        dialog.setHeaderText("Измените данные счета");

        ButtonType saveButton = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, cancelButton);

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));

        TextField nameField = new TextField(account.getName());
        nameField.setPromptText("Название счета");

        content.getChildren().addAll(new Label("Название:"), nameField);
        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButton) {
                String newName = nameField.getText().trim();
                if (newName.isEmpty()) {
                    Platform.runLater(() -> showError("Название не может быть пустым"));
                    return null;
                }
                return new AccountDTO(
                        account.getId(),
                        newName,
                        account.getCurrency(),
                        account.getAmount(),
                        account.getMemberIds(),
                        account.getHouseholdId()
                );
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updatedAccount -> {
            getViewModel().updateAccount(updatedAccount);
            showSuccess("Счет обновлен");
        });
    }

    private void showManageMembersDialog(AccountDTO account) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Управление участниками счета");
        dialog.setHeaderText("Счет: " + account.getName());

        ButtonType closeButton = new ButtonType("Закрыть", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeButton);

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));

        Label membersLabel = new Label("Участники счета:");
        membersLabel.getStyleClass().add("h4");

        ListView<AccountMemberDTO> membersList = new ListView<>();
        membersList.setPlaceholder(new Label("Нет участников"));
        membersList.setPrefHeight(200);
        membersList.setCellFactory(lv -> new AccountMemberCell());

        refreshMembersList(membersList, account.getId());

        Label addLabel = new Label("Добавить участника из домохозяйства:");
        addLabel.getStyleClass().add("h4");

        HBox addBox = new HBox(10);
        ComboBox<HouseholdMemberDTO> memberComboBox = new ComboBox<>();
        memberComboBox.setPromptText("Выберите участника");
        memberComboBox.setPrefWidth(250);

        memberComboBox.setItems(getViewModel().getAvailableHouseholdMembers());

        memberComboBox.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(HouseholdMemberDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getUsername() + " (" + getRoleDisplayName(item.getRole()) + ")");
                }
            }
        });

        memberComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(HouseholdMemberDTO item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getUsername());
                }
            }
        });

        Button addButton = new Button("Добавить");
        addButton.getStyleClass().add("button-primary");

        addBox.getChildren().addAll(memberComboBox, addButton);

        Button refreshButton = new Button("Обновить список");
        refreshButton.setOnAction(e -> {
            refreshMembersList(membersList, account.getId());
            memberComboBox.setItems(getViewModel().getAvailableHouseholdMembers());
        });

        addButton.setOnAction(e -> {
            HouseholdMemberDTO selected = memberComboBox.getValue();
            if (selected == null) {
                showError("Выберите участника");
                return;
            }

            boolean success = getViewModel().addMemberToAccount(account.getId(), selected.getId());
            if (success) {
                refreshMembersList(membersList, account.getId());
                memberComboBox.setValue(null);
                memberComboBox.setItems(getViewModel().getAvailableHouseholdMembers());
                showSuccess("Участник добавлен");
            } else {
                showError("Не удалось добавить участника");
            }
        });

        VBox buttonsBox = new VBox(10);
        buttonsBox.getChildren().addAll(refreshButton);

        content.getChildren().addAll(
                membersLabel, membersList,
                addLabel, addBox,
                buttonsBox
        );

        dialog.getDialogPane().setContent(content);
        dialog.setResizable(true);
        dialog.setWidth(600);
        dialog.setHeight(500);
        dialog.showAndWait();
    }

    private void refreshMembersList(ListView<AccountMemberDTO> membersList, Long accountId) {
        membersList.getItems().setAll(getViewModel().getAccountMembers(accountId));
    }

    private void showDeleteConfirmation(AccountDTO account) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление счета");
        alert.setHeaderText("Удалить счет?");
        alert.setContentText(String.format(
                "Вы уверены, что хотите удалить счет \"%s\"?\nСумма: %s\nЭто действие нельзя отменить.",
                account.getName(),
                Utils.convertBigDecimalToString(account.getAmount(), account.getCurrency())
        ));

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                getViewModel().deleteAccount(account);
                showSuccess("Счет удален");
            }
        });
    }

    @FXML
    public void handleCreateAccountButton() {
        getViewModel().handleCreateAccountButton();
    }

    private String getRoleDisplayName(String role) {
        switch (role) {
            case "OWNER":
                return "Владелец";
            case "ADMIN":
                return "Администратор";
            default:
                return "Участник";
        }
    }

    private static class AccountCell extends ListCell<AccountDTO> {
        private final VBox container = new VBox();
        private final Label nameLabel = new Label();
        private final Label statsLabel = new Label();

        public AccountCell() {
            container.setPadding(new Insets(12, 15, 12, 15));
            container.setSpacing(5);
            container.getStyleClass().add("operation-card");

            nameLabel.getStyleClass().add("h4");
            statsLabel.getStyleClass().add("operation-category");

            container.getChildren().addAll(nameLabel, statsLabel);
        }

        @Override
        protected void updateItem(AccountDTO account, boolean empty) {
            super.updateItem(account, empty);

            if (empty || account == null) {
                setGraphic(null);
                return;
            }

            nameLabel.setText(account.getName());
            int membersCount = account.getMemberIds() != null ? account.getMemberIds().size() : 0;
            String amountWithCurrency = Utils.convertBigDecimalToString(account.getAmount(), account.getCurrency());

            statsLabel.setText(String.format("%d участников | %s сумма",
                    membersCount, amountWithCurrency));

            setGraphic(container);
        }
    }

    // Кастомная ячейка для отображения участника счета
    private class AccountMemberCell extends ListCell<AccountMemberDTO> {
        private final HBox container = new HBox();
        private final Label nameLabel = new Label();
        private final Label roleLabel = new Label();
        private final Button changeRoleButton = new Button("Сменить роль");
        private final Button deleteButton = new Button("Удалить");
        private final HBox buttonBox = new HBox(5);

        public AccountMemberCell() {
            container.setPadding(new Insets(8, 10, 8, 10));
            container.setSpacing(10);
            container.setStyle("-fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");

            nameLabel.setPrefWidth(180);
            nameLabel.getStyleClass().add("operation-description");

            roleLabel.setPrefWidth(100);
            roleLabel.getStyleClass().add("operation-category");

            changeRoleButton.getStyleClass().add("button-small");
            deleteButton.setStyle("-fx-text-fill: #d32f2f;");
            deleteButton.getStyleClass().add("button-small");

            buttonBox.getChildren().addAll(changeRoleButton, deleteButton);

            container.getChildren().addAll(nameLabel, roleLabel, buttonBox);
            HBox.setHgrow(nameLabel, Priority.ALWAYS);
        }

        @Override
        protected void updateItem(AccountMemberDTO member, boolean empty) {
            super.updateItem(member, empty);

            if (empty || member == null) {
                setGraphic(null);
                return;
            }

            nameLabel.setText(member.getUsername() != null ? member.getUsername() : "ID: " + member.getUserId());

            String role = member.getRole() != null ? member.getRole() : "MEMBER";
            String roleDisplay = getRoleDisplayName(role);
            roleLabel.setText(roleDisplay);

            // Стилизация в зависимости от роли
            if ("OWNER".equals(role)) {
                roleLabel.setStyle("-fx-text-fill: #ff9800; -fx-font-weight: bold;");
                changeRoleButton.setDisable(true);
                deleteButton.setDisable(true);
            } else if ("ADMIN".equals(role)) {
                roleLabel.setStyle("-fx-text-fill: #2196f3;");
                changeRoleButton.setDisable(false);
                deleteButton.setDisable(false);
            } else {
                roleLabel.setStyle("-fx-text-fill: #4caf50;");
                changeRoleButton.setDisable(false);
                deleteButton.setDisable(false);
            }

            changeRoleButton.setOnAction(e -> showChangeRoleDialog(member));
            deleteButton.setOnAction(e -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Удаление участника");
                confirm.setHeaderText("Удалить участника со счета?");
                confirm.setContentText("Вы уверены, что хотите удалить " + member.getUsername() + " со счета?");

                confirm.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        boolean success = getViewModel().removeMemberFromAccount(member.getId());
                        if (success) {
                            refreshMembersList(getListView(), getViewModel().getCurrentAccountId());
                            showSuccess("Участник удален со счета");
                        } else {
                            showError("Не удалось удалить участника");
                        }
                    }
                });
            });

            setGraphic(container);
        }

        private void showChangeRoleDialog(AccountMemberDTO member) {
            Dialog<String> dialog = new Dialog<>();
            dialog.setTitle("Смена роли");
            dialog.setHeaderText("Изменить роль для " + member.getUsername());

            ButtonType saveButton = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelButton = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().addAll(saveButton, cancelButton);

            VBox content = new VBox(10);
            content.setPadding(new Insets(20));

            ComboBox<String> roleCombo = new ComboBox<>();
            roleCombo.getItems().addAll("ADMIN", "MEMBER");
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
                if (newRole != null && !newRole.equals(member.getRole())) {
                    boolean success = getViewModel().updateAccountMemberRole(member.getId(), newRole);
                    if (success) {
                        refreshMembersList(getListView(), getViewModel().getCurrentAccountId());
                        showSuccess("Роль изменена на " + getRoleDisplayName(newRole));
                    } else {
                        showError("Не удалось изменить роль");
                    }
                }
            });
        }
    }
}