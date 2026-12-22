package org.example.client.viewModel;

import lombok.RequiredArgsConstructor;
import org.example.client.SessionContext;
import org.example.client.connection.api.CachedClientAPIFactory;
import org.example.client.screen.ScreenLoader;

@RequiredArgsConstructor
public class ViewModelFactory {
    private final CachedClientAPIFactory clientAPIFactory;
    private final ScreenLoader screenLoader;
    private final SessionContext sessionContext;

    public AuthViewModel createAuthViewModel() {
        return new AuthViewModel(clientAPIFactory.createAuthClient(), clientAPIFactory.createUserClient(), clientAPIFactory.createHouseholdClient(), screenLoader, sessionContext);
    }

    public RegistrationViewModel createRegistrationViewModel() {
        return new RegistrationViewModel(clientAPIFactory.createAuthClient(), clientAPIFactory.createUserClient(), screenLoader, sessionContext);
    }

    public OperationViewModel createOperationViewModel() {
        return new OperationViewModel(screenLoader, clientAPIFactory.createOperationClient(), clientAPIFactory.createHouseholdClient(), clientAPIFactory.createHouseholdMemberClient(), clientAPIFactory.createAccount(), clientAPIFactory.createCategory(), sessionContext);
    }

    public NavigationViewModel createNavigationViewModel() {
        return new NavigationViewModel(screenLoader);
    }

    public HeaderViewModel createHeaderViewModel() {
        return new HeaderViewModel(screenLoader, sessionContext, clientAPIFactory.createAuthClient(), clientAPIFactory.createHouseholdClient());
    }

    public CreatingOperationViewModel createCreatingOperationViewModel() {
        return new CreatingOperationViewModel(
                screenLoader,
                sessionContext,
                clientAPIFactory.createOperationClient(),
                clientAPIFactory.createAccount(),
                clientAPIFactory.createCategory(),
                clientAPIFactory.createHouseholdClient()
        );
    }

    public HouseholdViewModel createHouseholdViewModel() {
        // Обновляем данные домохозяйства в списке
        return new HouseholdViewModel(screenLoader, sessionContext, clientAPIFactory.createHouseholdClient(), clientAPIFactory.createHouseholdMemberClient(), clientAPIFactory.createUserClient());
    }

    public ApplicationViewModel createApplicationViewModel() {
        return new ApplicationViewModel(screenLoader);
    }

    public CreatingHouseholdViewModel createCreatingHouseholdViewModel() {
        return new CreatingHouseholdViewModel(screenLoader, clientAPIFactory.createHouseholdClient());
    }

    public AccountViewModel createAccountViewModel() {
        return new AccountViewModel(screenLoader, sessionContext, clientAPIFactory.createAccount());
    }

    public CreatingAccountViewModel createCreatingAccountViewModel() {
        return new CreatingAccountViewModel(screenLoader, sessionContext, clientAPIFactory.createAccount());
    }

    public GraphicsViewModel createGraphicsViewModel() {
        return new GraphicsViewModel();
    }

    public ExpensePieChartViewModel createExpensePieChartViewModel() {
        return new ExpensePieChartViewModel(sessionContext, clientAPIFactory.createOperationClient());
    }

    public PeriodSelectorViewModel createPeriodSelectorViewModel() {
        return new PeriodSelectorViewModel();
    }

    public IncomePieChartViewModel createIncomePieChartViewModel() {
        return new IncomePieChartViewModel(sessionContext, clientAPIFactory.createOperationClient());
    }

    public BudgetLineChartViewModel createBudgetLineChartViewModel() {
        return new BudgetLineChartViewModel(sessionContext, clientAPIFactory.createOperationClient());
    }

    public IncomeExpenseBarChartViewModel createIncomeExpenseBarChartViewModel() {
        return new IncomeExpenseBarChartViewModel(sessionContext, clientAPIFactory.createOperationClient());
    }
}
